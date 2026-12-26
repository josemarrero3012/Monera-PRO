"""Lo que hacen las funciones programadas, escrito contra un repositorio abstracto.

main.py lo conecta con Firestore y FCM; las pruebas, con un repositorio en memoria.
"""
import logging
from datetime import datetime, timedelta, timezone
from decimal import Decimal
from typing import Callable, Protocol

import httpx

from . import alertas as al
from . import config, consumo, proveedores
from .catalogo import CATALOGO

log = logging.getLogger(__name__)

# (tokens, título, cuerpo, datos) -> (cuántos aceptó FCM, tokens que da por caducados)
Notificador = Callable[[list[str], str, str, dict], tuple[int, list[str]]]

# Resultado del envío del último aviso, guardado en la alerta (campo «envio», C3). La app lo enseña.
ENVIADO, SIN_CONFIRMAR, FALLIDO, SIN_DISPOSITIVO = "ENVIADO", "SIN_CONFIRMAR", "FALLIDO", "SIN_DISPOSITIVO"


class Repositorio(Protocol):
    def leer_umbrales(self) -> dict[str, dict]: ...
    def leer_alertas_cartera(self) -> list[al.Alerta]: ...
    def alertas(self, moneda: str, estado: str, direccion: str, campo: str, limite: float) -> list[al.Alerta]: ...
    def actualizar_alerta(self, uid: str, id_: str, cambios: dict) -> None: ...
    def tokens(self, uid: str) -> list[str]: ...
    def borrar_tokens(self, uid: str, tokens: list[str]) -> None: ...
    def borrar_tokens_antiguos(self, antes_de: datetime) -> int: ...
    def borrar_avisos_antiguos(self, antes_de: str) -> int: ...
    def reservar_aviso(self, uid: str, fecha: str, maximo: int) -> bool: ...
    def leer_consumo(self) -> dict: ...
    def guardar_consumo(self, cambios: dict) -> None: ...
    def guardar_precios(self, precios: dict[str, str], ahora: datetime) -> None: ...
    def guardar_cierres(self, fecha: str, precios: dict[str, str]) -> None: ...


def _subnets_respaldo(umbrales: dict[str, dict], cartera: list[al.Alerta]) -> dict[str, int]:
    """Monedas que, si CoinGecko no las devuelve, se valoran leyendo la cadena: id -> número de subnet.
    Las de las alertas de staking (con netuid) y las de cartera sin id de CoinGecko, que la app manda como «subnet-51»."""
    respaldo = {moneda: int(r["netuid"]) for moneda, r in umbrales.items() if r.get("netuid") is not None}
    for alerta in cartera:
        for moneda in alerta.posiciones:
            numero = moneda.removeprefix("subnet-")
            if moneda.startswith("subnet-") and numero.isdigit():
                respaldo.setdefault(moneda, int(numero))
    return respaldo


def _ids_a_consultar(umbrales: dict[str, dict], cartera: list[al.Alerta]) -> set[str]:
    ids = set(umbrales)
    for alerta in cartera:
        ids |= set(alerta.posiciones)
    if _subnets_respaldo(umbrales, cartera):
        ids.add(config.ID_TAO)  # Para convertir a euros el precio alpha del respaldo
    return ids


