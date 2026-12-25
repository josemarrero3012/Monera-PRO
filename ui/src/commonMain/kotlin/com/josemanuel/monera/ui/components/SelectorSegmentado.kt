package com.josemanuel.monera.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Selector de pestañas con el mismo estilo que el de Comprar / Vender / Saldo inicial. */
@Composable
fun SelectorSegmentado(opciones: List<String>, seleccion: Int, onSeleccion: (Int) -> Unit, modifier: Modifier = Modifier) {
    // Carril en forma de píldora; la elegida va en otra que se desliza de una opción a otra
    val posicion = posicionPildora(seleccion)
    val pildora = colorPanel()
    val hueco = 3.dp
    Row(
        horizontalArrangement = Arrangement.spacedBy(hueco),
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colorCarril())
            .padding(4.dp)
            .drawBehind {
                val ancho = (size.width + hueco.toPx()) / opciones.size
                drawRoundRect(pildora, Offset(ancho * posicion(), 0f), Size(ancho - hueco.toPx(), size.height), CornerRadius(size.height / 2))
            }
    ) {
        opciones.forEachIndexed { i, texto ->
            val sel = i == seleccion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(25.dp))
                    .semantics { selected = sel; role = Role.Tab }
                    .clickable { onSeleccion(i) }
            ) {
                // Si no cabe (letra grande, móvil estrecho), se reduce en lugar de cortarse
                TextoAjustado(
                    texto,
                    LocalTextStyle.current.copy(
                        fontSize = if (pantallaEstrecha()) 12.sp else 13.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    Modifier.padding(horizontal = 4.dp),
                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
