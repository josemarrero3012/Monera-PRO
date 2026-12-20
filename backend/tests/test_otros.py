import base64
import json
import re
from pathlib import Path

from monera import facturacion
from monera.catalogo import CATALOGO

# Catálogo común de Android e iOS (módulo shared)
KOTLIN = Path(__file__).resolve().parents[2] / "shared/src/commonMain/kotlin/com/josemanuel/monera/data/FichaCripto.kt"


def test_catalogo_igual_que_la_app():
    ids = re.findall(r'^\s+[A-Z0-9_]+\("[^"]+", "[^"]+", 0x[0-9A-F]+, "([^"]+)"\)', KOTLIN.read_text(), re.M)
    assert ids and tuple(ids) == CATALOGO


def test_freno_de_facturacion():
    mensaje = base64.b64encode(json.dumps({"costAmount": 0.01, "budgetAmount": 1.0}).encode()).decode()
    assert facturacion.coste_del_aviso(mensaje) == (0.01, 1.0)
    assert facturacion.hay_que_cortar(0.01, 0.0)
    assert not facturacion.hay_que_cortar(0.0, 0.0)


class SesionFalsa:
    def __init__(self, activa):
        self.activa, self.puestos = activa, []

    def get(self, url):
        return Respuesta({"billingEnabled": self.activa})

    def put(self, url, json):
        self.puestos.append((url, json))
        return Respuesta({})


class Respuesta:
    def __init__(self, datos):
        self.datos = datos

    def raise_for_status(self):
        pass

    def json(self):
        return self.datos


def test_desactivar_facturacion():
    sesion = SesionFalsa(activa=True)
    assert facturacion.desactivar_facturacion("monera-pro-ac77c", sesion)
    assert sesion.puestos == [("https://cloudbilling.googleapis.com/v1/projects/monera-pro-ac77c/billingInfo", {"billingAccountName": ""})]
    assert not facturacion.desactivar_facturacion("monera-pro-ac77c", SesionFalsa(activa=False))


def test_el_aviso_va_solo_en_datos_para_que_la_app_lo_filtre():
    from monera.notificaciones import mensaje_datos
    datos = mensaje_datos("Título", "Cuerpo", {"alerta": "a1", "uid": "u1"})
    assert datos == {"alerta": "a1", "uid": "u1", "titulo": "Título", "cuerpo": "Cuerpo"}
    assert all(isinstance(v, str) for v in datos.values())
