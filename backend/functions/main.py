"""Cloud Functions de Monera (Python, 2ª generación, Madrid).

- actualizar_mercado: cada 5 minutos, precios de las monedas con alertas y evaluación de alertas.
- mantenimiento_diario: cierres diarios compartidos y limpieza de tokens.
- indexar_alerta: al crear, cambiar o borrar una alerta, mantiene los índices de sistema/.
- cortar_facturacion: freno de gasto conectado al presupuesto de Google Cloud.

Toda la lógica está en el paquete monera/; aquí solo se conecta con Firebase.
"""
import logging

import firebase_admin
import httpx
from firebase_admin import firestore
from firebase_functions import firestore_fn, options, pubsub_fn, scheduler_fn
from firebase_functions.params import PROJECT_ID, SecretParam

from monera import config, facturacion, notificaciones, servicio
from monera.firestore_repo import FirestoreRepositorio

logging.basicConfig(level=logging.INFO)
log = logging.getLogger("monera")

CLAVE_COINGECKO = SecretParam("COINGECKO_DEMO_KEY")
TEMA_PRESUPUESTO = "presupuesto-monera"  # Tema de Pub/Sub al que publica el presupuesto

options.set_global_options(region=config.REGION, memory=options.MemoryOption.MB_256, max_instances=1)

_app = None


def _repo() -> FirestoreRepositorio:
    global _app
    if _app is None:
        _app = firebase_admin.initialize_app()
    return FirestoreRepositorio(firestore.client())


def _http() -> httpx.Client:
    return httpx.Client(timeout=15, headers={"User-Agent": "monera-backend/1.0"})


@scheduler_fn.on_schedule(schedule="every 5 minutes", timezone="Europe/Madrid", timeout_sec=60,
                          region=config.REGION_PROGRAMADAS,
                          secrets=[CLAVE_COINGECKO], retry_count=0)
def actualizar_mercado(evento: scheduler_fn.ScheduledEvent) -> None:
    with _http() as http:
        resumen = servicio.actualizar_mercado(_repo(), http, notificaciones.enviar, CLAVE_COINGECKO.value or None)
    log.info("actualizar_mercado: %s", resumen)


@scheduler_fn.on_schedule(schedule="15 2 * * *", timezone="Europe/Madrid", timeout_sec=120, retry_count=1,
                          region=config.REGION_PROGRAMADAS)
def mantenimiento_diario(evento: scheduler_fn.ScheduledEvent) -> None:
    with _http() as http:
        resumen = servicio.mantenimiento_diario(_repo(), http)
    log.info("mantenimiento_diario: %s", resumen)


@firestore_fn.on_document_written(document="usuarios/{uid}/alertas/{alerta}", timeout_sec=30)
def indexar_alerta(evento: firestore_fn.Event[firestore_fn.Change[firestore_fn.DocumentSnapshot | None]]) -> None:
    antes = evento.data.before.to_dict() if evento.data.before and evento.data.before.exists else None
    despues = evento.data.after.to_dict() if evento.data.after and evento.data.after.exists else None
    servicio.indexar_alerta(_repo(), evento.params["uid"], evento.params["alerta"], antes, despues)


@pubsub_fn.on_message_published(topic=TEMA_PRESUPUESTO, timeout_sec=30)
def cortar_facturacion(evento: pubsub_fn.CloudEvent[pubsub_fn.MessagePublishedData]) -> None:
    coste, presupuesto = facturacion.coste_del_aviso(evento.data.message.data)
    log.info("Aviso de presupuesto: coste %.2f de %.2f", coste, presupuesto)
    if facturacion.hay_que_cortar(coste, 0.0):
        facturacion.desactivar_facturacion(PROJECT_ID.value)
