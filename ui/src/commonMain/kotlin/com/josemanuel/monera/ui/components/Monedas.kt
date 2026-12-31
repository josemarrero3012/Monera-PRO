package com.josemanuel.monera.ui.components

import androidx.compose.runtime.Immutable
import com.josemanuel.monera.ui.theme.Paleta
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.recursos.Res
import com.josemanuel.monera.ui.recursos.moneda_ganada
import com.josemanuel.monera.ui.recursos.moneda_ganada_giro
import com.josemanuel.monera.ui.recursos.moneda_lisa
import com.josemanuel.monera.ui.recursos.moneda_lisa_giro
import com.josemanuel.monera.ui.theme.paleta
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.imageResource

/**
 * Las monedas de Monera: las mismas de la web, sacadas de su modelo 3D a imágenes (fotogramas de media vuelta y
 * una moneda tumbada para las pilas). Las lisas se tiñen con el color de «puesto» de cada tema; las naranjas son lo ganado.
 */

private const val FOTOGRAMAS = 16
private const val COLUMNAS = 4

/** Medidas de la moneda tumbada, en proporción a su ancho. */
private const val ALTO_MONEDA = 192f / 368f
private const val GROSOR_MONEDA = 0.136f
private const val ALTO_CARA = ALTO_MONEDA - GROSOR_MONEDA

private fun DrawScope.pintar(img: ImageBitmap, x: Float, y: Float, ancho: Float, tinte: ColorFilter?, alpha: Float = 1f) {
    drawImage(
        img,
        dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
        dstSize = IntSize(ancho.roundToInt(), (ancho * ALTO_MONEDA).roundToInt()),
        colorFilter = tinte,
        alpha = alpha,
        filterQuality = FilterQuality.Medium
    )
}

private fun tinteDe(color: Color) = ColorFilter.tint(color, BlendMode.Modulate)

/** Fotograma de media vuelta: [giro] en vueltas de la moneda (0 y 0,5 de canto; 0,25 de frente). */
private fun DrawScope.pintarGiro(hoja: ImageBitmap, giro: Float, tinte: ColorFilter?) {
    val vuelta = ((giro % 0.5f) + 0.5f) % 0.5f * 2f
    val k = (vuelta * FOTOGRAMAS).toInt().coerceIn(0, FOTOGRAMAS - 1)
    val lado = hoja.width / COLUMNAS
    if (lado < 2) return // En la web la imagen tarda un instante en llegar
    drawImage(
        hoja,
        srcOffset = IntOffset(k % COLUMNAS * lado, k / COLUMNAS * lado),
        srcSize = IntSize(lado, lado),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        colorFilter = tinte,
        filterQuality = FilterQuality.Medium
    )
}

/** Moneda suelta en una postura fija (giro 0,2: casi de frente). */
@Composable
fun Moneda(tamano: Dp, modifier: Modifier = Modifier, ganada: Boolean = true, giro: () -> Float = { 0.2f }) {
    val hoja = imageResource(if (ganada) Res.drawable.moneda_ganada_giro else Res.drawable.moneda_lisa_giro)
    val puesto = paleta.puesto
    val tinte = remember(ganada, puesto) { if (ganada) null else tinteDe(puesto) }
    Canvas(modifier.size(tamano)) { pintarGiro(hoja, giro(), tinte) }
}

/** Espera: una moneda que da vueltas. Sustituye a la rueda de carga. */
@Composable
fun MonedaCargando(modifier: Modifier = Modifier, tamano: Dp = 44.dp, descripcion: String = "Cargando") {
    val con = modifier.semantics { contentDescription = descripcion }
    if (movimientoReducido()) {
        Moneda(tamano, con)
        return
    }
    val giro by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart))
    Moneda(tamano, con, giro = { giro })
}

/** Moneda que entra lanzada al aire: sube, gira y se queda casi de frente. Para pantallas vacías y de acceso. */
@Composable
fun MonedaLanzada(tamano: Dp, modifier: Modifier = Modifier, ganada: Boolean = true, espera: Int = 0) {
    val avance = avanceEntrada(duracion = 1300, espera = espera)
    Box(modifier.size(tamano)) {
        Moneda(
            tamano,
            Modifier.offset {
                val p = avance()
                // Parábola: despega de abajo, pasa de largo y cae a su sitio
                IntOffset(0, ((1f - p) * tamano.toPx() * 0.9f - 4f * p * (1f - p) * tamano.toPx() * 0.5f).roundToInt())
            },
            ganada = ganada,
            giro = { 1.7f + (1f - avance()) * -1.5f }
        )
    }
}

/** Lo que ya tenías al empezar un tramo: blanco, ni puesto ni ganado. Las monedas lo llevan en su dibujo sin teñir. */
val Paleta.tenias: Color get() = if (oscura) Color(0xFFE4DDD2) else Color.White

/** El mismo blanco en una superficie grande: en oscuro, más apagado para que no deslumbre. */
val Paleta.teniasEnGrafica: Color get() = if (oscura) Color(0xFFC9C0B4) else Color.White

