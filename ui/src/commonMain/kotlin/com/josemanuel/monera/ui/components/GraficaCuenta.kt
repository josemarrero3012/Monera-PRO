package com.josemanuel.monera.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.DIA_MS
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.ui.screens.diaLocal
import com.josemanuel.monera.ui.screens.finDelDia
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.screens.instanteLocal
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.collectLatest

private const val HORA_MS = 3_600_000L

/** Con menos de nueve días a la vista, un tramo se elige por horas; con más, por días enteros. */
fun porHoras(desde: Long, hasta: Long): Boolean = hasta - desde < 9 * DIA_MS

/**
 * Lo que hace falta para dibujar la cuenta de un periodo y, dentro, la de cualquier trozo suyo: cuánto valía todo en
 * cada momento y el dinero que entró o salió. Entre dos puntos se reparte lo ganado y no el saldo, para que una compra
 * siga siendo un salto y no parezca que ha dado dinero.
 */
@Immutable
class DibujoCuenta(val puntos: List<PuntoEvolucion>, flujos: List<Pair<Long, Double>>, private val inicial: Double) {
    private val cuando: LongArray
    private val puesto: DoubleArray

    init {
        val orden = flujos.sortedBy { it.first }
        cuando = LongArray(orden.size) { orden[it].first }
        puesto = DoubleArray(orden.size + 1)
        orden.forEachIndexed { i, f -> puesto[i + 1] = puesto[i] + f.second }
    }

    private val ganado = DoubleArray(puntos.size) { puntos[it].valor - inicial - puestoHasta(puntos[it].instante) }

    val desde: Long get() = puntos.first().instante
    val hasta: Long get() = puntos.last().instante

    /** Lo puesto desde el principio del dibujo hasta [t], con lo de ese mismo instante. */
    fun puestoHasta(t: Long): Double = puesto[cuando.corte { it <= t }]
    private fun puestoAntesDe(t: Long): Double = puesto[cuando.corte { it < t }]

    private inline fun LongArray.corte(dentro: (Long) -> Boolean): Int {
        var a = 0
        var b = size
        while (a < b) { val m = (a + b) / 2; if (dentro(this[m])) a = m + 1 else b = m }
        return a
    }

    private fun ganadoEn(t: Long): Double {
        if (t <= desde) return ganado.first()
        if (t >= hasta) return ganado.last()
        var a = 0
        var b = puntos.lastIndex
        while (b - a > 1) { val m = (a + b) / 2; if (puntos[m].instante <= t) a = m else b = m }
        val largo = (puntos[b].instante - puntos[a].instante).coerceAtLeast(1)
        return ganado[a] + (ganado[b] - ganado[a]) * ((t - puntos[a].instante).toDouble() / largo)
    }

    fun valorEn(t: Long): Double = (inicial + puestoHasta(t) + ganadoEn(t)).coerceAtLeast(0.0)

    /** Lo que se tenía justo antes de [t]. Al principio del dibujo, lo que hubiera antes: nada, si es la primera operación. */
    fun teniasAntesDe(t: Long): Double = if (t <= desde) inicial else (inicial + puestoAntesDe(t) + ganadoEn(t)).coerceAtLeast(0.0)

    /** Los instantes que hay que dibujar entre [a] y [b], con los dos incluidos. */
    fun instantes(a: Long, b: Long): LongArray {
        val dentro = puntos.filter { it.instante > a && it.instante < b }
        return LongArray(dentro.size + 2) { i -> if (i == 0) a else if (i <= dentro.size) dentro[i - 1].instante else b }
    }

    /** Lo que habría en [t] si desde [a] no se hubiera ganado ni perdido nada. */
    fun nivelEn(t: Long, a: Long, tenias: Double = teniasAntesDe(a)): Double =
        (tenias + puestoHasta(t) - if (a <= desde) 0.0 else puestoAntesDe(a)).coerceAtLeast(0.0)
}

/** Los euros que abarca la altura de la gráfica. */
@Immutable
internal data class Dominio(val bajo: Double, val alto: Double)

