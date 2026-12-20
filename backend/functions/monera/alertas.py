"""Reglas de las alertas, sin Firebase: qué alerta salta, cuándo se rearma y qué texto lleva el aviso.

Cada alerta se guarda en usuarios/{uid}/alertas/{id}. Casi todas se reducen a «avisar cuando el precio
de una moneda cruce un umbral en euros»: la app calcula ese umbral al crearla (un 5 % menos que el precio
de ese momento, el precio medio del MotorFinanciero, objetivo ÷ unidades en staking). Solo las de cartera
necesitan sumar varias monedas, y por eso guardan las unidades de cada una.
"""
from dataclasses import dataclass, field
from decimal import Decimal

from . import config
from .dinero import decimal, euros

PRECIO, VARIACION, PRECIO_MEDIO, CARTERA, STAKING = "PRECIO", "VARIACION", "PRECIO_MEDIO", "CARTERA", "STAKING"
TIPOS = (PRECIO, VARIACION, PRECIO_MEDIO, CARTERA, STAKING)
ARRIBA, ABAJO = "ARRIBA", "ABAJO"
ACTIVA, DISPARADA, AVISADA, PAUSADA = "ACTIVA", "DISPARADA", "AVISADA", "PAUSADA"
MONEDA_CARTERA = "_cartera"  # Las alertas de cartera no dependen de una sola moneda


@dataclass
class Alerta:
    id: str
    uid: str
    tipo: str
    direccion: str
    umbral: Decimal
    estado: str = ACTIVA
    moneda: str = MONEDA_CARTERA
    nombre: str = ""
    una_vez: bool = True
    porcentaje: Decimal | None = None
    objetivo: Decimal | None = None
    posiciones: dict[str, Decimal] = field(default_factory=dict)
    netuid: int | None = None

    @staticmethod
    def desde_documento(uid: str, id_: str, datos: dict) -> "Alerta | None":
        """Lee una alerta de Firestore; devuelve None si le falta algo imprescindible (la ignoramos)."""
        tipo, direccion = datos.get("tipo"), datos.get("direccion", ARRIBA)
        umbral = decimal(datos.get("umbral"))
        if tipo not in TIPOS or direccion not in (ARRIBA, ABAJO) or umbral is None or umbral <= 0:
            return None
        posiciones = {}
        for moneda, unidades in (datos.get("posiciones") or {}).items():
            valor = decimal(unidades)
            if valor is not None and valor > 0:
                posiciones[moneda] = valor
        if tipo == CARTERA and not posiciones:
            return None
        moneda = MONEDA_CARTERA if tipo == CARTERA else datos.get("moneda")
        if not moneda:
            return None
        netuid = datos.get("netuid")
        return Alerta(
            id=id_, uid=uid, tipo=tipo, direccion=direccion, umbral=umbral,
            estado=datos.get("estado", ACTIVA), moneda=moneda, nombre=datos.get("nombre") or moneda,
            una_vez=bool(datos.get("unaVez", True)), porcentaje=decimal(datos.get("porcentaje")),
            objetivo=decimal(datos.get("objetivo")), posiciones=posiciones,
            netuid=int(netuid) if isinstance(netuid, (int, float)) else None,
        )


def campos_indexables(datos: dict) -> dict:
    """Campos numéricos que el backend añade para poder consultar con rangos (umbralNum, rearmeNum)."""
    umbral = decimal(datos.get("umbral"))
    return {"umbralNum": float(umbral) if umbral is not None else None}


def valor_cartera(alerta: Alerta, precios: dict[str, Decimal]) -> Decimal | None:
    """Unidades × precio de cada moneda. Si falta el precio de alguna, no se evalúa (None)."""
    total = Decimal(0)
    for moneda, unidades in alerta.posiciones.items():
        precio = precios.get(moneda)
        if precio is None:
            return None
        total += unidades * precio
    return total


def valor_observado(alerta: Alerta, precios: dict[str, Decimal]) -> Decimal | None:
    if alerta.tipo == CARTERA:
        return valor_cartera(alerta, precios)
    return precios.get(alerta.moneda)


def cruza(direccion: str, valor: Decimal, umbral: Decimal) -> bool:
    return valor >= umbral if direccion == ARRIBA else valor <= umbral


def umbral_rearme(alerta: Alerta) -> Decimal:
    """Una alerta repetible se rearma cuando el valor vuelve atrás un 1 % más allá del umbral."""
    margen = Decimal(config.MARGEN_REARME)
    return alerta.umbral * (1 - margen) if alerta.direccion == ARRIBA else alerta.umbral * (1 + margen)


def se_rearma(alerta: Alerta, valor: Decimal) -> bool:
    rearme = umbral_rearme(alerta)
    return valor <= rearme if alerta.direccion == ARRIBA else valor >= rearme


@dataclass
class Resultado:
    disparar: bool = False
    cambios: dict = field(default_factory=dict)


