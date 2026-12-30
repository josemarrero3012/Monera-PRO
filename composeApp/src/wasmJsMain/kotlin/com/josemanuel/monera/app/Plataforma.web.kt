@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.app

import com.josemanuel.monera.ui.components.DatosCampoNativo
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

private fun nivelActual(): Int = js("(history.state && history.state.monera) || 0")
private fun subirNivel(nivel: Int) { js("history.pushState({ monera: nivel }, '')") }
private fun moverHistorial(pasos: Int) { js("history.go(pasos)") }
private fun escucharHistorial(alMover: () -> Unit): JsAny = js("{ const f = () => alMover(); addEventListener('popstate', f); return f; }")
private fun dejarDeEscuchar(escucha: JsAny) { js("removeEventListener('popstate', escucha)") }

@Composable
actual fun AparienciaDelSistema(oscuro: Boolean?) = Unit

/**
 * Cada pantalla abierta es una entrada del historial del navegador, numerada. Al ir atrás se cierran las que sobran;
 * si se cierra una desde la app, se retrocede también en el historial. «Adelante» no reabre pantallas: se deshace.
 */
@Composable
actual fun AtrasDelSistema(profundidad: Int, onIrA: (Int) -> Boolean) {
    val actual by rememberUpdatedState(profundidad)
    val irA by rememberUpdatedState(onIrA)
    DisposableEffect(Unit) {
        val escucha = escucharHistorial {
            val nivel = nivelActual()
            val antes = actual
            // Si la app se queda en la pantalla, el historial también: si no, el siguiente «atrás» saldría de Monera
            if (nivel > antes || (nivel < antes && !irA(nivel))) moverHistorial(antes - nivel)
        }
        onDispose { dejarDeEscuchar(escucha) }
    }
    LaunchedEffect(profundidad) {
        val nivel = nivelActual()
        if (profundidad > nivel) (nivel + 1..profundidad).forEach(::subirNivel)
        else if (profundidad < nivel) moverHistorial(profundidad - nivel)
    }
}

private fun avisarAlCerrar(activo: Boolean) {
    js("window.onbeforeunload = activo ? (e) => { e.preventDefault(); return ''; } : null")
}

private val alcance = MainScope()
private var vigilando = false

internal actual fun vigilarEscriturasPendientes() {
    if (vigilando) return
    vigilando = true
    avisarAlCerrar(true)
    alcance.launch {
        // Acaba cuando el servidor confirma lo pendiente; si se cambia de cuenta falla, y ya no queda nada por subir
        runCatching { Firebase.firestore.waitForPendingWrites() }
        vigilando = false
        avisarAlCerrar(false)
    }
}

/** Lee lo que va tras la almohadilla y lo quita de la dirección, sin añadir nada al historial. */
private fun consumirAncla(): String =
    js("{ const a = location.hash; if (a) history.replaceState(history.state, '', location.pathname + location.search); return a; }")

internal actual fun enlacePideRegistro(): Boolean = consumirAncla() == "#registro"

internal actual fun guardarFichero(nombre: String, contenido: String): Boolean = descargar(nombre, contenido)

private fun descargar(nombre: String, contenido: String): Boolean = js(
    """{
        const direccion = URL.createObjectURL(new Blob([contenido], { type: 'text/csv;charset=utf-8' }));
        const enlace = document.createElement('a');
        enlace.href = direccion;
        enlace.download = nombre;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(direccion), 60000);
        return true;
    }"""
)

internal actual fun campoNativo(): (@Composable (DatosCampoNativo, Modifier) -> Unit)? = { datos, modifier -> CampoDelNavegador(datos, modifier) }
