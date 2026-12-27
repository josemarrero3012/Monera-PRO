from datetime import datetime, timezone
from decimal import Decimal

import pytest

from monera import alertas as al
from monera import config, servicio
from fakes import Proveedores, RepoFalso

AHORA = datetime(2026, 12, 14, 12, 5, tzinfo=timezone.utc)  # ejecución 145: impar, no toca cartera
CARTERA = datetime(2026, 12, 14, 12, 15, tzinfo=timezone.utc)  # ejecución 147: múltiplo de 3


def sin_espera(_):
    pass


class Buzon:
    def __init__(self, caducados=()):
        self.enviados = []
        self.caducados = list(caducados)

    def __call__(self, tokens, titulo, cuerpo, datos):
        self.enviados.append((tokens, titulo, cuerpo, datos))
        rechazados = [t for t in tokens if t in self.caducados]
        return len(tokens) - len(rechazados), rechazados


@pytest.fixture
def repo():
    r = RepoFalso()
    r.dispositivos["u1"] = {"tok-bueno": AHORA, "tok-viejo": AHORA}
    return r


def test_sin_alertas_no_se_llama_a_coingecko(repo):
    prov = Proveedores()
    resumen = servicio.actualizar_mercado(repo, prov.cliente(), Buzon(), "clave", AHORA, sin_espera)
    assert prov.llamadas == [] and "sin alertas" in resumen["resultado"]


def test_alerta_de_precio_avisa_una_vez(repo):
    repo.poner_alerta("u1", "a1", {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "60000", "moneda": "bitcoin", "nombre": "Bitcoin"})
    assert repo.umbrales == {"bitcoin": {"arriba": 60000.0}}
    prov, buzon = Proveedores({"bitcoin": 60120}), Buzon(caducados=["tok-viejo"])

    resumen = servicio.actualizar_mercado(repo, prov.cliente(), buzon, "clave", AHORA, sin_espera)

    assert resumen["avisos"] == 1
    assert buzon.enviados[0][1] == "Bitcoin ha superado los 60.000 €"
    # El aviso dice de qué cuenta es, para que el móvil no lo enseñe si hay otra sesión abierta
    assert buzon.enviados[0][3]["uid"] == "u1"
    assert prov.a("coingecko")[0].headers["x-cg-demo-api-key"] == "clave"
    assert repo.docs[("u1", "a1")]["estado"] == al.AVISADA
    assert repo.docs[("u1", "a1")]["envio"] == servicio.ENVIADO and repo.docs[("u1", "a1")]["envioMoviles"] == 1
    assert repo.umbrales == {}  # Ya no queda nada que vigilar
    assert repo.tokens("u1") == ["tok-bueno"]  # El caducado se borra
    assert repo.consumo["coingeckoMes"] == 1

    # Siguiente ejecución: sin alertas activas, ni llamada ni aviso
    prov2 = Proveedores({"bitcoin": 61000})
    servicio.actualizar_mercado(repo, prov2.cliente(), buzon, "clave", AHORA, sin_espera)
    assert prov2.llamadas == [] and len(buzon.enviados) == 1


def test_precio_lejos_del_umbral_no_lee_alertas(repo):
    repo.poner_alerta("u1", "a1", {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "60000", "moneda": "bitcoin"})
    leidas = []
    original = repo.alertas
    repo.alertas = lambda *a: leidas.append(a) or original(*a)
    servicio.actualizar_mercado(repo, Proveedores({"bitcoin": 54210}).cliente(), Buzon(), None, AHORA, sin_espera)
    assert leidas == []


def test_alerta_repetible_se_rearma_y_vuelve_a_avisar(repo):
    repo.poner_alerta("u1", "a1", {"tipo": "VARIACION", "direccion": "ABAJO", "umbral": "1300", "porcentaje": "5",
                                   "moneda": "ethereum", "nombre": "Ethereum", "unaVez": False})
    buzon = Buzon()
    for precio in (1290, 1300, 1314, 1290):
        servicio.actualizar_mercado(repo, Proveedores({"ethereum": precio}).cliente(), buzon, None, AHORA, sin_espera)
    assert [e[1] for e in buzon.enviados] == ["Ethereum ha caído un 5 %", "Ethereum ha caído un 5 %"]


