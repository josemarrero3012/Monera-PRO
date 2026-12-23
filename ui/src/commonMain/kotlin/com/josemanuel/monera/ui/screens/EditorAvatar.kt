package com.josemanuel.monera.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.ColorAvatar
import com.josemanuel.monera.ui.components.DibujoAvatar
import com.josemanuel.monera.ui.components.FondoAvatar
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.movimientoReducido

/**
 * Los botones para hacer o elegir una foto; cada app pone los suyos. Al elegirla avisan con «preparando» y después
 * entregan el JPEG ya recortado y su vista previa, o null si no se ha podido leer.
 */
typealias BotonesFoto = @Composable (preparando: () -> Unit, lista: (ByteArray?, ImageBitmap?) -> Unit) -> Unit

/**
 * Elegir cómo te ven: el personaje en grande, moviéndose, con sus colores debajo. Lo usan la hoja de Perfil y el
 * formulario de crear o editar el perfil. Con una foto elegida ([avatar] es una foto) no hay ningún personaje marcado.
 */
@Composable
internal fun EditorAvatar(
    avatar: Avatar,
    iniciales: String,
    dibujo: DibujoAvatar,
    color: ColorAvatar,
    fondo: FondoAvatar,
    onDibujo: (DibujoAvatar) -> Unit,
    onColor: (ColorAvatar) -> Unit,
    onFondo: (FondoAvatar) -> Unit,
    preparandoFoto: Boolean = false,
    fotos: (@Composable () -> Unit)? = null
) {
    val conDibujo = avatar is Avatar.Dibujo
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(contentAlignment = Alignment.Center) {
            CirculoAvatar(avatar, iniciales, 136.dp, animado = true)
            if (preparandoFoto) MonedaCargando()
        }
        if (fotos != null) {
            Spacer(Modifier.height(14.dp))
            Box(Modifier.widthIn(max = 360.dp)) { fotos() }
        }
        Spacer(Modifier.height(18.dp))
        DibujoAvatar.entries.chunked(6).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(bottom = 8.dp)) {
                fila.forEach { d ->
                    Opcion(d.etiqueta, conDibujo && d == dibujo, { onDibujo(d) }, Modifier.weight(1f)) {
                        CirculoAvatar(Avatar.Dibujo(d, color, fondo), "", 48.dp, Modifier.fillMaxSize())
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Muestras(ColorAvatar.entries, "Color", { it.etiqueta }, { it.color }, { conDibujo && it == color }, onColor)
        Spacer(Modifier.height(10.dp))
        Muestras(FondoAvatar.entries, "Fondo", { it.etiqueta }, { it.color }, { conDibujo && it == fondo }, onFondo)
    }
}

/** Una fila de colores. Los nombres no se escriben: los dice el lector de pantalla. */
@Composable
private fun <T> Muestras(opciones: List<T>, grupo: String, etiqueta: (T) -> String, color: (T) -> Color, elegida: (T) -> Boolean, onElegir: (T) -> Unit) {
    // Todas las filas reparten el ancho entre ocho: los colores miden igual aunque haya menos
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
        val sobran = (FondoAvatar.entries.size - opciones.size) / 2f
        if (sobran > 0) Spacer(Modifier.weight(sobran))
        opciones.forEach { o ->
            Opcion("$grupo ${etiqueta(o).lowercase()}", elegida(o), { onElegir(o) }, Modifier.weight(1f)) {
                Box(
                    Modifier.fillMaxSize().clip(CircleShape).background(color(o))
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), CircleShape)
                )
            }
        }
        if (sobran > 0) Spacer(Modifier.weight(sobran))
    }
}

/** Un círculo que se puede elegir: el elegido lleva un anillo de tinta. */
@Composable
private fun Opcion(descripcion: String, elegida: Boolean, onClick: () -> Unit, modifier: Modifier, contenido: @Composable () -> Unit) {
    val reducido = movimientoReducido()
    val escala by animateFloatAsState(
        if (elegida || reducido) 1f else 0.94f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .then(if (elegida) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
            .semantics { contentDescription = descripcion; selected = elegida }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(5.dp)
            .graphicsLayer { scaleX = escala; scaleY = escala }
    ) { contenido() }
}
