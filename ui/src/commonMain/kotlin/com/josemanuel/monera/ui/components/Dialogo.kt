package com.josemanuel.monera.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.josemanuel.monera.ui.theme.EstilosMonera

/**
 * El único diálogo de la app: una pregunta, lo que pasa si se acepta y dos botones. Atrás, Escape y pulsar fuera lo
 * cierran sin hacer nada. Con [ocupado] no se puede cerrar ni volver a pulsar.
 */
@Composable
fun DialogoMonera(
    titulo: String,
    texto: String,
    confirmar: String,
    onConfirmar: () -> Unit,
    onCerrar: () -> Unit,
    cancelar: String = "Cancelar",
    peligroso: Boolean = false,
    ocupado: Boolean = false,
    contenido: (@Composable ColumnScope.() -> Unit)? = null
) {
    Dialog(onDismissRequest = { if (!ocupado) onCerrar() }) {
        Surface(
            shape = RoundedCornerShape(Medidas.radioPanel),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().semantics { paneTitle = titulo }
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(titulo, style = EstilosMonera.tituloBloque, modifier = Modifier.semantics { heading() })
                Text(texto, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                contenido?.invoke(this)
                val aceptar: @Composable (Modifier) -> Unit = {
                    BotonPrincipal(confirmar, onConfirmar, it, icono = null, activo = !ocupado, peligroso = peligroso)
                }
                val dejar: @Composable (Modifier) -> Unit = {
                    BotonPrincipal(cancelar, onCerrar, it, icono = null, activo = !ocupado, secundario = true)
                }
                // Dos textos largos, o la letra grande, no caben uno al lado del otro
                if (letraGrande() || confirmar.length + cancelar.length > 22) {
                    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        aceptar(Modifier.fillMaxWidth())
                        dejar(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        dejar(Modifier.weight(1f))
                        aceptar(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
