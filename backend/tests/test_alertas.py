from decimal import Decimal as D

from monera import alertas as al


def alerta(**campos):
    datos = {"tipo": "PRECIO", "direccion": "ARRIBA", "umbral": "60000", "moneda": "bitcoin", "nombre": "Bitcoin"} | campos
    return al.Alerta.desde_documento("u1", "a1", datos)


def test_documento_invalido_se_ignora():
    assert al.Alerta.desde_documento("u", "a", {"tipo": "OTRO", "umbral": "1", "moneda": "x"}) is None
    assert al.Alerta.desde_documento("u", "a", {"tipo": "PRECIO", "umbral": "-1", "moneda": "x"}) is None
    assert al.Alerta.desde_documento("u", "a", {"tipo": "CARTERA", "umbral": "20000"}) is None


def test_alerta_de_una_vez_salta_y_queda_avisada():
    r = al.evaluar(alerta(), D("60120"))
    assert r.disparar and r.cambios["estado"] == al.AVISADA


def test_no_salta_antes_de_tiempo():
    r = al.evaluar(alerta(), D("59999.99"))
    assert not r.disparar and not r.cambios


def test_alerta_repetible_se_rearma_con_margen_del_1_por_ciento():
    repetible = alerta(unaVez=False)
    r = al.evaluar(repetible, D("60000"))
    assert r.disparar and r.cambios == {"estado": al.DISPARADA, "rearmeNum": 59400.0}
    disparada = alerta(unaVez=False, estado=al.DISPARADA)
    assert al.evaluar(disparada, D("59500")).cambios == {}
    assert al.evaluar(disparada, D("59400")).cambios == {"estado": al.ACTIVA, "rearmeNum": None}


def test_caida_porcentual():
    caida = alerta(tipo="VARIACION", direccion="ABAJO", umbral="1300", porcentaje="5", moneda="ethereum", nombre="Ethereum")
    assert al.evaluar(caida, D("1299.5")).disparar
    titulo, cuerpo = al.texto_aviso(caida, D("1299.5"))
    assert titulo == "Ethereum ha caído un 5 %"
    assert cuerpo.startswith("Ahora está a 1.299,50 €.")


def test_cartera_suma_unidades_por_precio():
    cartera = alerta(tipo="CARTERA", umbral="2000", posiciones={"ripple": "1000", "ethereum": "0,52"})
    precios = {"ripple": D("0.73"), "ethereum": D("1368")}
    assert al.valor_cartera(cartera, precios) == D("1441.36")
    assert al.evaluar(cartera, al.valor_observado(cartera, precios)).disparar is False
    assert al.valor_cartera(cartera, {"ripple": D("1")}) is None  # Falta un precio: no se evalúa


def test_textos_de_los_avisos():
    assert al.texto_aviso(alerta(), D("60120")) == (
        "Bitcoin ha superado los 60.000 €", "Ahora está a 60.120 €. Toca para ver el detalle. La alerta queda en pausa.")
    staking = alerta(tipo="STAKING", umbral="18.27", objetivo="500", moneda="celium", nombre="lium SN51", unaVez=False)
    assert al.texto_aviso(staking, D("18.3")) == ("Se ha cumplido tu alerta de staking", "Abre Monera para ver el detalle.")


def test_avisos_personales_sin_importes_ni_activos():
    casos = [
        alerta(tipo="CARTERA", umbral="2000", posiciones={"ripple": "1000"}),
        alerta(tipo="STAKING", umbral="18.27", objetivo="500", moneda="celium", nombre="lium SN51"),
        alerta(tipo="PRECIO_MEDIO", umbral="41234.56", moneda="bitcoin", nombre="Bitcoin"),
    ]
    for a in casos:
        titulo, cuerpo = al.texto_aviso(a, D("54321"))
        texto = titulo + " " + cuerpo
        assert "€" not in texto and not any(c.isdigit() for c in texto), texto
        assert "Bitcoin" not in texto and "SN51" not in texto, texto


def test_consultas_necesarias_solo_para_lo_que_cruza():
    indice = {"arriba": 60000.0, "abajo": 45000.0, "rearmeArriba": 50000.0}
    assert al.consultas_necesarias(indice, D("55000")) == []
    assert al.consultas_necesarias(indice, D("61000")) == [(al.ACTIVA, al.ARRIBA)]
    assert al.consultas_necesarias(indice, D("44000")) == [(al.ACTIVA, al.ABAJO), (al.DISPARADA, al.ARRIBA)]


def test_indice_de_una_moneda():
    assert al.indice_moneda([D(60000), D(70000)], [D(45000)], [], []) == {"arriba": 60000.0, "abajo": 45000.0}
    assert al.indice_moneda([], [], [], []) is None