/** Alto de una [PilaMonedas] de [monedas] y su paso de una moneda a la siguiente, según el ancho. */
fun altoPila(ancho: Dp, monedas: Int): Dp = ancho * (ALTO_CARA + GROSOR_MONEDA * monedas)

/** De dónde a dónde va cada parte de una pila, en monedas: lo que tenías, lo que pusiste y lo que ganaste (o te falta). */
@Immutable
class PartesPila(val blancas: Float, val base: Float, val cima: Float, val antes: Float)

fun partesPila(tenias: Double, puesto: Double, ganado: Double, monedas: Int): PartesPila {
    val nivel = (tenias + puesto).coerceAtLeast(0.0)
    val valor = (tenias + puesto + ganado).coerceAtLeast(0.0)
    val total = max(nivel, valor).takeIf { it > 0 } ?: 1.0
    fun en(v: Double) = (v.coerceAtLeast(0.0) / total * monedas).toFloat()
    return PartesPila(en(minOf(tenias, nivel, valor)), en(min(nivel, valor)), en(valor), en(nivel))
}

/**
 * Pila de monedas a escala: abajo, en blanco, lo que ya tenías; encima, en el color del tema, lo que pusiste; y arriba,
 * en naranja, lo que ganaste. Si se pierde, faltan monedas y un trazo discontinuo marca hasta dónde llegaba.
 * Las monedas caen una a una al entrar; al cambiar los datos, la pila crece o mengua.
 */
