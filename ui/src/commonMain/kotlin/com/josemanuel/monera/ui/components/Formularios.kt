package com.josemanuel.monera.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Deja pasar solo la primera pulsación. Mientras un formulario se cierra sigue en pantalla unas décimas, y una
 * segunda pulsación en «Guardar» repetiría la escritura.
 */
class UnaVez {
    private var hecho = false

    fun hacer(accion: () -> Unit) {
        if (hecho) return
        hecho = true
        accion()
    }
}

/**
 * Sabe si el formulario abierto tiene algo escrito sin guardar, para preguntar antes de cerrarlo. Lo usan la flecha de
 * volver, el botón Atrás del sistema o del navegador y el menú.
 */
@Stable
class CambiosSinGuardar {
    private val formularios = mutableStateListOf<() -> Boolean>()
    private var pendiente by mutableStateOf<(() -> Unit)?>(null)

    val hay: Boolean get() = formularios.any { it() }
    val preguntando: Boolean get() = pendiente != null

    /** Hace [accion] ahora mismo si no se pierde nada; si se pierde, espera a la respuesta. Devuelve si la ha hecho ya. */
    fun salir(accion: () -> Unit): Boolean {
        if (hay) {
            pendiente = accion
            return false
        }
        accion()
        return true
    }

    fun seguirEditando() {
        pendiente = null
    }

    fun descartar() {
        val accion = pendiente
        pendiente = null
        formularios.clear()
        accion?.invoke()
    }

    internal fun vigilar(hayCambios: () -> Boolean) {
        formularios += hayCambios
    }

    internal fun olvidar(hayCambios: () -> Boolean) {
        formularios -= hayCambios
    }
}

val LocalCambiosSinGuardar = staticCompositionLocalOf { CambiosSinGuardar() }

/** Un formulario dice con esto si tiene algo escrito que aún no se ha guardado. */
@Composable
fun VigilarCambios(hayCambios: Boolean) {
    val cambios = LocalCambiosSinGuardar.current
    val actual = rememberUpdatedState(hayCambios)
    DisposableEffect(cambios) {
        val vigilante = { actual.value }
        cambios.vigilar(vigilante)
        onDispose { cambios.olvidar(vigilante) }
    }
}

/** La pregunta antes de perder lo escrito. Cada app la pone una vez, por encima de sus pantallas. */
@Composable
fun PreguntaCambiosSinGuardar(cambios: CambiosSinGuardar) {
    if (!cambios.preguntando) return
    AlertDialog(
        onDismissRequest = cambios::seguirEditando,
        title = { Text("¿Salir sin guardar?") },
        text = { Text("Perderás lo que has escrito.") },
        confirmButton = { TextButton(onClick = cambios::descartar) { Text("Salir sin guardar") } },
        dismissButton = { TextButton(onClick = cambios::seguirEditando) { Text("Seguir editando") } }
    )
}
