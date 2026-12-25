package com.josemanuel.monera.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/** Qué se escribe en un campo de acceso, para que el gestor de contraseñas lo reconozca. */
enum class Autorrelleno { CORREO, CONTRASENA_ACTUAL, CONTRASENA_NUEVA }

/** Lo que hay que saber para pintar el texto de un campo de acceso con un campo del propio navegador. */
class DatosCampoNativo(
    val valor: String,
    val onCambio: (String) -> Unit,
    val etiqueta: String,
    val autorrelleno: Autorrelleno,
    val oculto: Boolean,
    /** Pone el cursor aquí al abrir la pantalla. */
    val primero: Boolean,
    /** Tecla Intro: el siguiente campo o, en el último, enviar. */
    val onSiguiente: () -> Unit,
    /** Se le avisa del foco del campo, para que el borde y la etiqueta respondan. */
    val interaccion: MutableInteractionSource
)

/**
 * El campo de texto del navegador, en las pantallas de acceso de la web: los que dibuja Compose no los ve el gestor de
 * contraseñas. En Android y iPhone es null y se usa el de Compose, que sí habla con el del sistema.
 */
val LocalCampoNativo = staticCompositionLocalOf<(@Composable (DatosCampoNativo, Modifier) -> Unit)?> { null }