@Composable
fun PilaMonedas(
    puesto: Double,
    ganado: Double,
    modifier: Modifier = Modifier,
    ancho: Dp = 76.dp,
    monedas: Int = 9,
    descripcion: String? = null,
    tenias: Double = 0.0,
    /** true mientras se arrastra un tramo: la pila va con el dedo, sin animarse aparte. */
    alInstante: Boolean = false
) {
    val lisa = imageResource(Res.drawable.moneda_lisa)
    val naranja = imageResource(Res.drawable.moneda_ganada)
    val p = paleta
    val tinte = remember(p.puesto) { tinteDe(p.puesto) }
    val partes = partesPila(tenias, puesto, ganado, monedas)
    val base = partes.base
    val cima = partes.cima
    val reducido = movimientoReducido()
    var vista by rememberSaveable { mutableStateOf(false) }
    val caida = remember { Animatable(if (reducido || vista) 1f else 0f) }
    val blancasVivas = remember { Animatable(partes.blancas) }
    val baseViva = remember { Animatable(base) }
    val cimaViva = remember { Animatable(cima) }
    val antesVivo = remember { Animatable(partes.antes) }
    LaunchedEffect(Unit) {
        caida.animateTo(1f, tween(1250, 150, LinearEasing))
        vista = true
    }
    val deGolpe = reducido || alInstante
    listOf(blancasVivas to partes.blancas, baseViva to base, cimaViva to cima, antesVivo to partes.antes).forEach { (viva, meta) ->
        LaunchedEffect(viva, meta) { if (deGolpe) viva.snapTo(meta) else viva.animateTo(meta, tween(650, easing = Frenada)) }
    }
    val altoDp = altoPila(ancho, monedas)
    Canvas(
        modifier
            .size(ancho, altoDp)
            .then(if (descripcion != null) Modifier.semantics { contentDescription = descripcion } else Modifier)
    ) {
        val w = size.width
        val paso = w * GROSOR_MONEDA
        val suelo = size.height - w * ALTO_CARA // y de la cara con la pila a cero
        val b = baseViva.value
        val c = cimaViva.value
        // Sombra en el suelo
        drawOval(p.tinta.copy(alpha = if (p.oscura) 0f else 0.13f), Offset(w * 0.03f, suelo + w * 0.035f), Size(w * 0.97f, w * ALTO_CARA))

        val piezas = ceil(c - 0.001f).toInt().coerceAtLeast(0)
        fun cae(i: Int): Float {
            val t = ((caida.value * (piezas + 5) - i) / 5f).coerceIn(0f, 1f)
            // Caída libre y un bote corto al llegar
            return if (t < 0.7f) (1f - (t / 0.7f) * (t / 0.7f)) * w * 2.4f
            else { val r = (t - 0.7f) / 0.3f; 4f * r * (1f - r) * w * 0.045f }
        }
        fun vive(i: Int) = caida.value >= 1f || caida.value * (piezas + 5) > i

        // Tramo de [desde] a [hasta]: una moneda entera por cada unidad y, si sobra, una más fina a su medida
        fun tramo(img: ImageBitmap, filtro: ColorFilter?, desde: Float, hasta: Float, orden: Int) {
            var y = desde
            var i = orden
            while (y < hasta - 0.004f) {
                val grueso = min(1f, hasta - y)
                if (vive(i)) {
                    val alto = y + grueso
                    // Un poco de desorden, como una pila hecha a mano
                    val lado = if (monedas > 1) floatArrayOf(0f, 0.018f, -0.012f, 0.008f, -0.02f, 0.014f)[i % 6] * w else 0f
                    val yc = suelo - alto * paso - cae(i)
                    if (grueso > 0.995f) pintar(img, lado, yc, w, filtro)
                    else clipPath(silueta(lado, yc, w, grueso * paso)) { pintar(img, lado, yc, w, filtro) }
                }
                y += grueso
                i++
            }
        }
        val blancas = min(blancasVivas.value, min(b, c))
        tramo(lisa, null, 0f, blancas, 0)
        tramo(lisa, tinte, blancas, min(b, c), ceil(blancas).toInt())
        tramo(naranja, null, min(b, c), c, ceil(b).toInt())

        val antes = antesVivo.value
        if (ganado < 0 && caida.value >= 1f && antes - c > 0.05f) {
            drawOval(
                p.tinta.copy(alpha = 0.55f),
                Offset(w * 0.02f, suelo - antes * paso),
                Size(w * 0.96f, w * ALTO_CARA * 0.98f),
                style = Stroke(1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
            )
        }
    }
}

/** Contorno de una moneda tumbada con el canto de [canto] píxeles: la cara, y la misma cara un canto más abajo. */
private fun silueta(x: Float, y: Float, w: Float, canto: Float): Path {
    val cara = w * ALTO_CARA
    return Path().apply {
        addOval(Rect(x, y, x + w, y + cara))
        addRect(Rect(x, y + cara / 2, x + w, y + cara / 2 + canto))
        addOval(Rect(x, y + canto, x + w, y + cara + canto))
    }
}

/** Lo que mide de largo una [BarraCuenta]: lo que habría sin pérdidas o lo que hay, lo mayor. */
fun largoBarra(tenias: Double, puesto: Double, ganado: Double): Double =
    max(tenias + puesto, tenias + puesto + ganado).coerceAtLeast(0.0)

/**
 * Lo mismo que [PilaMonedas], tumbado: lo que tenías, lo que pusiste y lo que ganaste. Lo que se pierde queda rayado.
 * Con [escala] (el [largoBarra] mayor de la lista) todas las barras se pueden comparar entre sí.
 */
@Composable
fun BarraCuenta(
    puesto: Double,
    ganado: Double,
    modifier: Modifier = Modifier,
    tenias: Double = 0.0,
    escala: Double? = null,
    alto: Dp = 8.dp,
    alInstante: Boolean = false
) {
    val p = paleta
    val nivel = (tenias + puesto).coerceAtLeast(0.0)
    val valor = (tenias + puesto + ganado).coerceAtLeast(0.0)
    val tope = (escala ?: max(nivel, valor)).takeIf { it > 0 } ?: 1.0
    val metas = listOf(minOf(tenias, nivel, valor), min(nivel, valor), valor, max(nivel, valor)).map { (it.coerceAtLeast(0.0) / tope).toFloat() }
    val reducido = movimientoReducido()
    val cortes = remember { metas.map { Animatable(if (reducido || alInstante) it else 0f) } }
    metas.forEachIndexed { i, meta ->
        LaunchedEffect(meta) { if (reducido || alInstante) cortes[i].snapTo(meta) else cortes[i].animateTo(meta, tween(650, easing = Frenada)) }
    }
    val rayas = remember { Path() }
    Canvas(modifier.fillMaxWidth().height(alto)) {
        val (x1, x2, x3, x4) = cortes.map { it.value * size.width }
        // Algo que se tiene no puede medir cero: por poco que sea, se ve
        val fin = max(x4, if (nivel > 0 || valor > 0) size.height * 0.45f else 0f)
        val contorno = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(0f, 0f, fin, size.height), CornerRadius(size.height / 2))) }
        fun parte(color: Color, desde: Float, hasta: Float) { if (hasta > desde) drawRect(color, Offset(desde, 0f), Size(hasta - desde, size.height)) }
        clipPath(contorno) {
            parte(p.tenias, 0f, x1)
            parte(p.puesto, x1, x2)
            parte(p.ganado, x2, x3)
            if (x4 > x3) clipRect(x3, 0f, x4, size.height) {
                rayas.reset()
                val paso = 5.dp.toPx()
                var x = x3 - size.height
                while (x < x4) { rayas.moveTo(x, size.height); rayas.lineTo(x + size.height, 0f); x += paso }
                drawPath(rayas, p.tinta.copy(alpha = 0.55f), style = Stroke(1.3.dp.toPx()))
            }
        }
        // El blanco no se distingue de un fondo claro sin su borde
        if (x1 > 0f && !p.oscura) clipRect(right = x1) {
            clipPath(contorno) { drawPath(contorno, p.tinta.copy(alpha = 0.32f), style = Stroke(2.dp.toPx())) }
            if (x1 < fin) drawLine(p.tinta.copy(alpha = 0.32f), Offset(x1, 0f), Offset(x1, size.height), 1.dp.toPx())
        }
    }
}