/** La altura que piden los puntos a la vista entre [desde] y [hasta], y el trozo elegido entre [a] y [b]. */
internal fun dominioDe(dibujo: DibujoCuenta, desde: Long, hasta: Long, a: Long, b: Long): Dominio {
    val vista = dibujo.instantes(desde.coerceIn(dibujo.desde, dibujo.hasta), hasta.coerceIn(dibujo.desde, dibujo.hasta))
    val base = dibujo.teniasAntesDe(desde)
    var bajo = Double.MAX_VALUE
    var alto = 0.0
    for (t in vista) {
        val v = dibujo.valorEn(t)
        val nivel = dibujo.nivelEn(t, desde, base)
        bajo = minOf(bajo, v, nivel)
        alto = maxOf(alto, v, nivel)
    }
    // Desde la primera operación la altura empieza en cero; en un periodo suelto se acerca para que se vea el cambio
    val dominio = if (base < 0.01) Dominio(0.0, alto * 1.02) else {
        val rango = max(alto - bajo, alto * 0.02)
        Dominio((bajo - rango * 0.32).coerceAtLeast(0.0), alto + rango * 0.06)
    }
    val tenias = dibujo.teniasAntesDe(a)
    val techo = dibujo.instantes(a, b).maxOf { dibujo.nivelEn(it, a, tenias) }
    return Dominio(dominio.bajo, maxOf(dominio.alto, techo * 1.01, dominio.bajo + 0.01))
}

/** Marcas «redondas» (1, 2 o 5 por una potencia de 10) entre [minimo] y [maximo]. */
internal fun marcasEje(minimo: Double, maximo: Double, cuantas: Int = 4): List<Double> {
    val rango = maximo - minimo
    if (!(rango > 0) || !rango.isFinite()) return emptyList()
    val bruto = rango / cuantas
    val base = 10.0.pow(floor(log10(bruto)))
    val paso = listOf(1.0, 2.0, 5.0, 10.0).first { it * base >= bruto } * base
    var marca = ceil(minimo / paso) * paso
    return buildList { while (marca <= maximo) { add(marca); marca += paso } }
}

/** Una línea de la etiqueta de un día: el color de su disco (null, sin disco), el nombre y el importe. */
@Immutable
class DatoDelDia(val nombre: String, val importe: String, val disco: Color? = null, val hueco: Boolean = false)

private enum class Agarre { PRINCIPIO, FINAL, NUEVO }

/**
 * La gráfica con la que se elige un tramo. Se arrastra de un punto a otro, se mueve cualquiera de sus dos extremos o se
 * usan las flechas del teclado. Dentro del tramo se ve lo que tenías (blanco), lo que pusiste (color del tema) y lo que
 * ganaste (naranja) o perdiste (rayado); fuera, la línea queda en segundo plano. Un toque, o el ratón, enseña las
 * cifras de ese día.
 */
