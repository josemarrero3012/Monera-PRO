from datetime import datetime, timezone

from monera import config, consumo

AHORA = datetime(2026, 12, 14, 12, 0, tzinfo=timezone.utc)


def test_cuenta_por_mes_y_dia():
    estado = consumo.anotar_llamada({}, AHORA)
    assert estado == {"mes": "2026-12", "dia": "2026-12-14", "coingeckoMes": 1, "coingeckoDia": 1}
    mañana = datetime(2026, 12, 15, tzinfo=timezone.utc)
    assert consumo.anotar_llamada(estado, mañana)["coingeckoDia"] == 1
    assert consumo.anotar_llamada(estado, mañana)["coingeckoMes"] == 2


def test_respeta_la_cuota_del_plan_demo():
    lleno = {"mes": "2026-12", "dia": "2026-12-14", "coingeckoMes": config.COINGECKO_LIMITE_MES, "coingeckoDia": 0}
    assert not consumo.puede_llamar_coingecko(lleno, AHORA, 0).llamar
    dia_lleno = {"mes": "2026-12", "dia": "2026-12-14", "coingeckoMes": 0, "coingeckoDia": config.COINGECKO_LIMITE_DIA}
    assert not consumo.puede_llamar_coingecko(dia_lleno, AHORA, 0).llamar
    assert consumo.puede_llamar_coingecko({}, AHORA, 0).llamar


def test_modo_ahorro_desde_el_80_por_ciento():
    casi = {"mes": "2026-12", "coingeckoMes": int(config.COINGECKO_LIMITE_MES * 0.85)}
    assert consumo.puede_llamar_coingecko(casi, AHORA, 2).llamar
    assert not consumo.puede_llamar_coingecko(casi, AHORA, 3).llamar


def test_cortocircuito_tras_tres_fallos():
    estado = {}
    for _ in range(config.FALLOS_PARA_CORTAR):
        estado |= consumo.anotar_resultado(estado, "coingecko", False, AHORA)
    assert estado["coingeckoPausadoHasta"] == AHORA.timestamp() + config.PAUSA_TRAS_FALLOS_S
    assert consumo.puede_llamar_coingecko(estado, AHORA, 0).motivo == "cortocircuito"
    estado |= consumo.anotar_resultado(estado, "coingecko", True, AHORA)
    assert consumo.puede_llamar_coingecko(estado, AHORA, 0).llamar
