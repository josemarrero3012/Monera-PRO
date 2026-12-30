package com.josemanuel.monera.ui.components

import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.ui.theme.paleta
import kotlin.math.abs
import kotlin.math.roundToInt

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

/** Una compra ([compra]) o una venta señalada en la gráfica. */
data class MarcaGrafica(val instante: Long, val compra: Boolean)

/** Onda del punto final: el «pulso» del logotipo, que dice que el precio está vivo. Fija si se pide menos movimiento. */
@Composable
private fun latido(): () -> Float {
    if (movimientoReducido()) return { 0.35f }
    val onda by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)))
    return { onda }
}

/**
 * El relleno de una gráfica de saldo: abajo, lo puesto; encima, lo ganado. Donde se pierde queda un hueco rayado entre lo
 * que vale y lo que se puso. Lo puesto va a escalones, porque una compra es un salto y no una cuesta.
 */
fun DrawScope.pintarPuestoYGanado(xs: List<Float>, valores: List<Double>, base: List<Double>, y: (Double) -> Float, suelo: Float, puesto: Color, ganado: Color, tinta: Color) {
    if (xs.size < 2) return
    val escalones = buildList {
        xs.indices.forEach { i ->
            if (i > 0) add(Offset(xs[i], y(base[i - 1])))
            add(Offset(xs[i], y(base[i])))
        }
    }
    val linea = xs.indices.map { Offset(xs[it], y(valores[it])) }
    fun camino(puntos: List<Offset>, borde: Float) = Path().apply {
        moveTo(xs.first(), borde)
        puntos.forEach { lineTo(it.x, it.y) }
        lineTo(xs.last(), borde)
        close()
    }
    val bajoPuesto = camino(escalones, suelo)
    val sobrePuesto = camino(escalones, 0f)
    val bajoLinea = camino(linea, suelo)
    val sobreLinea = camino(linea, 0f)
    clipPath(bajoPuesto) { drawPath(bajoLinea, puesto) }
    clipPath(sobrePuesto) { drawPath(bajoLinea, ganado) }
    if (xs.indices.any { valores[it] < base[it] }) clipPath(bajoPuesto) {
        clipPath(sobreLinea) {
            val paso = 7.dp.toPx()
            var d = xs.first() - suelo
            while (d < xs.last()) {
                drawLine(tinta.copy(alpha = 0.35f), Offset(d, suelo), Offset(d + suelo, 0f), 1.2.dp.toPx())
                d += paso
            }
        }
    }
    // La raya de lo puesto separa los dos colores también para quien no los distingue
    drawPath(
        Path().apply { escalones.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } },
        tinta.copy(alpha = 0.55f), style = Stroke(1.4.dp.toPx())
    )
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
    rangoMinimoRelativo: Double = 0.01,
    /** Lo puesto en cada punto: debajo se pinta en el color de lo puesto, y la diferencia en el de lo ganado. */
    base: List<Double>? = null,
    /** Compras y ventas, como puntos sobre la curva. */
    marcas: List<MarcaGrafica> = emptyList(),
    /** Valor con el que comparar (el precio medio de compra), como línea discontinua si cae dentro de la gráfica. */
    referencia: Double? = null
) {
    val trazado = avanceEntrada(puntos.firstOrNull()?.instante?.let { (puntos.last().instante - it) / 3_600_000L }, duracion = 1100)
    val latido = latido()
    val colorCompra = paleta.puesto
    val colorPuesto = paleta.puesto
    val colorGanado = paleta.ganado
    // Luz bajo la curva: sobre un bloque de color, sombrear con la tinta lo ensuciaría
    val relleno = if (LocalMarco.current == Marco.MOVIL) (if (paleta.oscura) color.copy(alpha = 0.3f) else Color.White) else color.copy(alpha = 0.7f)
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
            val todos = valores + base.orEmpty()
            val rangoMinimo = abs(todos.max()) * rangoMinimoRelativo
            val centro = (todos.max() + todos.min()) / 2
            val minimo = minOf(todos.min(), centro - rangoMinimo / 2)
            val maximo = maxOf(todos.max(), centro + rangoMinimo / 2)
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
            val dibujado = trazado()
            clipRect(left = -4.dp.toPx(), right = util * dibujado + if (dibujado >= 1f) 4.dp.toPx() else 0f) {
                if (base != null) pintarPuestoYGanado(puntos.indices.map { x(it) }, valores, base, ::y, size.height, colorPuesto, colorGanado, color)
                else drawPath(area, relleno.copy(alpha = relleno.alpha * 0.45f))
                referencia?.takeIf { it in minimo..maximo }?.let { r ->
                    drawLine(
                        color.copy(alpha = 0.6f), Offset(0f, y(r)), Offset(util, y(r)), strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))
                    )
                }
                drawPath(linea, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                marcas.forEach { m ->
                    val i = puntos.indices.minByOrNull { abs(puntos[it].instante - m.instante) } ?: return@forEach
                    val centroMarca = Offset(x(i), y(valores[i]))
                    drawCircle(color, radius = 6.6.dp.toPx(), center = centroMarca)
                    drawCircle(if (m.compra) colorCompra else fondoPunto, radius = 4.6.dp.toPx(), center = centroMarca)
                }
            }

            val aparece = ((dibujado - 0.9f) / 0.1f).coerceIn(0f, 1f)
            val fin = Offset(util, y(valores.last()))
            if (aparece <= 0f) return@Canvas
            val onda = latido()
            drawCircle(color.copy(alpha = 0.32f * (1f - onda) * aparece), radius = (4f + 9f * onda).dp.toPx(), center = fin)
            drawCircle(fondoPunto, radius = 5.6.dp.toPx() * aparece, center = fin)
            drawCircle(color, radius = 4.dp.toPx() * aparece, center = fin)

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
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .layout { medible, restricciones ->
                        val colocable = medible.measure(restricciones.copy(minWidth = 0))
                        val izquierda = (xPunto - colocable.width / 2f).coerceIn(0f, (anchoPx - colocable.width).coerceAtLeast(0f))
                        layout(restricciones.maxWidth, colocable.height) { colocable.place(izquierda.roundToInt(), 0) }
                    }
                    .padding(top = 3.dp)
                    .clip(RoundedCornerShape(Medidas.radioPieza))
                    .background(tinta)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
    }
}

/**
 * Gráfica de línea simple. Con [relleno] pinta el hueco de debajo de la línea y la línea base punteada.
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
                color = color.copy(alpha = 0.14f)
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
