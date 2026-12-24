package com.josemanuel.monera.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Los personajes de Monera. Forman una familia: figuras planas y redondeadas, un solo color con su sombra y su luz,
 * y los mismos ojos en todos. Se dibujan con código en una cuadrícula de 100 x 100 (el círculo entero), así que se ven
 * nítidos en cualquier tamaño y cada uno puede tener su gesto. El [id] es el que se guarda en el perfil: no cambiarlo.
 */
enum class DibujoAvatar(val id: String, val etiqueta: String, internal val pintar: Pincel.() -> Unit) {
    ZORRO("zorro", "Zorro", Pincel::zorro),
    PERRO("perro", "Perro", Pincel::perro),
    BUHO("buho", "Búho", Pincel::buho),
    TORO("toro", "Toro", Pincel::toro),
    COHETE("cohete", "Cohete", Pincel::cohete),
    RAYO("rayo", "Rayo", Pincel::rayo),
    PLANETA("planeta", "Planeta", Pincel::planeta),
    DIAMANTE("diamante", "Diamante", Pincel::diamante),
    ESCUDO("escudo", "Escudo", Pincel::escudo),
    ESLABONES("eslabones", "Eslabones", Pincel::eslabones),
    OLA("ola", "Ola", Pincel::ola),
    CIMA("cima", "Cima", Pincel::cima);

    companion object {
        fun desdeId(id: String?): DibujoAvatar? = entries.find { it.id == id }
    }
}

private val Tinta = Color(0xFF17130E)
private val Blanco = Color(0xFFFFFDF8)
private val Lengua = Color(0xFFFF7D7D)
private val Ambar = Color(0xFFFFC53D)

/** Las formas fijas se leen una sola vez. */
private val formas = HashMap<String, Path>()
private fun forma(d: String): Path = formas.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/**
 * Con qué se dibuja un personaje: sus colores y en qué momento del movimiento está.
 * [gesto] va de 0 a 1 mientras dura su gesto (0 y 1 son la postura quieta) y [ojos] es lo abiertos que están.
 */
