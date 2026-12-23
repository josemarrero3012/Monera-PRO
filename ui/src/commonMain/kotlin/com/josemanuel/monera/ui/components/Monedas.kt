package com.josemanuel.monera.ui.components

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
import kotlin.math.abs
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

/**
 * Pila de monedas a escala: la altura de color es el dinero puesto y la naranja, lo ganado encima.
 * Si se pierde, faltan monedas y un trazo discontinuo marca hasta dónde llegaba lo puesto.
 * Las monedas caen una a una al entrar; al cambiar los datos, la pila crece o mengua.
 */
@Composable
fun PilaMonedas(
    puesto: Double,
    ganado: Double,
    modifier: Modifier = Modifier,
    ancho: Dp = 76.dp,
    monedas: Int = 9,
    descripcion: String? = null
) {
    val lisa = imageResource(Res.drawable.moneda_lisa)
    val naranja = imageResource(Res.drawable.moneda_ganada)
    val p = paleta
    val tinte = remember(p.puesto) { tinteDe(p.puesto) }
    val total = max(puesto, puesto + ganado).takeIf { it > 0 } ?: 1.0
    val cuenta = monedas.toFloat()
    // En monedas: hasta dónde llega lo puesto que sigue ahí y hasta dónde llega todo
    val base = (min(puesto, puesto + ganado).coerceAtLeast(0.0) / total * cuenta).toFloat()
    val cima = ((puesto + ganado).coerceAtLeast(0.0) / total * cuenta).toFloat()
    val reducido = movimientoReducido()
    var vista by rememberSaveable { mutableStateOf(false) }
    val caida = remember { Animatable(if (reducido || vista) 1f else 0f) }
    val baseViva = remember { Animatable(base) }
    val cimaViva = remember { Animatable(cima) }
    LaunchedEffect(Unit) {
        caida.animateTo(1f, tween(1250, 150, LinearEasing))
        vista = true
    }
    LaunchedEffect(base) { if (reducido) baseViva.snapTo(base) else baseViva.animateTo(base, tween(650, easing = Frenada)) }
    LaunchedEffect(cima) { if (reducido) cimaViva.snapTo(cima) else cimaViva.animateTo(cima, tween(650, easing = Frenada)) }
    val altoDp = ancho * (ALTO_CARA + GROSOR_MONEDA * monedas)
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
        tramo(lisa, tinte, 0f, min(b, c), 0)
        tramo(naranja, null, min(b, c), c, ceil(b).toInt())

        val antes = (puesto / total * cuenta).toFloat()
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

/**
 * Barra a escala con lo puesto y lo ganado. Con pérdidas, lo que falta queda como hueco rayado.
 * Dice lo mismo que [PilaMonedas] donde no cabe una pila.
 */
@Composable
fun BarraPuestoGanado(puesto: Double, ganado: Double, modifier: Modifier = Modifier, alto: Dp = GROSOR_BARRA, espera: Int = 0) {
    val p = paleta
    val total = max(puesto, puesto + ganado).takeIf { it > 0 } ?: 1.0
    val queda = parteAnimada((min(puesto, puesto + ganado).coerceAtLeast(0.0) / total).toFloat(), espera)
    val aparece = parteAnimada((abs(ganado) / total).toFloat().coerceIn(0f, 1f), espera + 350)
    Canvas(modifier.fillMaxWidth().height(alto)) {
        val r = CornerRadius(size.height / 2)
        val hueco = 3.dp.toPx()
        val xQueda = size.width * queda()
        val anchoGanado = max(size.width * aparece(), if (ganado != 0.0 && aparece() > 0f) size.height else 0f)
        val corte = min(xQueda, size.width - anchoGanado)
        if (corte > hueco) drawRoundRect(p.puesto, size = Size(corte - hueco / 2, size.height), cornerRadius = r)
        if (ganado > 0) drawRoundRect(p.ganado, Offset(corte + hueco / 2, 0f), Size((anchoGanado - hueco / 2).coerceAtLeast(0f), size.height), r)
        else if (ganado < 0) drawRoundRect(
            p.tinta.copy(alpha = 0.5f),
            Offset(corte + hueco, 1.dp.toPx()),
            Size((anchoGanado - hueco - 1.dp.toPx()).coerceAtLeast(0f), size.height - 2.dp.toPx()),
            r,
            style = Stroke(1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
        )
    }
}
