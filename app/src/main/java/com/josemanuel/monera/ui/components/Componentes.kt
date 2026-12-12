package com.josemanuel.monera.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.theme.coloresMonera
import java.util.Locale
import kotlin.math.abs

/** Cabecera común de las pantallas secundarias: flecha de volver y título grande. */
@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: (() -> Unit)?,
    modifier: Modifier = Modifier,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 8.dp)
    ) {
        if (onVolver != null) {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 4.dp).weight(1f)
        )
        acciones()
    }
}

/**
 * Gráfica de línea simple. Con [relleno] dibuja un degradado bajo la línea y la línea base punteada.
 * [rangoMinimoRelativo] evita que variaciones mínimas (p. ej. un 0,01 %) ocupen toda la altura.
 */
@Composable
fun GraficaLinea(
    valores: List<Double>,
    color: Color,
    modifier: Modifier = Modifier,
    relleno: Boolean = false,
    grosorLinea: Dp = 2.dp,
    rangoMinimoRelativo: Double = 0.0
) {
    val colorBase = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier) {
        if (valores.size < 2) return@Canvas
        val rangoMinimo = abs(valores.max()) * rangoMinimoRelativo
        val centro = (valores.max() + valores.min()) / 2
        val minimo = minOf(valores.min(), centro - rangoMinimo / 2)
        val maximo = maxOf(valores.max(), centro + rangoMinimo / 2)
        val rango = (maximo - minimo).takeIf { it > 0 } ?: 1.0
        val margen = grosorLinea.toPx()
        val alto = size.height - margen * 2

        fun y(valor: Double): Float =
            if (maximo == minimo) size.height / 2
            else margen + (alto - ((valor - minimo) / rango * alto)).toFloat()

        val pasoX = size.width / (valores.size - 1)
        val linea = Path().apply {
            valores.forEachIndexed { i, v ->
                if (i == 0) moveTo(0f, y(v)) else lineTo(i * pasoX, y(v))
            }
        }

        if (relleno) {
            val area = Path().apply {
                addPath(linea)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                path = area,
                brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.18f), color.copy(alpha = 0f)))
            )
            val yBase = y(valores.first())
            drawLine(
                color = colorBase.copy(alpha = 0.6f),
                start = Offset(0f, yBase),
                end = Offset(size.width, yBase),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()))
            )
        }

        drawPath(
            path = linea,
            color = color,
            style = Stroke(width = grosorLinea.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/** Porcentaje de variación con flecha y color de subida o bajada, p. ej. "▲ 1,23 %". */
@Composable
fun TextoVariacion(
    porcentaje: Double,
    modifier: Modifier = Modifier,
    estilo: TextStyle = MaterialTheme.typography.titleSmall
) {
    val sube = porcentaje >= 0
    Text(
        text = (if (sube) "▲ " else "▼ ") +
            String.format(Locale.forLanguageTag("es-ES"), "%.2f %%", abs(porcentaje)),
        color = if (sube) coloresMonera.ganancia else coloresMonera.perdida,
        style = estilo,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}
