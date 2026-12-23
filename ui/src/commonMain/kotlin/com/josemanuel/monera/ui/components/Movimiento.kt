package com.josemanuel.monera.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.theme.EstilosMonera
import kotlin.math.floor

/**
 * Movimiento de la app. Las mismas reglas que en la web: cada animación enseña algo (de dónde sale una cifra,
 * qué ha cambiado, qué está elegido), dura poco y, con «reducir movimiento» puesto en el móvil, no ocurre.
 */

/** Curva de la web: sale rápido y frena con suavidad. */
val Frenada = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** Si la persona ha pedido menos movimiento en los ajustes de su dispositivo. */
@Composable
expect fun movimientoReducido(): Boolean

/** Avance de 0 a 1 de una entrada. [clave] la repite; al volver a la pantalla ya está hecha y no se repite. */
@Composable
fun avanceEntrada(clave: Any? = Unit, duracion: Int = 900, espera: Int = 0): () -> Float {
    val reducido = movimientoReducido()
    var hecha by rememberSaveable { mutableStateOf<String?>(null) }
    val actual = clave.toString()
    val avance = remember(clave) { Animatable(if (reducido || hecha == actual) 1f else 0f) }
    LaunchedEffect(clave, reducido) {
        if (reducido) avance.snapTo(1f) else avance.animateTo(1f, tween(duracion, espera, Frenada))
        hecha = actual
    }
    return { avance.value }
}

/** Entrada escalonada de las piezas de una pantalla: suben un poco y aparecen, una tras otra según su [orden]. */
fun Modifier.entrada(orden: Int = 0): Modifier = composed {
    val avance = avanceEntrada(duracion = 520, espera = orden.coerceAtMost(9) * 45)
    graphicsLayer {
        val p = avance()
        alpha = p
        translationY = (1f - p) * 22.dp.toPx()
    }
}

/** Lo que se pulsa se hunde un poco bajo el dedo. */
fun Modifier.hundir(interaccion: InteractionSource, hasta: Float = 0.96f): Modifier = composed {
    val pulsado by interaccion.collectIsPressedAsState()
    val reducido = movimientoReducido()
    val escala by animateFloatAsState(
        if (pulsado && !reducido) hasta else 1f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
    )
    graphicsLayer { scaleX = escala; scaleY = escala }
}

/**
 * Cifra cuyos dígitos ruedan hasta su valor, como un contador. Se ajusta al ancho que tiene: una cartera grande
 * reduce la letra en vez de cortarse. Los lectores de pantalla leen siempre el texto entero.
 */