@Composable
fun GraficaCuenta(
    dibujo: DibujoCuenta,
    /** Lo que se ve, de un lado a otro. */
    desde: Long,
    hasta: Long,
    /** El trozo elegido; igual que lo que se ve cuando no se ha elegido ninguno. */
    a: Long,
    b: Long,
    onTramo: (a: Long, b: Long, acabado: Boolean) -> Unit,
    alto: Dp,
    margen: Dp,
    modifier: Modifier = Modifier,
    /** false mientras la gráfica cambia de periodo: no se puede arrastrar. */
    quieta: Boolean = true,
    /** Con eje, los euros van a la derecha, en este ancho. */
    anchoEje: Dp = 0.dp,
    ocultos: Boolean = false,
    /** Lo que se dice bajo cada extremo y lo que lee el lector de pantalla. */
    fecha: (instante: Long, principio: Boolean) -> String,
    descripcion: (instante: Long, principio: Boolean, valor: Double) -> String,
    datos: (instante: Long) -> Pair<String, List<DatoDelDia>>?
) {
    val meta = remember(dibujo, desde, hasta, a, b) { dominioDe(dibujo, desde, hasta, a, b) }
    var dominio by remember { mutableStateOf(meta) }
    val objetivo by rememberUpdatedState(meta)
    val reducido = movimientoReducido()
    // La altura se adapta sin saltos cuando el tramo o el periodo necesitan otra
    LaunchedEffect(reducido) {
        snapshotFlow { objetivo }.collectLatest { m ->
            var antes = withFrameNanos { it }
            while (!reducido && abs(m.bajo - dominio.bajo) + abs(m.alto - dominio.alto) > (m.alto - m.bajo) * 0.003) {
                val ahora = withFrameNanos { it }
                val k = 1 - exp(-(ahora - antes) / 60e6)
                antes = ahora
                dominio = Dominio(dominio.bajo + (m.bajo - dominio.bajo) * k, dominio.alto + (m.alto - dominio.alto) * k)
            }
            dominio = m
        }
    }

    val p = paleta
    val medidor = rememberTextMeasurer(cacheSize = 24)
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val estiloFecha = EstilosMonera.sub.copy(fontSize = 12.5.sp, color = suave, fontFeatureSettings = "tnum")
    val entrada = avanceEntrada(duracion = 1000)
    val densidad = LocalDensity.current
    val altoFechas = with(densidad) { 24.sp.toDp() }
    val focoA = remember { FocusRequester() }
    val focoB = remember { FocusRequester() }
    val toqueA = remember { MutableInteractionSource() }
    val toqueB = remember { MutableInteractionSource() }
    val enfocadoA by toqueA.collectIsFocusedAsState()
    val enfocadoB by toqueB.collectIsFocusedAsState()
    var senalado by remember { mutableStateOf<Long?>(null) }
    var agarrado by remember { mutableStateOf<Agarre?>(null) }
    var cerca by remember { mutableStateOf(false) }
    LaunchedEffect(dibujo, desde, hasta) { senalado = null }

    BoxWithConstraints(modifier.fillMaxWidth().height(alto + altoFechas)) {
        val ancho = constraints.maxWidth.toFloat()
        val m = with(densidad) { margen.toPx() }
        val derecha = ancho - m - with(densidad) { anchoEje.toPx() }
        val util = (derecha - m).coerceAtLeast(1f)
        fun x(t: Long) = m + ((t - desde).toDouble() / (hasta - desde).coerceAtLeast(1) * util).toFloat()

        val vivo by rememberUpdatedState(Lienzo(desde, hasta, a, b, m, util, quieta, dibujo))
        val mover by rememberUpdatedState(onTramo)
        Box(
            Modifier
                .fillMaxWidth()
                .height(alto)
                .pointerHoverIcon(if (cerca || agarrado != null) PointerIcon.Hand else PointerIcon.Crosshair)
                .pointerInput(Unit) {
                    val tocable = 22.dp.toPx()
                    awaitEachGesture {
                        val abajo = awaitFirstDown(requireUnconsumed = false)
                        val l = vivo
                        if (!l.quieto) return@awaitEachGesture
                        val conRaton = abajo.type == PointerType.Mouse
                        // El asa sobresale por fuera de su extremo: la zona que se puede tocar, también
                        val saliente = 8.dp.toPx()
                        val dA = abs(abajo.position.x - l.x(l.a) + saliente)
                        val dB = abs(abajo.position.x - l.x(l.b) - saliente)
                        val quien = when {
                            minOf(dA, dB) > tocable -> Agarre.NUEVO
                            dA <= dB -> Agarre.PRINCIPIO
                            else -> Agarre.FINAL
                        }
                        // Lo que hay entre el dedo y el extremo se conserva: al agarrarlo no salta
                        val resto = when (quien) { Agarre.PRINCIPIO -> abajo.position.x - l.x(l.a); Agarre.FINAL -> abajo.position.x - l.x(l.b); else -> 0f }
                        if (conRaton) {
                            senalado = null
                            when (quien) { Agarre.PRINCIPIO -> focoA.requestFocus(); Agarre.FINAL -> focoB.requestFocus(); else -> Unit }
                        }
                        val umbral = if (conRaton) 3.dp.toPx() else min(viewConfiguration.touchSlop, 9.dp.toPx())
                        when (val fin = esperarArrastre(abajo, umbral, conRaton)) {
                            Gesto.TOQUE -> if (!conRaton && quien == Agarre.NUEVO) senalado = if (senalado == null) l.instante(abajo.position.x) else null
                            Gesto.OTRO -> Unit
                            Gesto.ARRASTRE -> {
                                senalado = null
                                agarrado = quien
                                val origen = l.instante(abajo.position.x)
                                var ultimo = l.a to l.b
                                while (true) {
                                    val cambio = awaitPointerEvent().changes.firstOrNull { it.id == abajo.id } ?: break
                                    if (!cambio.pressed) { cambio.consume(); break }
                                    if (cambio.positionChange() != Offset.Zero) {
                                        cambio.consume()
                                        val t = vivo.instante(cambio.position.x - resto)
                                        val nuevo = when (quien) {
                                            Agarre.PRINCIPIO -> l.conPrincipio(t, ultimo.second)
                                            Agarre.FINAL -> l.conFinal(t, ultimo.first)
                                            Agarre.NUEVO -> l.entre(min(t, origen), max(t, origen))
                                        }
                                        if (nuevo != ultimo) { ultimo = nuevo; mover(nuevo.first, nuevo.second, false) }
                                    }
                                }
                                agarrado = null
                                mover(ultimo.first, ultimo.second, true)
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            val c = e.changes.firstOrNull() ?: continue
                            if (c.type != PointerType.Mouse) continue
                            val l = vivo
                            val fuera = e.type == PointerEventType.Exit || c.pressed || !l.quieto
                            cerca = !fuera && minOf(abs(c.position.x - l.x(l.a)), abs(c.position.x - l.x(l.b))) < 14.dp.toPx()
                            senalado = if (fuera || cerca || c.position.x > l.margen + l.util + 6.dp.toPx()) null else l.instante(c.position.x)
                        }
                    }
                }
        ) {
            Canvas(Modifier.matchParentSize()) {
                val d = dominio
                val arriba = 10.dp.toPx()
                fun y(v: Double) = (arriba + (1 - (v - d.bajo) / (d.alto - d.bajo)) * (size.height - arriba)).toFloat()
                val dibujado = entrada()
                if (anchoEje > 0.dp) {
                    val rango = d.alto - d.bajo
                    for (marca in marcasEje(d.bajo, d.alto)) {
                        val ym = y(marca)
                        if (marca <= 0 || ym < 12.dp.toPx() || ym > size.height - 8.dp.toPx()) continue
                        drawLine(p.tinta.copy(alpha = 0.1f), Offset(0f, ym), Offset(size.width, ym), 1.dp.toPx())
                        if (!ocultos) {
                            val texto = medidor.measure(formatearNumero(marca, if (rango < 8) 1 else 0) + " €", estiloFecha)
                            drawText(texto, topLeft = Offset(size.width - 14.dp.toPx() - texto.size.width, ym - texto.size.height - 1.dp.toPx()))
                        }
                    }
                }
                clipRect(left = m, right = m + util * dibujado) { pintarCuenta(dibujo, desde, hasta, a, b, ::x, ::y, p.tinta, p.teniasEnGrafica, p.puesto, p.ganado) }
                if (dibujado >= 1f) {
                    extremo(x(a), principio = true, enfocadoA, p.tinta, p.campo)
                    extremo(x(b), principio = false, enfocadoB, p.tinta, p.campo)
                }
                senalado?.takeIf { it in desde..hasta }?.let { t ->
                    val punto = Offset(x(t), y(dibujo.valorEn(t)))
                    drawLine(p.tinta.copy(alpha = 0.5f), Offset(punto.x, 0f), Offset(punto.x, size.height), 1.dp.toPx())
                    drawCircle(p.campo, 6.dp.toPx(), punto)
                    drawCircle(p.tinta, 4.dp.toPx(), punto)
                }
            }
            // Los dos extremos, para el teclado y el lector de pantalla
            val agarre = with(densidad) { 44.dp.toPx() }
            listOf(true, false).forEach { principio ->
                val t = if (principio) a else b
                fun ir(nuevo: Long) {
                    if (!quieta) return
                    val l = vivo
                    val (na, nb) = if (principio) l.conPrincipio(nuevo, l.b) else l.conFinal(nuevo, l.a)
                    senalado = null
                    onTramo(na, nb, true)
                }
                Box(
                    Modifier
                        .offset { IntOffset((x(t) - agarre / 2).roundToInt(), 0) }
                        .size(44.dp, alto)
                        .sinGestoAtras()
                        .focusRequester(if (principio) focoA else focoB)
                        .onKeyEvent { e ->
                            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                            val paso = vivo.paso
                            val t0 = vivo.redondo(t, principio)
                            val salto = if (paso == HORA_MS) 24 * paso else 30 * paso
                            val nuevo = when (e.key) {
                                Key.DirectionLeft, Key.DirectionDown -> t0 - paso * (if (e.isShiftPressed) 7 else 1)
                                Key.DirectionRight, Key.DirectionUp -> t0 + paso * (if (e.isShiftPressed) 7 else 1)
                                Key.PageDown -> t0 - salto
                                Key.PageUp -> t0 + salto
                                Key.MoveHome -> if (principio) desde else a
                                Key.MoveEnd -> if (principio) b else hasta
                                else -> return@onKeyEvent false
                            }
                            ir(nuevo)
                            true
                        }
                        .focusable(interactionSource = if (principio) toqueA else toqueB)
                        .semantics {
                            contentDescription = if (principio) "Principio del tramo" else "Final del tramo"
                            stateDescription = descripcion(t, principio, if (principio) dibujo.teniasAntesDe(t) else dibujo.valorEn(t))
                            progressBarRangeInfo = ProgressBarRangeInfo(((t - desde).toDouble() / (hasta - desde).coerceAtLeast(1)).toFloat().coerceIn(0f, 1f), 0f..1f)
                            setProgress { parte -> ir(desde + ((hasta - desde) * parte.toDouble()).roundToLong()); true }
                        }
                )
            }
            senalado?.takeIf { it in desde..hasta }?.let { t -> datos(t)?.let { (titulo, lineas) -> EtiquetaDelDia(titulo, lineas, x(t), alto) } }
        }
        // Cada fecha va bajo su extremo; si no caben, una al lado de la otra
        Canvas(Modifier.offset(y = alto).fillMaxWidth().height(altoFechas)) {
            if (entrada() < 1f) return@Canvas
            val ta = medidor.measure(fecha(a, true), estiloFecha, maxLines = 1)
            val tb = medidor.measure(fecha(b, false), estiloFecha, maxLines = 1)
            val wa = ta.size.width.toFloat()
            val wb = tb.size.width.toFloat()
            val hueco = 14.dp.toPx()
            val tope = if (anchoEje > 0.dp) derecha + wb / 2 else size.width - m
            var xa = (x(a) - wa / 2).coerceAtMost(tope - wb - hueco - wa).coerceAtLeast(m)
            var xb = (x(b) - wb / 2).coerceAtMost(tope - wb).coerceAtLeast(m + wa + hueco)
            if (xb - xa - wa < hueco) {
                val centro = (xa + wa + xb) / 2
                xa = (centro - hueco / 2 - wa).coerceAtLeast(m)
                xb = (xa + wa + hueco)
                if (xb + wb > tope) { xb = tope - wb; xa = xb - hueco - wa }
            }
            drawText(ta, topLeft = Offset(xa, 3.dp.toPx()))
            drawText(tb, topLeft = Offset(xb, 3.dp.toPx()))
        }
    }
}

/** Lo que necesita un gesto para pasar de píxeles a instantes, y las reglas de lo que se puede elegir. */
private class Lienzo(val desde: Long, val hasta: Long, val a: Long, val b: Long, val margen: Float, val util: Float, val quieto: Boolean, val dibujo: DibujoCuenta) {
    private val horas = porHoras(desde, hasta)
    val paso: Long = if (horas) HORA_MS else DIA_MS

    fun x(t: Long) = margen + ((t - desde).toDouble() / (hasta - desde).coerceAtLeast(1) * util).toFloat()
    fun instante(x: Float) = desde + ((((x - margen) / util).coerceIn(0f, 1f)).toDouble() * (hasta - desde)).roundToLong()

    /** De dónde parte el teclado: del día entero, aunque el extremo sea la hora de la primera operación o la de ahora. */
    fun redondo(t: Long, principio: Boolean): Long = if (horas) t else if (principio) instanteLocal(diaLocal(t)) else finDelDia(t)

    // Los días van enteros: el tramo empieza a las 0:00 y acaba a las 23:59
    private fun principio(t: Long) = (if (horas) (t.toDouble() / HORA_MS).roundToLong() * HORA_MS else instanteLocal(diaLocal(t + DIA_MS / 2))).coerceIn(desde, hasta)
    private fun final(t: Long) = (if (horas) (t.toDouble() / HORA_MS).roundToLong() * HORA_MS else finDelDia(t - DIA_MS / 2)).coerceIn(desde, hasta)

    fun conPrincipio(t: Long, b: Long): Pair<Long, Long> = principio(min(t, b - paso + 1)).coerceAtMost(max(desde, b - paso + 1)) to b
    fun conFinal(t: Long, a: Long): Pair<Long, Long> = a to final(max(t, a + paso - 1)).coerceAtLeast(min(hasta, a + paso - 1))
    fun entre(t0: Long, t1: Long): Pair<Long, Long> {
        val inicio = if (horas) principio(t0) else instanteLocal(diaLocal(t0)).coerceAtLeast(desde)
        val fin = if (horas) final(t1) else finDelDia(t1).coerceAtMost(hasta)
        return min(inicio, max(desde, hasta - paso + 1)) to max(fin, min(hasta, inicio + paso - 1))
    }
}

private enum class Gesto { TOQUE, ARRASTRE, OTRO }

/** Espera a saber si el dedo toca, arrastra a lo ancho o quiere mover la página (entonces no se le quita el gesto). */
private suspend fun AwaitPointerEventScope.esperarArrastre(abajo: PointerInputChange, umbral: Float, conRaton: Boolean): Gesto {
    var total = Offset.Zero
    while (true) {
        val cambio = awaitPointerEvent().changes.firstOrNull { it.id == abajo.id } ?: return Gesto.OTRO
        if (cambio.isConsumed) return Gesto.OTRO
        if (!cambio.pressed) return Gesto.TOQUE
        total += cambio.positionChange()
        if (abs(total.x) > umbral && (conRaton || abs(total.x) > abs(total.y))) { cambio.consume(); return Gesto.ARRASTRE }
        if (!conRaton && abs(total.y) > umbral) return Gesto.OTRO
    }
}

private fun DrawScope.pintarCuenta(
    dibujo: DibujoCuenta, desde: Long, hasta: Long, a: Long, b: Long,
    x: (Long) -> Float, y: (Double) -> Float, tinta: Color, blanco: Color, puesto: Color, ganado: Color
) {
    val suelo = size.height
    fun linea(ts: LongArray, f: (Long) -> Double) = Path().apply { ts.forEachIndexed { i, t -> val px = x(t); val py = y(f(t)); if (i == 0) moveTo(px, py) else lineTo(px, py) } }
    fun hastaElSuelo(l: Path, ts: LongArray) = Path().apply { addPath(l); lineTo(x(ts.last()), suelo); lineTo(x(ts.first()), suelo); close() }
    val trazo = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val xa = x(a)
    val xb = x(b)

    if (a > desde || b < hasta) {
        val todo = dibujo.instantes(max(desde, dibujo.desde), min(hasta, dibujo.hasta))
        val l = linea(todo, dibujo::valorEn)
        val area = hastaElSuelo(l, todo)
        fun lado(izquierda: Float, derecha: Float) {
            if (derecha > izquierda) clipRect(izquierda, 0f, derecha, suelo) {
                drawPath(area, tinta.copy(alpha = 0.1f))
                drawPath(l, tinta.copy(alpha = 0.42f), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
            }
        }
        lado(0f, xa)
        lado(xb, size.width)
    }

    val ts = dibujo.instantes(a, b)
    val tenias = dibujo.teniasAntesDe(a)
    val valores = DoubleArray(ts.size) { dibujo.valorEn(ts[it]) }
    val niveles = DoubleArray(ts.size) { dibujo.nivelEn(ts[it], a, tenias) }
    fun franja(arriba: (Int) -> Double, abajo: ((Int) -> Double)?) = Path().apply {
        ts.indices.forEach { i -> if (i == 0) moveTo(x(ts[i]), y(arriba(i))) else lineTo(x(ts[i]), y(arriba(i))) }
        if (abajo == null) { lineTo(xb, suelo); lineTo(xa, suelo) }
        else ts.indices.reversed().forEach { i -> lineTo(x(ts[i]), y(abajo(i))) }
        close()
    }
    clipRect(xa, 0f, xb, suelo) {
        // De atrás adelante: lo ganado, encima lo puesto y encima lo que ya se tenía. Así no quedan rendijas entre franjas
        drawPath(franja({ valores[it] }, null), ganado)
        drawPath(franja({ min(valores[it], niveles[it]) }, null), puesto)
        if (tenias > 0.01) drawPath(franja({ minOf(tenias, valores[it], niveles[it]) }, null), blanco)
        val falta = ts.indices.any { niveles[it] > valores[it] + 0.005 }
        if (falta) {
            clipPath(franja({ max(niveles[it], valores[it]) }, { valores[it] })) {
                val paso = 7.dp.toPx()
                val rayas = Path()
                var d = xa - suelo
                while (d < xb) { rayas.moveTo(d, suelo); rayas.lineTo(d + suelo, 0f); d += paso }
                drawPath(rayas, tinta.copy(alpha = 0.42f), style = Stroke(1.3.dp.toPx()))
            }
        }
        // La raya que separa lo ganado de lo puesto, también para quien no distingue los dos colores; discontinua donde falta
        val alto = y(0.0) - y(1.0)
        fun raya(si: (Int) -> Boolean) = Path().apply {
            var sigue = false
            ts.indices.forEach { i ->
                if (si(i)) { if (sigue) lineTo(x(ts[i]), y(niveles[i])) else moveTo(x(ts[i]), y(niveles[i])); sigue = true } else sigue = false
            }
        }
        val minimo = 1.5.dp.toPx()
        drawPath(raya { (valores[it] - niveles[it]) * alto > minimo }, tinta.copy(alpha = 0.4f), style = Stroke(1.1.dp.toPx()))
        if (falta) drawPath(
            raya { (niveles[it] - valores[it]) * alto > minimo }, tinta.copy(alpha = 0.7f),
            style = Stroke(1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())))
        )
        drawPath(linea(ts, dibujo::valorEn), tinta, style = trazo)
    }
}

