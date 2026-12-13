package com.josemanuel.monera.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Fondo de las tarjetas destacadas (patrimonio, Earn…): degradado suave del tono principal al secundario
 * con un resplandor en la esquina superior izquierda y otro en la inferior derecha.
 * Si el resplandor de abajo usa el tono de Earn, pasa `invertido = true`.
 */
fun Modifier.fondoAurora(
    tema: TemaMonera,
    forma: Shape = RoundedCornerShape(26.dp),
    invertido: Boolean = false
): Modifier {
    val a = if (invertido) tema.secundario else tema.principal
    val b = if (invertido) tema.principal else tema.secundario
    val finDegradado = if (tema.segundo != null) b.tinte2 else a.tinte
    return clip(forma).drawBehind {
        drawRect(Brush.linearGradient(listOf(a.tinte2, finDegradado), start = Offset.Zero, end = Offset(size.width, size.height)))
        val radio = max(size.width, size.height)
        val arriba = Offset(size.width * 0.16f, size.height * 0.18f)
        drawCircle(Brush.radialGradient(listOf(a.brillo, Color.Transparent), center = arriba, radius = radio * 0.45f), radio * 0.45f, arriba)
        val abajo = Offset(size.width * 0.95f, size.height)
        drawCircle(Brush.radialGradient(listOf(b.brillo.copy(alpha = 0.9f), Color.Transparent), center = abajo, radius = radio * 0.55f), radio * 0.55f, abajo)
    }
}

/** Como [fondoAurora] con el tema activo; en modo oscuro, una tarjeta lisa. */
@Composable
fun Modifier.fondoDestacado(forma: Shape = RoundedCornerShape(26.dp), invertido: Boolean = false): Modifier {
    val tema = LocalTemaMonera.current
    return if (tema != null) fondoAurora(tema, forma, invertido)
    else clip(forma).background(MaterialTheme.colorScheme.surfaceContainerHigh)
}