def obtener_precios(repo: Repositorio, http: httpx.Client, ids: set[str], umbrales: dict[str, dict],
                    clave: str | None, ahora: datetime, ejecucion: int, dormir=None,
                    cartera: list[al.Alerta] = ()) -> dict[str, Decimal] | None:
    """Precios en euros de las monedas pedidas, respetando la cuota. None si hoy no toca llamar."""
    extra = {"dormir": dormir} if dormir else {}
    estado = repo.leer_consumo()
    decision = consumo.puede_llamar_coingecko(estado, ahora, ejecucion)
    if not decision.llamar:
        log.info("No se llama a CoinGecko: %s", decision.motivo)
        return None
    cambios = consumo.anotar_llamada(estado, ahora)
    try:
        precios = proveedores.precios_coingecko(http, sorted(ids), clave, **extra)
        cambios |= consumo.anotar_resultado(estado, "coingecko", True, ahora)
    except proveedores.ErrorProveedor as e:
        log.error("CoinGecko falló: %s", e)
        cambios |= consumo.anotar_resultado(estado, "coingecko", False, ahora)
        repo.guardar_consumo(cambios)
        return None

    # Respaldo para subnets que CoinGecko no devuelve: precio alpha en TAO × TAO/EUR
    tao = precios.get(config.ID_TAO)
    for moneda, netuid in _subnets_respaldo(umbrales, list(cartera)).items():
        if moneda in precios or tao is None or consumo.proveedor_pausado(estado, "bittensor", ahora):
            continue
        try:
            alpha = proveedores.alpha_en_tao(http, netuid, **extra)
            cambios |= consumo.anotar_resultado(estado, "bittensor", True, ahora)
        except proveedores.ErrorProveedor as e:
            log.error("Nodo de Bittensor falló para SN%s: %s", netuid, e)
            cambios |= consumo.anotar_resultado(estado | cambios, "bittensor", False, ahora)
            continue
        if alpha is not None:
            precios[moneda] = alpha * tao
    repo.guardar_consumo(cambios)
    return precios


def actualizar_mercado(repo: Repositorio, http: httpx.Client, notificar: Notificador, clave: str | None,
                       ahora: datetime | None = None, dormir=None) -> dict:
    """Cada 5 minutos: pide los precios que hacen falta y evalúa las alertas. Devuelve un resumen para el registro."""
    ahora = ahora or datetime.now(timezone.utc)
    ejecucion = (ahora.hour * 60 + ahora.minute) // 5  # Número de la ejecución en el día (0-287)
    umbrales = repo.leer_umbrales()
    cartera = repo.leer_alertas_cartera() if ejecucion % config.EJECUCIONES_POR_CARTERA == 0 else []
    ids = _ids_a_consultar(umbrales, cartera)
    if not ids:
        return {"resultado": "sin alertas: no se llama a CoinGecko"}

    precios = obtener_precios(repo, http, ids, umbrales, clave, ahora, ejecucion, dormir, cartera)
    if precios is None:
        return {"resultado": "sin precios en esta ejecución"}
    repo.guardar_precios({m: str(p) for m, p in precios.items()}, ahora)

    resumen = {"monedas": len(precios), "avisos": 0, "rearmadas": 0, "sinCupo": 0}
    fecha = ahora.strftime("%Y-%m-%d")

    def procesar(alerta: al.Alerta, valor: Decimal | None):
        resultado = al.evaluar(alerta, valor)
        if resultado.disparar:
            tokens = repo.tokens(alerta.uid)
            # C12: sin ningún móvil al que avisar no se gasta el cupo del día; la alerta se marca igual y la app
            # la enseña como cumplida (el iPhone, que no recibe avisos, la ve así)
            if tokens and not repo.reservar_aviso(alerta.uid, fecha, config.AVISOS_MAX_DIA):
                resumen["sinCupo"] += 1
                return  # Sin cupo hoy: la alerta sigue activa y avisará mañana
            aviso = resultado.cambios | {"ultimoAviso": ahora, "ultimoValor": str(valor)}
            if not tokens:
                resumen["sinDispositivo"] = resumen.get("sinDispositivo", 0) + 1
                repo.actualizar_alerta(alerta.uid, alerta.id, aviso | {"envio": SIN_DISPOSITIVO, "envioMoviles": 0})
                return
            # C3: primero se marca la alerta (así un fallo a mitad no la vuelve a avisar en la siguiente ejecución)
            # y queda «sin confirmar» hasta que Firebase responda
            repo.actualizar_alerta(alerta.uid, alerta.id, aviso | {"envio": SIN_CONFIRMAR, "envioMoviles": 0})
            titulo, cuerpo = al.texto_aviso(alerta, valor)
            try:
                aceptados, caducados = notificar(tokens, titulo, cuerpo, {"alerta": alerta.id, "uid": alerta.uid})
            except Exception as e:  # noqa: BLE001 — el envío es ambiguo: se deja «sin confirmar»
                log.error("No se sabe si llegó el aviso de %s/%s: %s", alerta.uid, alerta.id, e)
                resumen["sinConfirmar"] = resumen.get("sinConfirmar", 0) + 1
                return
            if caducados:
                repo.borrar_tokens(alerta.uid, caducados)
            resumen["avisos"] += 1
            repo.actualizar_alerta(alerta.uid, alerta.id, {"envio": ENVIADO if aceptados else FALLIDO,
                                                           "envioMoviles": aceptados})
        elif resultado.cambios:
            resumen["rearmadas"] += 1
            repo.actualizar_alerta(alerta.uid, alerta.id, resultado.cambios)

    for moneda, indice in list(umbrales.items()):
        precio = precios.get(moneda)
        if precio is None:
            continue
        for estado, direccion in al.consultas_necesarias(indice, precio):
            campo = "umbralNum" if estado == al.ACTIVA else "rearmeNum"
            for alerta in repo.alertas(moneda, estado, direccion, campo, float(precio)):
                procesar(alerta, precio)

    for alerta in cartera:
        procesar(alerta, al.valor_observado(alerta, precios))

    return resumen