def test_limite_de_avisos_por_dia(repo):
    for i in range(config.AVISOS_MAX_DIA + 2):
        repo.poner_alerta("u1", f"a{i}", {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": str(50000 + i), "moneda": "bitcoin"})
    buzon = Buzon()
    resumen = servicio.actualizar_mercado(repo, Proveedores({"bitcoin": 60000}).cliente(), buzon, None, AHORA, sin_espera)
    assert len(buzon.enviados) == config.AVISOS_MAX_DIA and resumen["sinCupo"] == 2
    assert sum(d.get("estado", al.ACTIVA) == al.ACTIVA for d in repo.docs.values()) == 2


def test_subnet_sin_precio_en_coingecko_usa_la_cadena(repo):
    repo.poner_alerta("u1", "s1", {"tipo": "STAKING", "direccion": "ARRIBA", "umbral": "18", "objetivo": "500",
                                   "moneda": "celium", "nombre": "lium SN51", "netuid": 51})
    prov = Proveedores({"bittensor": 180}, alpha_rao=104_400_000)  # 0,1044 TAO × 180 € = 18,79 €
    buzon = Buzon()
    servicio.actualizar_mercado(repo, prov.cliente(), buzon, None, AHORA, sin_espera)
    assert len(prov.a("opentensor")) == 1
    assert Decimal(repo.precios["celium"]) == Decimal("18.792")
    assert buzon.enviados[0][1] == "Se ha cumplido tu alerta de staking"


def test_alerta_de_cartera_cada_15_minutos(repo):
    repo.poner_alerta("u1", "c1", {"tipo": "CARTERA", "direccion": "ARRIBA", "umbral": "2000",
                                   "posiciones": {"ripple": "1000", "ethereum": "0.52"}})
    assert "u1-c1" in repo.cartera and repo.umbrales == {}
    prov, buzon = Proveedores({"ripple": 0.73, "ethereum": 2500}), Buzon()
    servicio.actualizar_mercado(repo, prov.cliente(), buzon, None, AHORA, sin_espera)
    assert prov.llamadas == []  # No toca en esta ejecución
    servicio.actualizar_mercado(repo, prov.cliente(), buzon, None, CARTERA, sin_espera)
    assert buzon.enviados[0][1] == "Se ha cumplido tu alerta de cartera"
    assert repo.cartera == {}  # Avisada: sale del índice


def test_cartera_con_subnet_sin_coingecko_se_valora_por_la_cadena(repo):
    # 900 € en bitcoin + 200 € en una subnet que solo se valora por la cadena: vale 1.100 €, no 900 €
    repo.poner_alerta("u1", "c1", {"tipo": "CARTERA", "direccion": "ABAJO", "umbral": "1000",
                                   "posiciones": {"bitcoin": "0.01", "subnet-51": "20"}})
    prov = Proveedores({"bitcoin": 90000, "bittensor": 100}, alpha_rao=100_000_000)  # 0,1 TAO × 100 € = 10 €
    buzon = Buzon()
    servicio.actualizar_mercado(repo, prov.cliente(), buzon, None, CARTERA, sin_espera)
    assert Decimal(repo.precios["subnet-51"]) == Decimal("10")
    assert buzon.enviados == []


def test_cartera_con_algo_sin_cotizacion_no_se_evalua(repo):
    repo.poner_alerta("u1", "c1", {"tipo": "CARTERA", "direccion": "ABAJO", "umbral": "1000",
                                   "posiciones": {"bitcoin": "0.01", "sin-cotizacion-xyz": "5"}})
    buzon = Buzon()
    servicio.actualizar_mercado(repo, Proveedores({"bitcoin": 90000}).cliente(), buzon, None, CARTERA, sin_espera)
    assert buzon.enviados == []


def test_reintenta_ante_429_y_corta_tras_fallos(repo):
    repo.poner_alerta("u1", "a1", {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "60000", "moneda": "bitcoin"})
    prov = Proveedores({"bitcoin": 1}, fallos_coingecko=2)
    servicio.actualizar_mercado(repo, prov.cliente(), Buzon(), None, AHORA, sin_espera)
    assert len(prov.a("coingecko")) == 3 and repo.consumo["coingeckoFallos"] == 0

    siempre_falla = Proveedores(fallos_coingecko=10_000)
    for _ in range(config.FALLOS_PARA_CORTAR):
        servicio.actualizar_mercado(repo, siempre_falla.cliente(), Buzon(), None, AHORA, sin_espera)
    llamadas = len(siempre_falla.llamadas)
    resumen = servicio.actualizar_mercado(repo, siempre_falla.cliente(), Buzon(), None, AHORA, sin_espera)
    assert len(siempre_falla.llamadas) == llamadas and "sin precios" in resumen["resultado"]


def test_indexar_corrige_umbral_num(repo):
    repo.docs[("u1", "a1")] = {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "60000", "moneda": "bitcoin", "umbralNum": 1.0}
    servicio.indexar_alerta(repo, "u1", "a1", None, repo.docs[("u1", "a1")])
    assert repo.docs[("u1", "a1")]["umbralNum"] == 60000.0
    assert repo.umbrales["bitcoin"]["arriba"] == 60000.0

    antes = repo.docs.pop(("u1", "a1"))
    servicio.indexar_alerta(repo, "u1", "a1", antes, None)
    assert repo.umbrales == {}


def test_mantenimiento_diario_guarda_cierres_en_euros(repo):
    repo.dispositivos["u1"]["tok-viejo"] = datetime(2026, 9, 1, tzinfo=timezone.utc)
    resumen = servicio.mantenimiento_diario(repo, Proveedores().cliente(), AHORA, sin_espera)
    assert repo.cierres["bitcoin"] == {"2026-12-13": "90000.0"}
    assert resumen["tokensBorrados"] == 1


def test_mantenimiento_diario_borra_los_contadores_de_dias_pasados(repo):
    """Así no queda nada de quien ha eliminado su cuenta; el de hoy sigue limitando los avisos."""
    hoy = AHORA.strftime("%Y-%m-%d")
    repo.avisos = {"eliminada": {"fecha": "2026-12-01", "cuenta": 3}, "u1": {"fecha": hoy, "cuenta": 2}}
    resumen = servicio.mantenimiento_diario(repo, Proveedores().cliente(), AHORA, sin_espera)
    assert repo.avisos == {"u1": {"fecha": hoy, "cuenta": 2}}
    assert resumen["contadoresBorrados"] == 1


def test_sin_dispositivos_no_gasta_cupo_pero_marca_la_alerta(repo):
    """C12: sin móviles a los que avisar (p. ej. solo iPhone) no se envía nada ni se gasta el cupo del día."""
    repo.dispositivos.pop("u1")
    repo.poner_alerta("u1", "a1", {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "60000", "moneda": "bitcoin"})
    buzon = Buzon()
    resumen = servicio.actualizar_mercado(repo, Proveedores({"bitcoin": 60120}).cliente(), buzon, None, AHORA, sin_espera)
    assert buzon.enviados == [] and resumen["avisos"] == 0 and resumen["sinDispositivo"] == 1
    assert repo.avisos == {}
    assert repo.docs[("u1", "a1")]["estado"] == al.AVISADA
    assert repo.docs[("u1", "a1")]["envio"] == servicio.SIN_DISPOSITIVO


def test_cambiar_el_umbral_de_una_disparada_recalcula_el_rearme(repo):
    """C20: objetivo al alza de 100 a 120 tras dispararse: el rearme pasa de 99 a 118,80."""
    repo.poner_alerta("u1", "a1", {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "100", "moneda": "bitcoin",
                                   "unaVez": False})
    servicio.actualizar_mercado(repo, Proveedores({"bitcoin": 101}).cliente(), Buzon(), None, AHORA, sin_espera)
    assert repo.docs[("u1", "a1")]["estado"] == al.DISPARADA
    assert repo.docs[("u1", "a1")]["rearmeNum"] == pytest.approx(99.0)

    repo.actualizar_alerta("u1", "a1", {"umbral": "120", "umbralNum": 120.0})
    assert repo.docs[("u1", "a1")]["rearmeNum"] == pytest.approx(118.8)
    # A 110 (entre el rearme viejo y el nuevo) ya se rearma
    servicio.actualizar_mercado(repo, Proveedores({"bitcoin": 110}).cliente(), Buzon(), None, AHORA, sin_espera)
    assert repo.docs[("u1", "a1")]["estado"] == al.ACTIVA



def test_envio_fallido_y_sin_confirmar(repo):
    """C3: si FCM rechaza todos los móviles queda «FALLIDO»; si el envío falla a medias, «SIN_CONFIRMAR» y no se repite."""
    repo.poner_alerta("u1", "a1", {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "60000", "moneda": "bitcoin"})
    servicio.actualizar_mercado(repo, Proveedores({"bitcoin": 60120}).cliente(), Buzon(caducados=["tok-bueno", "tok-viejo"]),
                                None, AHORA, sin_espera)
    assert repo.docs[("u1", "a1")]["envio"] == servicio.FALLIDO and repo.docs[("u1", "a1")]["envioMoviles"] == 0

    repo.dispositivos["u1"] = {"tok-nuevo": AHORA}
    repo.poner_alerta("u1", "a2", {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "61000", "moneda": "bitcoin"})

    def roto(*_):
        raise RuntimeError("se cortó la conexión con FCM")

    resumen = servicio.actualizar_mercado(repo, Proveedores({"bitcoin": 61500}).cliente(), roto, None, AHORA, sin_espera)
    assert resumen["sinConfirmar"] == 1
    assert repo.docs[("u1", "a2")]["envio"] == servicio.SIN_CONFIRMAR
    assert repo.docs[("u1", "a2")]["estado"] == al.AVISADA  # No se vuelve a avisar en la siguiente ejecución
