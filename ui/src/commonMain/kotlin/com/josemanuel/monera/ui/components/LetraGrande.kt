package com.josemanuel.monera.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/** Con la letra del sistema al 125 % o más, dos cosas en la misma línea no caben: una pasa debajo o se quita el adorno. */
@Composable
fun letraGrande(): Boolean = LocalDensity.current.fontScale >= 1.25f

/** Un texto de una línea que, si no cabe, reduce la letra: un importe cortado por la mitad es otro importe. */
@Composable
fun TextoAjustado(texto: String, estilo: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val tinta = if (color != Color.Unspecified) color else if (estilo.color != Color.Unspecified) estilo.color else LocalContentColor.current
    BasicText(
        text = texto,
        style = estilo.copy(color = tinta),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = estilo.fontSize, stepSize = 0.5.sp),
        modifier = modifier
    )
}