/** Un extremo del tramo: su raya de arriba abajo y, por fuera, el asa. */
private fun DrawScope.extremo(x: Float, principio: Boolean, enfocado: Boolean, tinta: Color, fondo: Color) {
    drawLine(tinta, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
    val ancho = 19.dp.toPx()
    val alto = 36.dp.toPx()
    val arriba = (size.height - alto) / 2
    val izquierda = if (principio) x - ancho else x
    val r = CornerRadius(8.dp.toPx())
    val nada = CornerRadius.Zero
    fun asa(crece: Float) = Path().apply {
        addRoundRect(RoundRect(
            Rect(izquierda - crece, arriba - crece, izquierda + ancho + crece, arriba + alto + crece),
            topLeft = if (principio) r else nada, topRight = if (principio) nada else r, bottomRight = if (principio) nada else r, bottomLeft = if (principio) r else nada
        ))
    }
    if (enfocado) { drawPath(asa(5.dp.toPx()), tinta); drawPath(asa(3.dp.toPx()), fondo) }
    drawPath(asa(0f), tinta)
    listOf(-2.4f, 2.4f).forEach { d ->
        val cx = izquierda + ancho / 2 + d.dp.toPx()
        drawLine(fondo, Offset(cx, size.height / 2 - 5.dp.toPx()), Offset(cx, size.height / 2 + 5.dp.toPx()), 1.6.dp.toPx(), StrokeCap.Round)
    }
}

/** Las cifras de un día, junto al punto y sin salirse de la gráfica. */
@Composable
private fun EtiquetaDelDia(titulo: String, lineas: List<DatoDelDia>, x: Float, alto: Dp) {
    val claro = MaterialTheme.colorScheme.background
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .layout { medible, r ->
                val c = medible.measure(r.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity))
                val hueco = 14.dp.roundToPx()
                val izquierda = if (x + hueco + c.width > r.maxWidth - 6.dp.roundToPx()) x - hueco - c.width else x + hueco
                layout(r.maxWidth, r.maxHeight) { c.place(izquierda.roundToInt().coerceIn(6.dp.roundToPx(), max(6.dp.roundToPx(), r.maxWidth - c.width)), 0) }
            }
            .clip(RoundedCornerShape(Medidas.radioPieza))
            .background(paleta.tinta)
            .width(IntrinsicSize.Max)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(titulo, style = EstilosMonera.antetitulo, color = claro, maxLines = 1)
        lineas.forEach { d ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (d.disco != null || d.hueco) {
                    Box(Modifier.size(9.dp).clip(CircleShape).then(if (d.disco != null) Modifier.background(d.disco) else Modifier).border(1.1.dp, claro, CircleShape))
                    Spacer(Modifier.width(6.dp))
                }
                Text(d.nombre, style = EstilosMonera.sub, color = claro.copy(alpha = 0.85f), maxLines = 1)
                Spacer(Modifier.weight(1f).padding(start = 16.dp))
                Text(d.importe, style = EstilosMonera.valorPar.copy(fontSize = 13.sp), color = claro, maxLines = 1)
            }
        }
    }
}
