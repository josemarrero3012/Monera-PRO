package com.josemanuel.monera.ui.escritorio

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearFechaPatron
import com.josemanuel.monera.ui.screens.formatearInstante
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.coloresMonera
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Lo puesto en cada punto: el patrimonio al empezar el periodo más lo aportado (menos lo retirado) desde entonces.
 * La distancia entre el patrimonio y esta línea es lo ganado o perdido.
 */
internal fun lineaAportado(puntos: List<PuntoEvolucion>, inicial: Double, flujos: List<Pair<Long, Double>>): List<Double> =
    puntos.map { p -> inicial + flujos.sumOf { (t, importe) -> if (t <= p.instante) importe else 0.0 } }

/** Marcas «redondas» (1, 2 o 5 por una potencia de 10) entre [minimo] y [maximo]. */
internal fun marcasEje(minimo: Double, maximo: Double, cuantas: Int = 4): List<Double> {
    val rango = maximo - minimo
    if (!(rango > 0) || !rango.isFinite()) return emptyList()
    val bruto = rango / cuantas
    val base = 10.0.pow(floor(log10(bruto)))
    val paso = listOf(1.0, 2.0, 5.0, 10.0).first { it * base >= bruto } * base
    var marca = kotlin.math.ceil(minimo / paso) * paso
    return buildList { while (marca <= maximo) { add(marca); marca += paso } }
}

private fun patronEje(periodo: PeriodoGrafica, duracion: Double): String = when (periodo) {
    PeriodoGrafica.DIA -> "HH:mm"
    PeriodoGrafica.SEMANA, PeriodoGrafica.MES -> "d MMM"
    PeriodoGrafica.ANO -> "MMM yyyy"
    // Con una cartera reciente, «5 años» y «Todo» abarcan días o meses
    PeriodoGrafica.CINCO_ANOS, PeriodoGrafica.TODO -> if (duracion < 90 * DIA_MS) "d MMM" else if (duracion < 5 * 365.0 * DIA_MS) "MMM yyyy" else "yyyy"
}

/**
 * Gráfica de escritorio: el patrimonio y, debajo, lo que tenías al empezar más lo aportado. El hueco entre las dos líneas es lo ganado
 * (en el color del tema) o lo perdido (en rojo). Al pasar el ratón enseña las tres cifras de ese momento.
 */
@Composable
fun GraficaAportado(
    puntos: List<PuntoEvolucion>,
    /** Lo que había al empezar; 0 si el periodo empieza con la primera operación. */
    inicial: Double?,
    flujos: List<Pair<Long, Double>>,
    periodo: PeriodoGrafica,
    color: Color,
    ocultos: Boolean,
    margenIzquierdo: Dp,
    modifier: Modifier = Modifier
) {
    if (puntos.size < 2) return
    val aportado = remember(puntos, inicial, flujos) { lineaAportado(puntos, inicial ?: puntos.first().valor, flujos) }
    GraficaEscritorio(
        puntos, periodo, color, margenIzquierdo, modifier,
        base = aportado,
        etiquetaEje = if (ocultos) null else { v, rango -> formatearNumero(v, if (rango < 8) 1 else 0) + " €" },
        datos = if (ocultos) null else { i ->
            val valor = puntos[i].valor
            listOf(
                "Tenías" to formatearEuros(valor),
                (if (inicial == 0.0) "Aportado" else "Al empezar + aportado") to formatearEuros(aportado[i]),
                (if (valor >= aportado[i]) "Ganado" else "Perdido") to eurosConSigno(valor - aportado[i])
            )
        }
    )
}

/**
 * Gráfica grande con ejes. Con [base] se pinta también esa línea y el hueco entre las dos: en [color] si se va por
 * encima y en rojo si se va por debajo. Sin ella, el relleno llega abajo.
 */
@Composable
fun GraficaEscritorio(
    puntos: List<PuntoEvolucion>,
    periodo: PeriodoGrafica,
    color: Color,
    margenIzquierdo: Dp,
    modifier: Modifier = Modifier,
    base: List<Double>? = null,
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
    val perdida = coloresMonera.perdida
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
            val todos = puntos.map { it.valor } + base.orEmpty()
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
            val cortes = when (periodo) { PeriodoGrafica.SEMANA -> 7; PeriodoGrafica.CINCO_ANOS -> 5; else -> 6 }
            for (i in 0..cortes) {
                val t = inicio + (duracion * i / cortes).toLong()
                val texto = medidor.measure(formatearFechaPatron(t, patronEje(periodo, duracion)), estiloEje)
                val libre = when (i) { 0 -> 0f; cortes -> texto.size.width.toFloat(); else -> texto.size.width / 2f }
                drawText(texto, topLeft = Offset(x(t) - libre, size.height - texto.size.height - 4.dp.toPx()))
            }

            val linea = Path().apply { puntos.forEachIndexed { i, p -> if (i == 0) moveTo(x(p.instante), y(p.valor)) else lineTo(x(p.instante), y(p.valor)) } }
            if (base != null) {
                // Lo puesto va a escalones: una compra es un salto, no una cuesta
                val puesto = Path().apply {
                    puntos.forEachIndexed { i, p ->
                        if (i == 0) moveTo(x(p.instante), y(base[0]))
                        else { lineTo(x(p.instante), y(base[i - 1])); lineTo(x(p.instante), y(base[i])) }
                    }
                }
                val hueco = Path().apply {
                    addPath(linea)
                    for (i in puntos.indices.reversed()) {
                        lineTo(x(puntos[i].instante), y(base[i]))
                        if (i > 0) lineTo(x(puntos[i].instante), y(base[i - 1]))
                    }
                    close()
                }
                val sobre = Path().apply { addPath(puesto); lineTo(derecha, 0f); lineTo(izquierda, 0f); close() }
                val bajoPuesto = Path().apply { addPath(puesto); lineTo(derecha, size.height); lineTo(izquierda, size.height); close() }
                clipPath(sobre) { drawPath(hueco, color.copy(alpha = 0.42f)) }
                clipPath(bajoPuesto) { drawPath(hueco, perdida.copy(alpha = 0.22f)) }
                drawPath(puesto, tinta.copy(alpha = 0.55f), style = Stroke(1.4.dp.toPx()))
            } else {
                val relleno = Path().apply { addPath(linea); lineTo(derecha, abajo); lineTo(izquierda, abajo); close() }
                drawPath(relleno, Brush.verticalGradient(listOf(color.copy(alpha = 0.38f), color.copy(alpha = 0.04f)), arriba, abajo))
            }
            drawPath(linea, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val i = indice ?: puntos.lastIndex
            val px = x(puntos[i].instante)
            if (indice != null) {
                drawLine(tinta.copy(alpha = 0.35f), Offset(px, arriba), Offset(px, abajo), 1.dp.toPx())
                if (base != null) drawCircle(tinta, 3.dp.toPx(), Offset(px, y(base[i])))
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
                    .clip(RoundedCornerShape(10.dp))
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
        Text(etiqueta, style = EstilosMonera.sub, color = color, modifier = Modifier.width(150.dp))
        Text(valor, style = EstilosMonera.valorPar.copy(fontSize = EstilosMonera.antetitulo.fontSize), color = color, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.width(92.dp))
    }
}
