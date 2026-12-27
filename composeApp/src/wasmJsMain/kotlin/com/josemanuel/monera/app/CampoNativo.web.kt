@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.app

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.HtmlElementView
import com.josemanuel.monera.ui.components.Autorrelleno
import com.josemanuel.monera.ui.components.DatosCampoNativo
import org.w3c.dom.HTMLInputElement

/** Un <input> de verdad, transparente, dentro del marco que dibuja Compose. */
@Composable
internal fun CampoDelNavegador(datos: DatosCampoNativo, modifier: Modifier) {
    val actual by rememberUpdatedState(datos)
    val foco = remember { mutableListOf<FocusInteraction.Focus>() }
    val tinta = MaterialTheme.colorScheme.onSurface.css()
    val cursor = MaterialTheme.colorScheme.primary.css()
    HtmlElementView(
        factory = {
            crearCampo(
                alEscribir = { actual.onCambio(it) },
                alSeguir = { actual.onSiguiente() },
                alEnfocar = { dentro ->
                    if (dentro) FocusInteraction.Focus().let { foco += it; actual.interaccion.tryEmit(it) }
                    else foco.forEach { actual.interaccion.tryEmit(FocusInteraction.Unfocus(it)) }.also { foco.clear() }
                }
            ).also { if (datos.primero) enfocarSiHayRaton(it) }
        },
        modifier = modifier,
        update = { campo ->
            val (nombre, relleno) = when (datos.autorrelleno) {
                Autorrelleno.CORREO -> "username" to "username"
                Autorrelleno.CONTRASENA_ACTUAL -> "password" to "current-password"
                Autorrelleno.CONTRASENA_NUEVA -> "new-password" to "new-password"
            }
            prepararCampo(campo, datos.valor, nombre, relleno, datos.etiqueta, datos.oculto, datos.autorrelleno == Autorrelleno.CORREO, tinta, cursor)
        }
    )
}

private fun Color.css(): String {
    val argb = toArgb()
    return "rgb(${argb shr 16 and 255}, ${argb shr 8 and 255}, ${argb and 255})"
}

private fun crearCampo(alEscribir: (String) -> Unit, alSeguir: () -> Unit, alEnfocar: (Boolean) -> Unit): HTMLInputElement = js(
    """{
        const campo = document.createElement('input');
        campo.className = 'campo-acceso';
        campo.autocapitalize = 'off';
        campo.spellcheck = false;
        campo.style.cssText = 'border:0;outline:0;padding:0;margin:0;background:transparent;font:16px Roboto,system-ui,sans-serif;letter-spacing:.5px';
        // El gestor de contraseñas avisa unas veces con «input» y otras con «change»
        for (const aviso of ['input', 'change']) campo.addEventListener(aviso, () => alEscribir(campo.value));
        campo.addEventListener('focus', () => alEnfocar(true));
        campo.addEventListener('blur', () => alEnfocar(false));
        campo.addEventListener('keydown', (e) => {
            // Lo que se escribe aquí no es para los atajos de la página
            if (e.key !== 'Tab') e.stopPropagation();
            if (e.key === 'Enter' && !e.isComposing) { e.preventDefault(); alSeguir(); }
        });
        return campo;
    }"""
)

private fun prepararCampo(
    campo: HTMLInputElement, valor: String, nombre: String, relleno: String, etiqueta: String, oculto: Boolean, correo: Boolean, tinta: String, cursor: String
) {
    js(
        """{
        // Solo si ha cambiado por otro lado: reescribirlo movería el cursor
        if (campo.value !== valor) campo.value = valor;
        campo.name = nombre;
        campo.autocomplete = relleno;
        campo.type = correo ? 'email' : (oculto ? 'password' : 'text');
        campo.setAttribute('aria-label', etiqueta);
        campo.style.color = tinta;
        campo.style.caretColor = cursor;
    }"""
    )
}

/** Con pantalla táctil no: abriría el teclado antes de que se haya visto la pantalla. */
private fun enfocarSiHayRaton(campo: HTMLInputElement) {
    js("{ if (matchMedia('(pointer: fine)').matches) setTimeout(() => campo.focus({ preventScroll: true }), 60); }")
}