@Composable
fun CifraRodante(texto: String, modifier: Modifier = Modifier, estilo: TextStyle = EstilosMonera.cifra, color: Color = Color.Unspecified) {
    val medidor = rememberTextMeasurer(cacheSize = 32)
    val tinta = if (color == Color.Unspecified) LocalContentColor.current else color
    val reducido = movimientoReducido()
    // Lo último que se enseñó: al volver a la pantalla no se cuenta otra vez desde cero
    var previo by rememberSaveable { mutableStateOf("") }
    val desde = remember(texto) { previo }
    val avance = remember(texto) { Animatable(if (reducido || desde == texto) 1f else 0f) }
    LaunchedEffect(texto) {
        // Al reconocer el texto nuevo se guarda ya: si cambia a mitad, sigue desde aquí
        previo = texto
        avance.animateTo(1f, tween(if (desde.isEmpty()) 1100 else 700, easing = LinearEasing))
    }
    BoxWithConstraints(modifier = modifier.clearAndSetSemantics { text = AnnotatedString(texto) }) {
        val densidad = LocalDensity.current
        val natural = remember(texto, estilo, densidad) { medidor.measure(texto, estilo, maxLines = 1, softWrap = false).size.width }
        val ajuste = if (constraints.hasBoundedWidth && natural > constraints.maxWidth) constraints.maxWidth.toFloat() / natural * 0.98f else 1f
        val justo = remember(estilo, ajuste) {
            if (ajuste == 1f) estilo else estilo.copy(fontSize = estilo.fontSize * ajuste, lineHeight = estilo.lineHeight * ajuste)
        }
        val cifras = remember(justo, densidad) { (0..9).map { medidor.measure(it.toString(), justo) } }
        val piezas = remember(texto, justo, densidad) {
            // Posición de cada carácter dentro del texto entero, para respetar el espaciado de la letra
            val entero = medidor.measure(texto, justo, maxLines = 1, softWrap = false)
            texto.mapIndexed { i, c -> Triple(c, entero.getHorizontalPosition(i, true), if (c.isDigit()) null else medidor.measure(c.toString(), justo)) } to entero.size
        }
        val (letras, medida) = piezas
        Canvas(Modifier.size(with(densidad) { medida.width.toDp() }, with(densidad) { medida.height.toDp() })) {
            val alto = size.height
            val p = avance.value
            clipRect(left = -4f, right = size.width + 4f) {
                letras.forEachIndexed { i, (c, x, fija) ->
                    if (fija != null) {
                        drawText(fija, tinta, Offset(x, 0f), alpha = if (desde.isEmpty()) (p * 3f).coerceAtMost(1f) else 1f)
                        return@forEachIndexed
                    }
                    val fin = c.digitToInt()
                    // Los dígitos se emparejan por la derecha: las unidades con las unidades
                    val antes = desde.getOrNull(desde.length - texto.length + i)?.takeIf { it.isDigit() }?.digitToInt() ?: 0
                    val orden = i.toFloat() / letras.size
                    val propio = Frenada.transform(((p - orden * 0.3f) / 0.7f).coerceIn(0f, 1f))
                    val valor = antes + (fin - antes) * propio
                    val base = floor(valor).toInt().coerceIn(0, 9)
                    val resto = valor - base
                    val visible = if (desde.isEmpty()) (propio * 4f).coerceAtMost(1f) else 1f
                    drawText(cifras[base], tinta, Offset(x, -resto * alto), alpha = visible)
                    if (resto > 0.001f && base < 9) drawText(cifras[base + 1], tinta, Offset(x, (1f - resto) * alto), alpha = visible)
                }
            }
        }
    }
}

/** Píldora que se desliza hasta la opción elegida, para los selectores. Devuelve la posición animada (0, 1, 2…). */
@Composable
fun posicionPildora(seleccion: Int): () -> Float {
    val reducido = movimientoReducido()
    val posicion = remember { Animatable(seleccion.toFloat()) }
    LaunchedEffect(seleccion) {
        if (reducido) posicion.snapTo(seleccion.toFloat())
        else posicion.animateTo(seleccion.toFloat(), spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
    }
    return { posicion.value }
}

/** Barra que crece hasta su [parte] (de 0 a 1) al entrar y se desliza cuando cambia. */
@Composable
fun parteAnimada(parte: Float, espera: Int = 0): () -> Float {
    val reducido = movimientoReducido()
    val valor = remember { Animatable(if (reducido) parte else 0f) }
    LaunchedEffect(parte) {
        if (reducido) valor.snapTo(parte) else valor.animateTo(parte, tween(800, espera, Frenada))
    }
    return { valor.value }
}

internal val GROSOR_BARRA: Dp = 14.dp

/**
 * Paso de una pantalla a otra, igual en Android y en iPhone: al entrar en un detalle la pantalla llega de la derecha
 * y al volver se va por donde vino; entre secciones de la barra inferior solo se funde, porque ninguna está «dentro» de otra.
 */
object PasoPantalla {
    private const val DURACION = 340
    private fun deslizar() = tween<IntOffset>(DURACION, easing = Frenada)

    fun entra(avanza: Boolean): EnterTransition =
        slideInHorizontally(deslizar()) { ancho -> if (avanza) ancho / 5 else -ancho / 8 } + fadeIn(tween(DURACION * 2 / 3))

    fun sale(avanza: Boolean): ExitTransition =
        slideOutHorizontally(deslizar()) { ancho -> if (avanza) -ancho / 8 else ancho / 5 } + fadeOut(tween(DURACION / 3))

    fun entraSeccion(): EnterTransition = fadeIn(tween(220, 60)) + scaleIn(tween(DURACION, easing = Frenada), initialScale = 0.98f)

    fun saleSeccion(): ExitTransition = fadeOut(tween(110))
}
