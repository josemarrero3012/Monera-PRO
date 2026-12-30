package com.josemanuel.monera.app

import com.josemanuel.monera.ui.components.DatosCampoNativo
import androidx.compose.ui.Modifier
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
 * Pone el teclado y la barra de estado del teléfono en claro o en oscuro, como la app; null, como diga el sistema.
 * En la web no hace falta: el navegador no dibuja nada dentro de la página.
 */
@Composable
expect fun AparienciaDelSistema(oscuro: Boolean?)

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

/**
 * Da a la persona un fichero de texto: en la web se descarga y en el iPhone se abre la hoja de compartir, donde se
 * puede guardar en Archivos. Devuelve false si no se puede.
 */
internal expect fun guardarFichero(nombre: String, contenido: String): Boolean

/** El campo de texto de las pantallas de acceso que entiende el gestor de contraseñas; null si vale el de Compose. */
internal expect fun campoNativo(): (@Composable (DatosCampoNativo, Modifier) -> Unit)?