internal class Pincel(
    private val lienzo: DrawScope,
    private val base: Color,
    private val sombra: Color,
    private val luz: Color,
    private val gesto: Float,
    private val ojos: Float
) {
    /** Sube y vuelve una vez a lo largo del gesto. */
    private val ida = sin(gesto * PI).toFloat()
    /** Va y viene [veces] veces, y se apaga al final. */
    private fun vaiven(veces: Int) = sin(gesto * 2 * PI * veces).toFloat() * (1f - gesto)

    private fun figura(d: String, color: Color, redondeo: Float = 0f) {
        val f = forma(d)
        lienzo.drawPath(f, color, style = Fill)
        // Las esquinas se redondean con un trazo del mismo color
        if (redondeo > 0f) lienzo.drawPath(f, color, style = Stroke(redondeo, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    private fun trazo(d: String, color: Color, grosor: Float) =
        lienzo.drawPath(forma(d), color, style = Stroke(grosor, cap = StrokeCap.Round, join = StrokeJoin.Round))
    private fun circulo(x: Float, y: Float, r: Float, color: Color) = lienzo.drawCircle(color, r, Offset(x, y))
    private fun ovalo(x: Float, y: Float, rx: Float, ry: Float, color: Color) =
        lienzo.drawOval(color, Offset(x - rx, y - ry), Size(rx * 2, ry * 2))
    private fun girado(grados: Float, x: Float, y: Float, dibujo: () -> Unit) = lienzo.rotate(grados, Offset(x, y)) { dibujo() }
    private fun movido(x: Float, y: Float, dibujo: () -> Unit) = lienzo.translate(x, y) { dibujo() }
    private fun dentroDe(d: String, dibujo: () -> Unit) = lienzo.clipPath(forma(d)) { dibujo() }

    /** Los ojos de la familia: dos píldoras de tinta que parpadean. */
    private fun ojos(y: Float, separacion: Float, x: Float = 50f, ancho: Float = 7.6f, alto: Float = 11.5f) {
        val h = (alto * ojos).coerceAtLeast(2.4f)
        for (lado in listOf(-1f, 1f)) lienzo.drawRoundRect(
            Tinta, Offset(x + lado * separacion / 2 - ancho / 2, y - h / 2), Size(ancho, h), CornerRadius(ancho / 2)
        )
    }

    fun zorro() = girado(vaiven(1) * 4f, 50f, 90f) {
        for (lado in listOf(1f, -1f)) lienzo.scale(lado, 1f, Offset(50f, 50f)) {
            girado(-vaiven(3) * 9f, 30f, 40f) {
                figura("M19 16 L43 32 L20 50 Z", base, 7f)
                figura("M24 25 L35 33 L24 42 Z", sombra, 3f)
            }
        }
        val cara = "M16 45 C20 31 34 27 50 27 C66 27 80 31 84 45 C88 62 66 90 50 90 C34 90 12 62 16 45 Z"
        figura(cara, base)
        dentroDe(cara) {
            figura("M8 52 C30 50 44 62 50 76 C56 62 70 50 92 52 L92 100 L8 100 Z", Blanco)
        }
        ojos(54f, 31f)
        ovalo(50f, 82f, 7f, 5f, Tinta)
    }

    fun perro() {
        val saca = 5f + ida * 7f
        lienzo.drawRoundRect(Lengua, Offset(45f, 74f), Size(10f, 8f + saca), CornerRadius(5f))
        figura("M50 20 C70 20 78 34 78 52 C78 70 66 82 50 82 C34 82 22 70 22 52 C22 34 30 20 50 20 Z", base)
        figura("M50 20 C58 20 64 22 68 26 C76 38 74 56 62 56 C52 56 50 38 50 20 Z", luz)
        ovalo(50f, 68f, 20f, 14f, Blanco)
        for (lado in listOf(1f, -1f)) lienzo.scale(lado, 1f, Offset(50f, 50f)) {
            girado(ida * 13f + vaiven(2) * 5f, 30f, 25f) {
                figura("M31 23 C18 22 9 36 10 53 C11 65 22 68 26 57 C29 48 34 38 31 23 Z", sombra)
            }
        }
        ojos(46f, 25f)
        ovalo(50f, 61f, 7.5f, 5.5f, Tinta)
    }

    fun buho() = girado(ida * 9f, 50f, 84f) {
        figura("M20 14 C32 22 40 22 50 22 C60 22 68 22 80 14 C86 30 84 44 84 62 L84 108 L16 108 L16 62 C16 44 14 30 20 14 Z", base)
        figura("M16 62 C28 68 32 86 28 108 L16 108 Z", sombra)
        figura("M84 62 C72 68 68 86 72 108 L84 108 Z", sombra)
        for (x in listOf(33.5f, 66.5f)) circulo(x, 46f, 17.5f, Blanco)
        ojos(46f, 31f, x = 50f + vaiven(1) * 5f, ancho = 10f, alto = 14f)
        figura("M44 58 L56 58 L50 68 Z", Ambar, 4f)
        for ((x, y) in listOf(42f to 82f, 58f to 82f, 50f to 91f)) trazo("M${x - 4} $y Q$x ${y + 5} ${x + 4} $y", luz, 3f)
    }

    fun toro() = girado(vaiven(2) * 6f, 50f, 60f) {
        trazo("M28 35 C17 34 15 26 19 18", Blanco, 9f)
        trazo("M72 35 C83 34 85 26 81 18", Blanco, 9f)
        for (lado in listOf(1f, -1f)) lienzo.scale(lado, 1f, Offset(50f, 50f)) {
            girado(ida * 14f, 26f, 44f) { figura("M27 40 C16 38 9 43 8 50 C16 55 24 53 29 48 Z", sombra) }
        }
        figura("M50 24 C68 24 76 30 76 44 C76 58 72 88 50 88 C28 88 24 58 24 44 C24 30 32 24 50 24 Z", base)
        figura("M40 24 C42 34 58 34 60 24 C56 21 44 21 40 24 Z", sombra, 3f)
        ovalo(50f, 74f, 25f, 15.5f, luz)
        ojos(48f, 28f)
        ovalo(41f, 71f, 3.2f, 4f, Tinta)
        ovalo(59f, 71f, 3.2f, 4f, Tinta)
        girado(vaiven(2) * -22f, 50f, 78f) { trazo("M44 78 C42 90 58 90 56 78", Ambar, 4.4f) }
    }

    fun cohete() = girado(24f, 50f, 50f) {
        movido(vaiven(4) * 1.2f, -ida * 7f) {
            val fuego = 12f + ida * 12f
            lienzo.scale(1f, fuego / 12f, Offset(50f, 74f)) {
                figura("M38 72 C38 84 46 88 50 96 C54 88 62 84 62 72 Z", Ambar)
                figura("M44 72 C44 80 48 82 50 87 C52 82 56 80 56 72 Z", Blanco)
            }
            figura("M32 48 C20 54 17 64 19 76 C25 70 31 69 38 70 Z", sombra)
            figura("M68 48 C80 54 83 64 81 76 C75 70 69 69 62 70 Z", sombra)
            val casco = "M50 5 C70 20 75 46 66 74 L34 74 C25 46 30 20 50 5 Z"
            figura(casco, base)
            dentroDe(casco) { figura("M20 0 L80 0 L80 23 C64 28 36 28 20 23 Z", luz) }
            circulo(50f, 47f, 16.5f, Blanco)
            ojos(47f, 14f, ancho = 6.4f, alto = 10f)
        }
    }

    fun rayo() {
        val salto = ida * -5f
        movido(vaiven(5) * 2.2f, salto) {
            figura("M60 11 L24 53 L44 53 L37 88 L77 43 L55 43 Z", base, 13f)
            figura("M60 11 L24 53 L34 53 L60 20 Z", luz, 4f)
            ojos(49f, 16f, x = 51f, ancho = 6.6f, alto = 10.5f)
        }
        // Chispas que solo asoman durante el gesto
        val chispa = ida
        if (chispa > 0.05f) for ((x, y, r) in listOf(Triple(20f, 28f, 3.6f), Triple(82f, 66f, 4.2f), Triple(78f, 20f, 2.8f)))
            circulo(x, y, r * chispa, luz)
    }

    fun planeta() {
        val vuelta = gesto * 2 * PI.toFloat()
        girado(-18f, 50f, 50f) {
            val lx = 50f - cos(vuelta) * 44f
            val ly = 50f + sin(vuelta) * 13f
            val lunaDelante = sin(vuelta) >= 0f
            lienzo.drawArc(sombra, 180f, 180f, false, Offset(7f, 37f), Size(86f, 26f), style = Stroke(7f))
            if (!lunaDelante) circulo(lx, ly, 6.5f, Blanco)
            circulo(50f, 50f, 30f, base)
            lienzo.clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(50f, 50f), 30f)) }) {
                ovalo(44f, 24f, 34f, 12f, luz)
                ovalo(58f, 80f, 30f, 11f, sombra)
            }
            lienzo.drawArc(luz, 0f, 180f, false, Offset(7f, 37f), Size(86f, 26f), style = Stroke(7f, cap = StrokeCap.Round))
            if (lunaDelante) circulo(lx, ly, 6.5f, Blanco)
        }
        ojos(45f, 21f)
    }

    fun diamante() {
        val gema = "M30 24 L70 24 L88 45 L50 84 L12 45 Z"
        figura(gema, base, 10f)
        dentroDe(gema) {
            figura("M50 24 L70 24 L92 45 L50 88 L68 45 Z", sombra)
            figura("M30 20 L70 20 L66 38 L34 38 Z", luz)
            // Un destello cruza la gema
            if (gesto > 0f && gesto < 1f) movido(-60f + gesto * 160f, 0f) { figura("M0 0 L14 0 L-10 100 L-24 100 Z", Blanco.copy(alpha = 0.75f)) }
        }
        ojos(52f, 22f)
        val brillo = 0.7f + ida * 0.35f
        lienzo.scale(brillo, Offset(83f, 21f)) {
            girado(gesto * 90f, 83f, 21f) { figura("M83 10 Q84 20 94 21 Q84 22 83 32 Q82 22 72 21 Q82 20 83 10 Z", Blanco) }
        }
    }

    fun escudo() = lienzo.scale(1f + ida * 0.06f, Offset(50f, 52f)) {
        val placa = "M50 12 C60 20 72 23 84 23 C86 54 76 78 50 91 C24 78 14 54 16 23 C28 23 40 20 50 12 Z"
        figura(placa, base, 3f)
        dentroDe(placa) {
            figura("M50 0 L100 0 L100 100 L50 100 Z", sombra)
            if (gesto > 0f && gesto < 1f) movido(-50f + gesto * 160f, 0f) { figura("M0 0 L16 0 L-8 100 L-24 100 Z", luz.copy(alpha = 0.8f)) }
            figura("M0 38 L100 38 L100 66 L0 66 Z", Blanco)
        }
        ojos(52f, 26f, x = 50f + vaiven(1) * 5f)
    }

    fun eslabones() {
        val tira = ida * 4.5f
        val y = 50f
        val izquierda = 33f - tira
        val derecha = 67f + tira
        circulo(izquierda, y, 21f, Blanco)
        circulo(derecha, y, 21f, Blanco)
        lienzo.drawCircle(sombra, 21f, Offset(derecha, y), style = Stroke(10f))
        lienzo.drawCircle(base, 21f, Offset(izquierda, y), style = Stroke(10f))
        // El derecho pasa por delante abajo: así se ven enganchados
        lienzo.drawArc(sombra, 100f, 70f, false, Offset(derecha - 21f, y - 21f), Size(42f, 42f), style = Stroke(10f))
        ojos(y, derecha - izquierda + 2f, ancho = 8.6f, alto = 13f)
    }

    fun ola() {
        circulo(76f, 24f - ida * 3f, 8f, Ambar)
        movido(vaiven(1) * 4f, -ida * 3f) {
            figura("M-20 66 C-6 34 22 14 48 20 C66 24 74 38 68 50 C64 58 52 56 53 48 C48 60 58 72 78 70 C94 68 104 62 120 60 L120 120 L-20 120 Z", base)
            trazo("M12 41 C24 26 44 19 58 28 C68 35 69 45 65 50", Blanco, 7f)
            ojos(59f, 18f, x = 31f)
        }
        movido(-gesto * 40f, 0f) {
            figura("M-20 82 q10 -9 20 0 t20 0 t20 0 t20 0 t20 0 t20 0 t20 0 t20 0 L160 120 L-20 120 Z", luz)
        }
    }

    fun cima() {
        circulo(74f, 34f - ida * 9f, 11f, Ambar)
        figura("M72 46 L108 104 L36 104 Z", sombra, 8f)
        val monte = "M43 22 L92 104 L-6 104 Z"
        figura(monte, base, 8f)
        figura("M43 22 L59 49 L51 45 L43 53 L35 45 L27 49 Z", Blanco, 8f)
        ojos(70f, 22f, x = 43f)
        // Una nube pasa por delante de la montaña
        movido(gesto * 130f, 0f) {
            ovalo(-34f, 88f, 13f, 7f, Blanco)
            ovalo(-24f, 84f, 10f, 8f, Blanco)
        }
    }
}
