package com.josemanuel.monera.app

import androidx.compose.runtime.Composable
import com.josemanuel.monera.viewmodel.ResultadoGuardado

/**
 * Une el botón Atrás del navegador con las pantallas abiertas: [profundidad] es cuántas hay sobre la Cartera, y
 * [onIrA] deja solo las que toquen y dice si lo ha hecho: si pregunta antes, porque hay algo sin guardar, el navegador
 * vuelve a donde estaba. En el iPhone no hay botón Atrás y no hace nada.
 */
@Composable
expect fun AtrasDelSistema(profundidad: Int, onIrA: (Int) -> Boolean)

/**
 * Si se ha llegado desde un enlace que pide crear cuenta (`#registro` en la web). Solo cuenta la primera vez: al cerrar
 * sesión después se vuelve a «Iniciar sesión». Con `#entrar`, o sin nada, se empieza por iniciar sesión.
 */
internal expect fun enlacePideRegistro(): Boolean

/** El servidor no ha contestado: la escritura queda pendiente de subir (en la web, mientras no se cierre la pestaña). */
internal fun guardadoSinRed(): ResultadoGuardado {
    vigilarEscriturasPendientes()
    return ResultadoGuardado.EN_EL_MOVIL
}

/** En la web, avisa antes de cerrar la pestaña con algo sin subir. El iPhone lo guarda y lo sube al volver a abrir. */
internal expect fun vigilarEscriturasPendientes()
