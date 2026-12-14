"""Envío de avisos con Firebase Cloud Messaging (gratis en cualquier plan)."""
import logging

from firebase_admin import messaging

log = logging.getLogger(__name__)

_CADUCADO = ("UNREGISTERED", "INVALID_ARGUMENT", "SENDER_ID_MISMATCH")


def enviar(tokens: list[str], titulo: str, cuerpo: str, datos: dict) -> list[str]:
    """Envía a todos los dispositivos del usuario. Devuelve los tokens que FCM da por caducados."""
    mensaje = messaging.MulticastMessage(
        tokens=tokens,
        notification=messaging.Notification(title=titulo, body=cuerpo),
        data={k: str(v) for k, v in datos.items()},
        android=messaging.AndroidConfig(priority="high", notification=messaging.AndroidNotification(channel_id="alertas")),
    )
    respuesta = messaging.send_each_for_multicast(mensaje)
    caducados = []
    for token, envio in zip(tokens, respuesta.responses):
        if envio.success:
            continue
        codigo = getattr(envio.exception, "code", "")
        if any(c in str(codigo).upper() for c in _CADUCADO) or isinstance(envio.exception, messaging.UnregisteredError):
            caducados.append(token)
        else:
            log.error("FCM no pudo enviar un aviso: %s", envio.exception)
    return caducados
