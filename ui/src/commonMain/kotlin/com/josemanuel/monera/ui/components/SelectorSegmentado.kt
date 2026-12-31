package com.josemanuel.monera.ui.components

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.theme.EstilosMonera

// Lo elegido se ve igual en toda la app: una píldora de tinta con el texto claro.

/** Pestañas a todo el ancho sobre un carril («Comprar», «Vender», «Saldo inicial»). */
@Composable
fun SelectorSegmentado(opciones: List<String>, seleccion: Int, onSeleccion: (Int) -> Unit, modifier: Modifier = Modifier) =
    Pildoras(opciones, seleccion, onSeleccion, modifier, carril = true)

/** Los periodos de una gráfica, sin carril porque van dentro de un bloque de color. */
@Composable
fun SelectorPeriodo(opciones: List<String>, seleccion: Int, onSeleccion: (Int) -> Unit, modifier: Modifier = Modifier) =
    Pildoras(opciones, seleccion, onSeleccion, modifier, carril = false)

@Composable
private fun Pildoras(opciones: List<String>, seleccion: Int, onSeleccion: (Int) -> Unit, modifier: Modifier, carril: Boolean) {
    // Con la letra grande no caben a lo ancho: se deslizan y cada una ocupa lo que su texto
    if (letraGrande()) {
        // Los periodos pasan a otra línea: deslizando, alguno quedaría escondido
        if (!carril) {
            Opciones(opciones, seleccion, onSeleccion, modifier.fillMaxWidth(), conCarril = false)
            return
        }
        val desplazamiento = rememberScrollState()
        // La elegida siempre a la vista, también si es la última
        LaunchedEffect(seleccion, desplazamiento.maxValue) {
            if (desplazamiento.maxValue < Int.MAX_VALUE && opciones.size > 1)
                desplazamiento.animateScrollTo(desplazamiento.maxValue * seleccion / (opciones.size - 1))
        }
        Box(modifier.fillMaxWidth().horizontalScroll(desplazamiento)) { Opciones(opciones, seleccion, onSeleccion) }
        return
    }
    val posicion = posicionPildora(seleccion)
    val tinta = MaterialTheme.colorScheme.onSurface
    val sobre = MaterialTheme.colorScheme.surface
    val hueco = if (carril) 3.dp else 0.dp
    Row(
        horizontalArrangement = Arrangement.spacedBy(hueco),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .then(if (carril) Modifier.height(44.dp).clip(CircleShape).background(colorCarril()).padding(4.dp) else Modifier.height(36.dp))
            .drawBehind {
                val ancho = (size.width + hueco.toPx()) / opciones.size
                drawRoundRect(tinta, Offset(ancho * posicion(), 0f), Size(ancho - hueco.toPx(), size.height), CornerRadius(size.height / 2))
            }
    ) {
        opciones.forEachIndexed { i, texto ->
            val sel = i == seleccion
            val color by animateColorAsState(if (sel) sobre else tinta)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .semantics { selected = sel; role = Role.Tab }
                    .clickable { onSeleccion(i) }
            ) {
                // Si no cabe (móvil estrecho), se reduce en lugar de cortarse
                TextoAjustado(texto, EstilosMonera.antetitulo, Modifier.padding(horizontal = 4.dp), color = color)
            }
        }
    }
}

/** Las mismas opciones, cada una a la medida de su texto: para el ordenador y para la letra grande. */
@Composable
fun Opciones(opciones: List<String>, elegida: Int, onElegir: (Int) -> Unit, modifier: Modifier = Modifier, conCarril: Boolean = true) {
    val tinta = MaterialTheme.colorScheme.onSurface
    // Si no caben en una línea, siguen en la de debajo
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .selectableGroup()
            .then(if (conCarril) Modifier.clip(CircleShape).background(colorCarril()).padding(4.dp) else Modifier)
    ) {
        opciones.forEachIndexed { i, texto ->
            val sel = i == elegida
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (sel) tinta else Color.Transparent)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onElegir(i) }
                    .semantics { selected = sel; role = Role.Tab }
                    .heightIn(min = 32.dp)
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(texto, style = EstilosMonera.antetitulo, maxLines = 1, color = if (sel) MaterialTheme.colorScheme.surface else tinta)
            }
        }
    }
}
