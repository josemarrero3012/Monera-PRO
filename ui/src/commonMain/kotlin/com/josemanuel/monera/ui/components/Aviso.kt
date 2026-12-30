package com.josemanuel.monera.ui.components

import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Mensaje breve que la app muestra arriba: título, una línea opcional de detalle, si es un error y qué se puede hacer. */
data class Aviso(
    val titulo: String,
    val detalle: String? = null,
    val esError: Boolean = false,
    /** Botón del aviso: «Deshacer», «Reintentar»… */
    val accion: AccionAviso? = null
)

class AccionAviso(val texto: String, val hacer: () -> Unit)

/** Lo que dura un aviso en pantalla. Quien tenga puesto más tiempo en los ajustes de accesibilidad lo ve más rato. */
private const val DURACION_AVISO = 4_000L

/** Con un botón, más: hay que leerlo, decidir y pulsarlo. */
private const val DURACION_CON_ACCION = 9_000L

/** Envoltorio para pasar un [Aviso] por el SnackbarHostState de Material (cola y cierre automático). */
private class AvisoVisuals(val aviso: Aviso) : SnackbarVisuals {
    override val message: String = aviso.titulo
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Short
}

/** Cierra el aviso que se esté viendo y muestra el nuevo (no se acumulan en cola). */
suspend fun SnackbarHostState.mostrarAviso(aviso: Aviso) {
    currentSnackbarData?.dismiss()
    showSnackbar(AvisoVisuals(aviso))
}

private fun SnackbarData.comoAviso(): Aviso =
    (visuals as? AvisoVisuals)?.aviso ?: Aviso(visuals.message)

/**
 * Zona de avisos: se coloca arriba de la pantalla, para no tapar nunca los botones flotantes.
 * La tarjeta baja desde arriba y se va sola; un toque la cierra antes.
 */
@Composable
fun AvisoHost(estado: SnackbarHostState, modifier: Modifier = Modifier) {
    val actual = estado.currentSnackbarData
    // Se guarda el último aviso para poder animar su salida cuando ya no hay datos
    var ultimo by remember { mutableStateOf<Aviso?>(null) }
    if (actual != null) ultimo = actual.comoAviso()

    // El SnackbarHost de Material es quien cuenta el tiempo; al no usarlo, hay que contarlo aquí o el aviso no se iría
    val accesibilidad = LocalAccessibilityManager.current
    LaunchedEffect(actual) {
        if (actual == null) return@LaunchedEffect
        val conAccion = actual.comoAviso().accion != null
        val duracion = if (conAccion) DURACION_CON_ACCION else DURACION_AVISO
        delay(accesibilidad?.calculateRecommendedTimeoutMillis(duracion, containsText = true, containsControls = conAccion) ?: duracion)
        actual.dismiss()
    }

    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = actual != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            ultimo?.let { aviso ->
                TarjetaAviso(aviso = aviso, onClick = { actual?.dismiss() })
            }
        }
    }
}

@Composable
private fun TarjetaAviso(aviso: Aviso, onClick: () -> Unit) {
    val esquema = MaterialTheme.colorScheme
    val oscuro = esquema.background.luminance() < 0.5f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Medidas.radioPanel),
        color = if (oscuro) esquema.surfaceContainerHigh else esquema.surface,
        contentColor = esquema.onSurface,
        border = BorderStroke(1.dp, esquema.outlineVariant),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (aviso.esError) esquema.errorContainer else esquema.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (aviso.esError) Icons.Default.Close else Icons.Default.Check,
                        contentDescription = null,
                        tint = if (aviso.esError) esquema.error else esquema.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f).padding(vertical = 2.dp)) {
                Text(
                    text = aviso.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                aviso.detalle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = esquema.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            aviso.accion?.let { accion ->
                // Se cierra al pulsarlo, así que no se puede deshacer o reintentar dos veces
                TextButton(onClick = { onClick(); accion.hacer() }) { Text(accion.texto, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