def evaluar(alerta: Alerta, valor: Decimal | None) -> Resultado:
    """Decide qué hacer con una alerta ante el valor actual."""
    if valor is None:
        return Resultado()
    if alerta.estado == ACTIVA and cruza(alerta.direccion, valor, alerta.umbral):
        if alerta.una_vez:
            return Resultado(True, {"estado": AVISADA, "rearmeNum": None})
        return Resultado(True, {"estado": DISPARADA, "rearmeNum": float(umbral_rearme(alerta))})
    if alerta.estado == DISPARADA and se_rearma(alerta, valor):
        return Resultado(False, {"estado": ACTIVA, "rearmeNum": None})
    return Resultado()


# Las alertas que dependen de lo que tiene el usuario: su aviso no lleva importes ni activos (A4 del plan),
# porque la notificación se ve en la pantalla de bloqueo. El detalle está dentro de la app.
PERSONALES = {
    PRECIO_MEDIO: "Se ha cumplido tu alerta de precio medio",
    STAKING: "Se ha cumplido tu alerta de staking",
    CARTERA: "Se ha cumplido tu alerta de cartera",
}


def texto_aviso(alerta: Alerta, valor: Decimal) -> tuple[str, str]:
    """Título y cuerpo de la notificación.

    Las de precio y variación hablan solo del mercado, que es público. Las personales usan un texto genérico.
    """
    arriba = alerta.direccion == ARRIBA
    ahora = f"Ahora está a {euros(valor)}."
    if alerta.tipo in PERSONALES:
        cuerpo = "Abre Monera para ver el detalle."
        if alerta.una_vez:
            cuerpo += " La alerta queda en pausa."
        return PERSONALES[alerta.tipo], cuerpo
    if alerta.tipo == PRECIO:
        titulo = f"{alerta.nombre} ha superado los {euros(alerta.umbral)}" if arriba \
            else f"{alerta.nombre} ha bajado de {euros(alerta.umbral)}"
        cuerpo = f"{ahora} Toca para ver el detalle."
    elif alerta.tipo == VARIACION:
        pct = f"{alerta.porcentaje.normalize():f}".replace(".", ",") + " %" if alerta.porcentaje else ""
        titulo = f"{alerta.nombre} ha subido un {pct}" if arriba else f"{alerta.nombre} ha caído un {pct}"
        cuerpo = f"{ahora} Toca para ver el detalle."
    elif alerta.tipo == PRECIO_MEDIO:
        titulo = f"{alerta.nombre} ha llegado a tu precio medio"
        cuerpo = f"Tu precio medio es {euros(alerta.umbral)}. {ahora}"
    elif alerta.tipo == STAKING:
        objetivo = alerta.objetivo or alerta.umbral
        titulo = f"Tu staking en {alerta.nombre} ya vale {euros(objetivo)}" if arriba \
            else f"Tu staking en {alerta.nombre} ha bajado de {euros(objetivo)}"
        cuerpo = "Has llegado a tu objetivo."
    else:
        titulo = f"Tu cartera ha alcanzado los {euros(alerta.umbral)}" if arriba \
            else f"Tu cartera ha bajado de {euros(alerta.umbral)}"
        cuerpo = f"Ahora vale {euros(valor)}."
    if alerta.una_vez:
        cuerpo += " La alerta queda en pausa."
    return titulo, cuerpo


def indice_moneda(activas_arriba: list[Decimal], activas_abajo: list[Decimal],
                  rearme_arriba: list[Decimal], rearme_abajo: list[Decimal]) -> dict | None:
    """Resumen de una moneda para sistema/umbrales: el valor más cercano en cada sentido.

    Con él, cada ejecución lee 1 documento y solo consulta las alertas de las monedas que han cruzado algo.
    """
    resumen = {}
    if activas_arriba:
        resumen["arriba"] = float(min(activas_arriba))
    if activas_abajo:
        resumen["abajo"] = float(max(activas_abajo))
    if rearme_arriba:
        resumen["rearmeArriba"] = float(max(rearme_arriba))
    if rearme_abajo:
        resumen["rearmeAbajo"] = float(min(rearme_abajo))
    return resumen or None


def consultas_necesarias(resumen: dict, precio: Decimal) -> list[tuple[str, str]]:
    """Qué grupos de alertas hay que leer para esta moneda: (estado, dirección)."""
    p = float(precio)
    grupos = []
    if "arriba" in resumen and p >= resumen["arriba"]:
        grupos.append((ACTIVA, ARRIBA))
    if "abajo" in resumen and p <= resumen["abajo"]:
        grupos.append((ACTIVA, ABAJO))
    if "rearmeArriba" in resumen and p <= resumen["rearmeArriba"]:
        grupos.append((DISPARADA, ARRIBA))
    if "rearmeAbajo" in resumen and p >= resumen["rearmeAbajo"]:
        grupos.append((DISPARADA, ABAJO))
    return grupos
