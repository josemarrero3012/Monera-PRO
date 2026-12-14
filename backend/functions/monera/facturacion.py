"""Freno de gasto: si el presupuesto de Google Cloud detecta cualquier cargo, desactiva la facturación.

Es el método que documenta Google («Disable billing usage with notifications»). Al desactivarla, el proyecto
vuelve a las cuotas del plan Spark: las funciones dejan de ejecutarse, pero la app sigue funcionando porque
los precios los pide el móvil. Para reactivarla basta con volver a vincular la cuenta de facturación.
"""
import base64
import json
import logging

import google.auth
from google.auth.transport.requests import AuthorizedSession

log = logging.getLogger(__name__)

API = "https://cloudbilling.googleapis.com/v1"


def coste_del_aviso(datos_pubsub: str | bytes) -> tuple[float, float]:
    """Lee (coste, presupuesto) del mensaje que Cloud Billing publica en el tema del presupuesto."""
    if isinstance(datos_pubsub, str):
        datos_pubsub = base64.b64decode(datos_pubsub)
    aviso = json.loads(datos_pubsub)
    return float(aviso.get("costAmount", 0)), float(aviso.get("budgetAmount", 0))


def hay_que_cortar(coste: float, limite: float) -> bool:
    """Cortamos con cualquier cargo por encima de `limite` (por defecto 0 €: coste cero)."""
    return coste > limite


def desactivar_facturacion(proyecto: str, sesion: AuthorizedSession | None = None) -> bool:
    """Desvincula la cuenta de facturación del proyecto. Devuelve True si estaba vinculada y se ha cortado."""
    if sesion is None:
        credenciales, _ = google.auth.default(scopes=["https://www.googleapis.com/auth/cloud-billing"])
        sesion = AuthorizedSession(credenciales)
    ruta = f"{API}/projects/{proyecto}/billingInfo"
    actual = sesion.get(ruta)
    actual.raise_for_status()
    if not actual.json().get("billingEnabled"):
        log.info("La facturación ya estaba desactivada en %s", proyecto)
        return False
    respuesta = sesion.put(ruta, json={"billingAccountName": ""})
    respuesta.raise_for_status()
    log.warning("Facturación DESACTIVADA en %s para mantener el coste en cero", proyecto)
    return True
