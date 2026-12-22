"""Envío de avisos con Firebase Cloud Messaging (gratis en cualquier plan)."""
import logging

from firebase_admin import messaging

log = logging.getLogger(__name__)

_CADUCADO = ("UNREGISTERED", "INVALID_ARGUMENT", "SENDER_ID_MISMATCH")


def mensaje_datos(titulo: str, cuerpo: str, datos: dict) -> dict[str, str]:
    """Contenido del aviso. Va solo en «data» para que la app lo muestre ella misma: así comprueba que es de la
    cuenta con la sesión abierta y respeta «ocultar importes» antes de enseñar nada."""
    return {k: str(v) for k, v in datos.items()} | {"titulo": titulo, "cuerpo": cuerpo}


def enviar(tokens: list[str], titulo: str, cuerpo: str, datos: dict) -> tuple[int, list[str]]:
    """Envía a todos los dispositivos del usuario. Devuelve cuántos aceptó FCM y los tokens que da por caducados."""
    mensaje = messaging.MulticastMessage(
        tokens=tokens,
        data=mensaje_datos(titulo, cuerpo, datos),
        android=messaging.AndroidConfig(priority="high"),
    )
    respuesta = messaging.send_each_for_multicast(mensaje)
    caducados, aceptados = [], 0
    for token, envio in zip(tokens, respuesta.responses):
        if envio.success:
            aceptados += 1
            continue
        codigo = getattr(envio.exception, "code", "")
        if any(c in str(codigo).upper() for c in _CADUCADO) or isinstance(envio.exception, messaging.UnregisteredError):
            caducados.append(token)
        else:
            log.error("FCM no pudo enviar un aviso: %s", envio.exception)
    return aceptados, caducados