def mantenimiento_diario(repo: Repositorio, http: httpx.Client, ahora: datetime | None = None, dormir=None) -> dict:
    """Una vez al día: cierre de ayer de cada moneda del catálogo y limpieza de tokens y contadores caducados."""
    ahora = ahora or datetime.now(timezone.utc)
    extra = {"dormir": dormir} if dormir else {}
    resumen = {}
    medianoche = ahora.replace(hour=0, minute=0, second=0, microsecond=0)
    fecha = (medianoche - timedelta(days=1)).strftime("%Y-%m-%d")
    try:
        usd = proveedores.cierres_usd(http, list(CATALOGO), int(medianoche.timestamp()), **extra)
        tipo = proveedores.euros_por_dolar(http, fecha, **extra)
        if usd and tipo:
            repo.guardar_cierres(fecha, {m: str(p * tipo) for m, p in usd.items()})
            resumen["cierres"] = len(usd)
    except proveedores.ErrorProveedor as e:
        log.error("No se pudieron guardar los cierres de %s: %s", fecha, e)
        resumen["errorCierres"] = str(e)
    resumen["tokensBorrados"] = repo.borrar_tokens_antiguos(ahora - timedelta(days=60))
    # El contador solo vale para su día: así tampoco queda nada de una cuenta eliminada
    resumen["contadoresBorrados"] = repo.borrar_avisos_antiguos(fecha)
    estado = repo.leer_consumo()
    resumen["coingeckoMes"], resumen["coingeckoDia"] = consumo.usadas(estado, ahora)
    return resumen


def indexar_alerta(repo, uid: str, id_: str, antes: dict | None, despues: dict | None) -> None:
    """Al crear, cambiar o borrar una alerta: mantiene umbralNum y los índices de sistema/."""
    if despues is not None:
        correcciones = {}
        esperado = al.campos_indexables(despues)["umbralNum"]
        if esperado is not None and despues.get("umbralNum") != esperado:
            # La app lo escribe; si no coincide con el umbral exacto, se corrige
            correcciones["umbralNum"] = esperado
        if despues.get("estado") == al.DISPARADA:
            # C20: si cambia el objetivo de una alerta ya disparada (precio medio, staking, edición), su rearme
            # se calcula con el umbral nuevo y no con el de cuando avisó
            alerta = al.Alerta.desde_documento(uid, id_, despues)
            rearme = float(al.umbral_rearme(alerta)) if alerta else None
            if rearme is not None and despues.get("rearmeNum") != rearme:
                correcciones["rearmeNum"] = rearme
        if correcciones:
            # Este disparador vuelve a ejecutarse una vez, ya sin cambios, y entonces indexa
            repo.actualizar_alerta(uid, id_, correcciones)
            return
    monedas: dict[str, int | None] = {}
    if antes and antes.get("tipo") != al.CARTERA and antes.get("moneda"):
        monedas[antes["moneda"]] = antes.get("netuid")
    if despues and despues.get("tipo") != al.CARTERA and despues.get("moneda"):
        monedas[despues["moneda"]] = despues.get("netuid")
    for moneda, netuid in monedas.items():
        repo.recalcular_indice(moneda, netuid)
    if (antes and antes.get("tipo") == al.CARTERA) or (despues and despues.get("tipo") == al.CARTERA):
        repo.actualizar_indice_cartera(uid, id_, despues)
