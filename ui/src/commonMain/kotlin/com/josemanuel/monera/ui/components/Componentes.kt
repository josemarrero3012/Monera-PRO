package com.josemanuel.monera.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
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
import com.josemanuel.monera.ui.screens.formatearNumero
import kotlin.math.abs

/** Cabecera común de las pantallas secundarias: flecha de volver y título grande. */
@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: (() -> Unit)?,
    modifier: Modifier = Modifier,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    // Todas las pantallas comparten la cabecera del rediseño
    CabeceraPantalla(titulo = titulo, onVolver = onVolver, modifier = modifier, acciones = acciones)
}

/** Un punto de una gráfica de evolución: instante y valor en euros. */
data class PuntoGrafica(val instante: Long, val valor: Double)

/**
 * Gráfica de evolución de las tarjetas destacadas: línea con degradado, punto final y,
 * al tocarla o deslizar el dedo, una etiqueta con la fecha y el valor de ese momento.
 * Ocupa todo el ancho de la tarjeta (se le pasa un margen negativo con [sangria]).
 */
@Composable
fun GraficaEvolucion(
    puntos: List<PuntoGrafica>,
    color: Color,
    modifier: Modifier = Modifier,
    alto: Dp = 106.dp,
    etiqueta: (PuntoGrafica) -> String,
    consultable: Boolean = true,
    rangoMinimoRelativo: Double = 0.01
) {
    var tocado by remember(puntos) { mutableStateOf<Float?>(null) }
    val fondoPunto = colorPanel()
    val tinta = MaterialTheme.colorScheme.onSurface
    val papel = MaterialTheme.colorScheme.background
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .then(
                if (consultable && puntos.size >= 2) Modifier
                    .pointerInput(puntos) {
                        detectTapGestures(onPress = { pos ->
                            tocado = pos.x
                            tryAwaitRelease()
                            tocado = null
                        })
                    }
                    .pointerInput(puntos) {
                        detectHorizontalDragGestures(
                            onDragStart = { tocado = it.x },
                            onDragEnd = { tocado = null },
                            onDragCancel = { tocado = null },
                            onHorizontalDrag = { cambio, _ -> tocado = cambio.position.x }
                        )
                    }
                else Modifier
            )
    ) {
        val anchoPx = constraints.maxWidth.toFloat()
        val margenFinal = with(LocalDensity.current) { 13.dp.toPx() }
        val util = (anchoPx - margenFinal).coerceAtLeast(1f)
        // Las series largas mezclan muestras semanales, diarias y horarias.
        val inicio = puntos.firstOrNull()?.instante ?: 0L
        val duracion = ((puntos.lastOrNull()?.instante ?: inicio) - inicio).coerceAtLeast(1L)
        fun x(i: Int) = ((puntos[i].instante - inicio).toDouble() / duracion * util).toFloat()
        val indice = tocado?.let { dedo -> puntos.indices.minByOrNull { abs(x(it) - dedo) } }
        Canvas(modifier = Modifier.matchParentSize()) {
            if (puntos.size < 2) return@Canvas
            val valores = puntos.map { it.valor }
            val rangoMinimo = abs(valores.max()) * rangoMinimoRelativo
            val centro = (valores.max() + valores.min()) / 2
            val minimo = minOf(valores.min(), centro - rangoMinimo / 2)
            val maximo = maxOf(valores.max(), centro + rangoMinimo / 2)
            val rango = (maximo - minimo).takeIf { it > 0 } ?: 1.0
            val arriba = size.height * 0.11f
            val abajo = size.height * 0.84f
            fun y(v: Double) = (abajo - (v - minimo) / rango * (abajo - arriba)).toFloat()

            val linea = Path().apply {
                valores.forEachIndexed { i, v -> if (i == 0) moveTo(0f, y(v)) else lineTo(x(i), y(v)) }
            }
            val area = Path().apply {
                addPath(linea)
                lineTo(util, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.36f), color.copy(alpha = 0f))))
            drawPath(linea, color, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val fin = Offset(util, y(valores.last()))
            drawCircle(color.copy(alpha = 0.23f), radius = 9.dp.toPx(), center = fin)
            drawCircle(fondoPunto, radius = 5.1.dp.toPx(), center = fin)
            drawCircle(color, radius = 3.5.dp.toPx(), center = fin)

            indice?.let { i ->
                val p = Offset(x(i), y(valores[i]))
                drawLine(tinta.copy(alpha = 0.25f), Offset(p.x, 0f), Offset(p.x, size.height), strokeWidth = 1.dp.toPx())
                drawCircle(fondoPunto, radius = 5.dp.toPx(), center = p)
                drawCircle(color, radius = 3.5.dp.toPx(), center = p)
            }
        }
        if (indice != null) {
            val texto = etiqueta(puntos[indice])
            val xPunto = x(indice)
            Text(
                text = texto,
                color = papel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .layout { medible, restricciones ->
                        val colocable = medible.measure(restricciones.copy(minWidth = 0))
                        val izquierda = (xPunto - colocable.width / 2f).coerceIn(0f, (anchoPx - colocable.width).coerceAtLeast(0f))
                        layout(restricciones.maxWidth, colocable.height) { colocable.place(izquierda.roundToInt(), 0) }
                    }
                    .padding(top = 3.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tinta)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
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
            formatearNumero(abs(porcentaje), 2, miles = false) + " %",
        color = if (sube) coloresMonera.ganancia else coloresMonera.perdida,
        style = estilo,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}
