package com.josemanuel.monera.ui.escritorio

import com.josemanuel.monera.ui.components.marcasEje
import androidx.compose.ui.graphics.PathEffect
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.data.DIA_MS
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.screens.formatearFechaPatron
import com.josemanuel.monera.ui.screens.formatearInstante
import com.josemanuel.monera.ui.theme.EstilosMonera
import kotlin.math.abs
import kotlin.math.roundToInt

private fun patronEje(periodo: PeriodoGrafica, duracion: Double): String = when (periodo) {
    PeriodoGrafica.DIA -> "HH:mm"
    PeriodoGrafica.SEMANA, PeriodoGrafica.MES -> "d MMM"
    PeriodoGrafica.ANO -> "MMM yyyy"
    // Con una cartera reciente, «5 años» y «Todo» abarcan días o meses
    PeriodoGrafica.CINCO_ANOS, PeriodoGrafica.TODO -> if (duracion < 90 * DIA_MS) "d MMM" else if (duracion < 5 * 365.0 * DIA_MS) "MMM yyyy" else "yyyy"
}

/** La gráfica del precio en ordenador, con ejes: al pasar el ratón enseña lo que valía en ese momento. */
@Composable
fun GraficaEscritorio(
    puntos: List<PuntoEvolucion>,
    periodo: PeriodoGrafica,
    color: Color,
    margenIzquierdo: Dp,
    modifier: Modifier = Modifier,
    /** Un valor con el que comparar (tu precio medio), como línea discontinua. */
    referencia: Double? = null,
    /** Texto de una marca del eje, según el valor y el rango que se ve; null para no enseñar cifras. */
    etiquetaEje: ((valor: Double, rango: Double) -> String)?,
    /** Lo que se dice de un punto al pasar el ratón; null para no decir nada. */
    datos: ((indice: Int) -> List<Pair<String, String>>)?
) {
    if (puntos.size < 2) return
    var raton by remember(puntos) { mutableStateOf<Float?>(null) }
    val medidor = rememberTextMeasurer()
    val tinta = MaterialTheme.colorScheme.onSurface
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    // Un precio no es dinero puesto ni ganado: su hueco no lleva el color de ninguno de los dos
    val colorPrecio = if (paleta.oscura) tinta.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.5f)
    val papel = colorPanel()
    val estiloEje: TextStyle = EstilosMonera.sub.copy(color = suave, fontFeatureSettings = "tnum")

    BoxWithConstraints(
        modifier.pointerInput(puntos) {
            awaitPointerEventScope {
                while (true) {
                    val evento = awaitPointerEvent()
                    raton = if (evento.type == PointerEventType.Exit) null else evento.changes.firstOrNull()?.position?.x
                }
            }
        }
    ) {
        val densidad = androidx.compose.ui.platform.LocalDensity.current
        val ancho = constraints.maxWidth.toFloat()
        val izquierda = with(densidad) { margenIzquierdo.toPx() }
        val derecha = ancho - with(densidad) { 84.dp.toPx() }
        val inicio = puntos.first().instante
        val duracion = (puntos.last().instante - inicio).coerceAtLeast(1L).toDouble()
        fun x(instante: Long) = izquierda + ((instante - inicio) / duracion * (derecha - izquierda)).toFloat()
        val indice = raton?.let { px -> puntos.indices.minByOrNull { abs(x(puntos[it].instante) - px) } }

        Canvas(Modifier.matchParentSize()) {
            val todos = puntos.map { it.valor } + listOfNotNull(referencia)
            val alto = todos.max()
            val bajo = todos.min()
            // Un cambio pequeño no debe parecer una montaña: el eje abarca al menos un 3 % del patrimonio
            val rango = maxOf(alto - bajo, abs(alto) * 0.03, 0.01)
            val centro = (alto + bajo) / 2
            val minimo = centro - rango * 0.56
            val maximo = centro + rango * 0.56
            val arriba = 10.dp.toPx()
            val abajo = size.height - 30.dp.toPx()
            fun y(v: Double) = (abajo - (v - minimo) / (maximo - minimo) * (abajo - arriba)).toFloat()

            for (marca in marcasEje(minimo, maximo)) {
                val ym = y(marca)
                drawLine(tinta.copy(alpha = 0.09f), Offset(0f, ym), Offset(derecha, ym), 1.dp.toPx())
                if (etiquetaEje != null) {
                    val texto = medidor.measure(etiquetaEje(marca, maximo - minimo), estiloEje)
                    drawText(texto, topLeft = Offset(derecha + 14.dp.toPx(), ym - texto.size.height / 2f))
                }
            }
            // Solo las fechas que caben sin tocarse
            val ancho = medidor.measure(formatearFechaPatron(inicio, patronEje(periodo, duracion)), estiloEje).size.width + 16.dp.toPx()
            val cortes = when (periodo) { PeriodoGrafica.SEMANA -> 7; PeriodoGrafica.CINCO_ANOS -> 5; else -> 6 }
                .let { if ((derecha - izquierda) / it >= ancho * 1.25f) it else 3 }
            for (i in 0..cortes) {
                val t = inicio + (duracion * i / cortes).toLong()
                val texto = medidor.measure(formatearFechaPatron(t, patronEje(periodo, duracion)), estiloEje)
                val libre = when (i) { 0 -> 0f; cortes -> texto.size.width.toFloat(); else -> texto.size.width / 2f }
                drawText(texto, topLeft = Offset(x(t) - libre, size.height - texto.size.height - 4.dp.toPx()))
            }

            val linea = Path().apply { puntos.forEachIndexed { i, p -> if (i == 0) moveTo(x(p.instante), y(p.valor)) else lineTo(x(p.instante), y(p.valor)) } }
            val relleno = Path().apply { addPath(linea); lineTo(derecha, abajo); lineTo(izquierda, abajo); close() }
            drawPath(relleno, colorPrecio)
            drawPath(linea, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            referencia?.let { r ->
                drawLine(
                    color.copy(alpha = 0.6f), Offset(izquierda, y(r)), Offset(derecha, y(r)), 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))
                )
            }
            val i = indice ?: puntos.lastIndex
            val px = x(puntos[i].instante)
            if (indice != null) {
                drawLine(tinta.copy(alpha = 0.35f), Offset(px, arriba), Offset(px, abajo), 1.dp.toPx())
            }
            drawCircle(papel, 6.dp.toPx(), Offset(px, y(puntos[i].valor)))
            drawCircle(color, 4.dp.toPx(), Offset(px, y(puntos[i].valor)))
        }

        if (indice != null && datos != null) {
            val px = x(puntos[indice].instante)
            Column(
                Modifier
                    .layout { medible, restricciones ->
                        val c = medible.measure(restricciones.copy(minWidth = 0, minHeight = 0))
                        val hueco = 14.dp.roundToPx()
                        val xCaja = if (px + hueco + c.width > derecha) px - hueco - c.width else px + hueco
                        layout(restricciones.maxWidth, c.height) { c.place(xCaja.roundToInt().coerceAtLeast(0), 0) }
                    }
                    .clip(RoundedCornerShape(Medidas.radioPieza))
                    .background(tinta)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val claro = MaterialTheme.colorScheme.background
                Text(formatearInstante(puntos[indice].instante, periodo), style = EstilosMonera.sub, color = claro.copy(alpha = 0.7f))
                datos(indice).forEach { (etiqueta, valor) -> DatoRaton(etiqueta, valor, claro) }
            }
        }
    }
}

@Composable
private fun DatoRaton(etiqueta: String, valor: String, color: Color) {
    Row(Modifier.padding(top = 3.dp)) {
        Text(etiqueta, style = EstilosMonera.sub, color = color, modifier = Modifier.width(170.dp))
        Text(valor, style = EstilosMonera.valorPar.copy(fontSize = EstilosMonera.antetitulo.fontSize), color = color, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.width(92.dp))
    }
}
