package com.josemanuel.monera.ui.escritorio

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.focusable
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.Medidas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.recursos.Res
import com.josemanuel.monera.ui.recursos.logo_monera
import com.josemanuel.monera.ui.theme.EstilosMonera
import org.jetbrains.compose.resources.painterResource

/** Los sitios fijos de la app en ordenador, en el orden del menú. */
enum class Seccion(val titulo: String) {
    CARTERA("Cartera"),
    MERCADO("Mercado"),
    OPERACIONES("Operaciones"),
    EARN("Staking"),
    RESUMEN("Resumen semanal"),
    ALERTAS("Alertas"),
    AMIGOS("Amigos");

    internal val icono: ImageVector
        get() = when (this) {
            CARTERA -> IconosMonera.Cartera
            MERCADO -> IconosMonera.Mercado
            OPERACIONES -> IconosMonera.Historial
            EARN -> IconosMonera.Brote
            RESUMEN -> IconosMonera.Calendario
            ALERTAS -> IconosMonera.Campana
            AMIGOS -> IconosMonera.Usuarios
        }
}

/** Menú lateral fijo de la app en ordenador. */
@Composable
fun MenuLateral(
    actual: Seccion?,
    perfilAbierto: Boolean,
    onSeccion: (Seccion) -> Unit,
    onNuevaOperacion: () -> Unit,
    avisos: Map<Seccion, Int>,
    avatar: Avatar,
    iniciales: String,
    nombre: String,
    onPerfil: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxHeight().width(ANCHO_MENU).padding(horizontal = 12.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, bottom = 22.dp)) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(Medidas.radioPieza)).background(Color.White), contentAlignment = Alignment.Center) {
                Image(painterResource(Res.drawable.logo_monera), contentDescription = null, modifier = Modifier.requiredSize(52.dp))
            }
            Text("Monera", style = EstilosMonera.titulo, modifier = Modifier.padding(start = 10.dp))
        }
        BotonCompacto("Nueva operación", Icons.Default.Add, onNuevaOperacion, Modifier.fillMaxWidth().padding(bottom = 16.dp))
        Seccion.entries.forEach { s ->
            OpcionMenu(s.titulo, s.icono, elegida = s == actual, aviso = avisos[s] ?: 0) { onSeccion(s) }
        }
        Spacer(Modifier.weight(1f))
        FilaMenu(elegida = perfilAbierto, etiqueta = "Perfil y ajustes", onClick = onPerfil) {
            CirculoAvatar(avatar, iniciales, 30.dp)
            Text(
                nombre.ifEmpty { "Perfil" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(IconosMonera.Ajustes, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
        }
    }
}

val ANCHO_MENU = 224.dp

@Composable
private fun OpcionMenu(texto: String, icono: ImageVector, elegida: Boolean, aviso: Int, onClick: () -> Unit) {
    FilaMenu(elegida, texto, onClick) {
        val color = if (elegida) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(19.dp))
        Text(texto, style = EstilosMonera.nombre.copy(fontSize = EstilosMonera.boton.fontSize), color = color, maxLines = 1, modifier = Modifier.weight(1f))
        if (aviso > 0) Text(aviso.toString(), style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FilaMenu(elegida: Boolean, etiqueta: String, onClick: () -> Unit, contenido: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    val encima by interaccion.collectIsHoveredAsState()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(Medidas.radioPieza))
            .background(
                when {
                    elegida -> MaterialTheme.colorScheme.primaryContainer
                    encima -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                    else -> Color.Transparent
                }
            )
            .hoverable(interaccion)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .clearAndSetSemantics { selected = elegida; role = Role.Tab; contentDescription = etiqueta }
            .height(40.dp)
            .padding(horizontal = 11.dp),
        content = contenido
    )
}

/** El botón de la app a la medida de una cabecera de página. */
@Composable
fun BotonCompacto(texto: String, icono: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier) =
    BotonPrincipal(texto, onClick, modifier, icono = icono, compacto = true)

/** Acceso a buscar cualquier cripto, arriba a la derecha de la Cartera. */
@Composable
fun BuscadorEscritorio(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Medidas.radioPieza),
        color = colorPanel().copy(alpha = 0.72f),
        modifier = modifier.width(260.dp).pointerHoverIcon(PointerIcon.Text)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.height(40.dp).padding(horizontal = 13.dp)) {
            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text("Buscar una criptomoneda", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Panel centrado sobre la pantalla en la que estabas. Escape lo cierra ([onEscape]) y el tabulador no sale de él.
 * [onFuera] va a null si pulsar fuera no debe cerrarlo.
 */
@Composable
fun DialogoEscritorio(ancho: Dp, alto: Dp, onFuera: (() -> Unit)?, onEscape: () -> Unit, contenido: @Composable () -> Unit) {
    val foco = remember { FocusRequester() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.38f))
            // Lo de debajo no recibe pulsaciones mientras el diálogo está abierto
            .pointerInput(onFuera) { detectTapGestures { onFuera?.invoke() } }
            .onKeyEvent {
                if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) { onEscape(); true } else false
            }
            .padding(24.dp)
    ) {
        LaunchedEffect(Unit) { foco.requestFocus() }
        Surface(
            shape = RoundedCornerShape(Medidas.radioPanel),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .widthIn(max = ancho).heightIn(max = alto).fillMaxSize()
                .semantics { paneTitle = "Ventana" }
                .pointerInput(Unit) { detectTapGestures { } }
                .focusRequester(foco)
                .focusProperties {
                    // Del último elemento se vuelve al primero, no a la página de debajo
                    onExit = {
                        if (requestedFocusDirection == FocusDirection.Next || requestedFocusDirection == FocusDirection.Previous) foco.requestFocus()
                    }
                }
                .focusable()
        ) { contenido() }
    }
}

/** Acción secundaria de una página: el botón blanco. */
@Composable
internal fun BotonSuave(texto: String, icono: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier) =
    BotonPrincipal(texto, onClick, modifier, icono = icono, secundario = true, compacto = true)
