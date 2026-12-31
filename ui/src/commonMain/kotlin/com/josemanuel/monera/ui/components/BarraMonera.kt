package com.josemanuel.monera.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.material3.LocalTextStyle
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.ui.theme.paleta

/** Las secciones a las que se llega siempre con un toque. El botón de añadir va en medio de las cuatro. */
enum class SeccionMovil(val etiqueta: String, val icono: ImageVector) {
    CARTERA("Cartera", IconosMonera.Cartera),
    OPERACIONES("Operaciones", IconosMonera.Operaciones),
    MERCADO("Mercado", IconosMonera.Mercado),
    PERFIL("Perfil", IconosMonera.Usuario)
}

/**
 * Barra inferior del móvil: las cuatro secciones y, en medio, «Nueva operación».
 * La píldora de color se desliza hasta la sección abierta. [avisoPerfil] pone un punto en Perfil (solicitudes, correo…).
 */
@Composable
fun BarraMonera(
    actual: SeccionMovil,
    onSeccion: (SeccionMovil) -> Unit,
    onNueva: () -> Unit,
    modifier: Modifier = Modifier,
    avisoPerfil: Boolean = false
) {
    val fondo = MaterialTheme.colorScheme.background
    val campo = paleta.campo
    // Hueco en la barra: el botón de añadir ocupa el tercero
    val posicion = posicionPildora(if (actual.ordinal < 2) actual.ordinal else actual.ordinal + 1)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            // La lista se desvanece al llegar a la barra en vez de cortarse
            .drawBehind {
                val velo = 18.dp.toPx()
                drawRect(Brush.verticalGradient(listOf(fondo.copy(alpha = 0f), fondo), startY = -velo, endY = 0f), Offset(0f, -velo), Size(size.width, velo))
            }
            .background(fondo)
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
    ) {
        BoxWithConstraints(Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
            val letra = letraComun((maxWidth - 12.dp) / 5 - 6.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .shadow(if (paleta.oscura) 0.dp else 14.dp, CircleShape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
                    .clip(CircleShape)
                    .background(colorPanel())
                    .padding(horizontal = 6.dp)
                    .drawBehind {
                        val hueco = size.width / 5
                        val margen = 6.dp.toPx()
                        drawRoundRect(
                            campo,
                            Offset(hueco * posicion(), margen),
                            Size(hueco, size.height - margen * 2),
                            CornerRadius(size.height / 2)
                        )
                    }
            ) {
                SeccionMovil.entries.forEach { seccion ->
                    if (seccion == SeccionMovil.MERCADO) {
                        val toque = remember { MutableInteractionSource() }
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .hundir(toque, 0.88f)
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(paleta.boton)
                                    .clickable(toque, null, role = Role.Button, onClick = onNueva)
                                    .semantics { contentDescription = "Nueva operación" }
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = paleta.sobreBoton, modifier = Modifier.size(26.dp))
                            }
                        }
                    }
                    val elegida = seccion == actual
                    val pendiente = seccion == SeccionMovil.PERFIL && avisoPerfil
                    val tinta by animateColorAsState(if (elegida) paleta.tinta else MaterialTheme.colorScheme.onSurfaceVariant)
                    val toque = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        modifier = Modifier
                            .weight(1f)
                            .hundir(toque, 0.92f)
                            .fillMaxSize()
                            .selectable(elegida, toque, null, role = Role.Tab) { onSeccion(seccion) }
                            .then(if (pendiente) Modifier.clearAndSetSemantics { contentDescription = "${seccion.etiqueta}, tienes algo pendiente" } else Modifier)
                    ) {
                        Box {
                            Icon(seccion.icono, contentDescription = null, tint = tinta, modifier = Modifier.size(22.dp))
                            if (pendiente) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            }
                        }
                        Text(
                            seccion.etiqueta, color = tinta, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                            style = LocalTextStyle.current.copy(
                                fontSize = letra, lineHeight = letra * 1.18f, letterSpacing = 0.sp, fontWeight = if (elegida) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

/** La misma letra para las cuatro secciones: la mayor, hasta 11 sp, con la que la palabra más larga cabe en [ancho]. */
@Composable
private fun letraComun(ancho: Dp): TextUnit {
    val medidor = rememberTextMeasurer()
    val estilo = LocalTextStyle.current.copy(fontSize = 11.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Bold)
    val densidad = LocalDensity.current
    return remember(ancho, estilo, densidad, medidor) {
        val larga = SeccionMovil.entries.maxOf { medidor.measure(it.etiqueta, estilo, softWrap = false).size.width }
        val cabe = with(densidad) { ancho.toPx() }
        if (larga <= cabe) 11.sp else 11.sp * (cabe / larga)
    }
}
