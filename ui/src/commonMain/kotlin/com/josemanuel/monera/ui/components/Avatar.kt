package com.josemanuel.monera.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Estilos de los avatares antiguos: negro con naranja, naranja con negro, o gris claro (oscuro en modo oscuro). */
enum class EstiloAvatar { NEGRO, NARANJA, NEUTRO }

/**
 * Avatares antiguos de trazo (cuadrícula de 48 x 48) que no tienen versión nueva. Ya no se ofrecen en el selector,
 * pero los perfiles que los tienen guardados se siguen viendo igual hasta que elijan otro.
 * Los que sí tienen versión nueva (cohete, toro, diamante, rayo, planeta, cima) se muestran con [DibujoAvatar].
 */
enum class AvatarMonera(val id: String, val etiqueta: String, val estilo: EstiloAvatar, val trazo: String) {
    PULSO("pulso", "Pulso", EstiloAvatar.NEGRO, "M9 26 L15 26 L19 16 L24 32 L29 12 L33 26 L39 26"),
    GRAFICA("grafica", "Gráfica", EstiloAvatar.NEGRO, "M11 34 L19 26 L25 30 L36 16 M30 16 L36 16 L36 22"),
    LUNA("luna", "Luna", EstiloAvatar.NARANJA, "M27 11 a13 13 0 1 0 10 19 a10 10 0 0 1 -10 -19 Z"),
    MONEDA("moneda", "Moneda", EstiloAvatar.NEUTRO, "M24 11 a13 13 0 1 0 0.01 0 M21 17 L21 31 M21 17 L26 17 a3.5 3.5 0 0 1 0 7 L21 24 M21 24 L27 24 a3.5 3.5 0 0 1 0 7 L21 31"),
    LLAVE("llave", "Llave", EstiloAvatar.NARANJA, "M17 17 a6 6 0 1 0 0.01 0 M21 21 L36 36 M31 31 L35 27 M34 34 L37 31");

    companion object {
        fun desdeId(id: String?): AvatarMonera? = entries.find { it.id == id }
    }
}

/** Color principal del personaje. La sombra y la luz se calculan a partir de él. */
enum class ColorAvatar(val id: String, val etiqueta: String, val color: Color) {
    NARANJA("naranja", "Naranja", Color(0xFFFF8A2B)),
    AZUL("azul", "Azul", Color(0xFF5B94F5)),
    VERDE("verde", "Verde", Color(0xFF2FB57F)),
    VIOLETA("violeta", "Violeta", Color(0xFF9478F5)),
    ROJO("rojo", "Coral", Color(0xFFF26B5E)),
    GRIS("gris", "Hueso", Color(0xFFF1E4D0));

    val sombra: Color get() = mezclar(color, Color(0xFF17130E), 0.24f)
    val luz: Color get() = mezclar(color, Color.White, 0.42f)

    companion object {
        val PREDETERMINADO = NARANJA
        fun desdeId(id: String?): ColorAvatar = entries.find { it.id == id } ?: PREDETERMINADO
    }
}

/** Fondo del círculo: los colores lisos de los temas y dos oscuros. */
enum class FondoAvatar(val id: String, val etiqueta: String, val color: Color) {
    SOL("sol", "Sol", Color(0xFFFFDC6E)),
    MELOCOTON("melocoton", "Melocotón", Color(0xFFFFC3A0)),
    ROSA("rosa", "Rosa", Color(0xFFFFBFD0)),
    LAVANDA("lavanda", "Lavanda", Color(0xFFC6BBFF)),
    CIELO("cielo", "Cielo", Color(0xFFA9CBF6)),
    MENTA("menta", "Menta", Color(0xFF9FDEC4)),
    MARINO("marino", "Marino", Color(0xFF1B2A4D)),
    CARBON("carbon", "Tinta", Color(0xFF17130E));

    companion object {
        val PREDETERMINADO = SOL

        /** Los fondos que hubo antes, con el más parecido de los de ahora. */
        private val ANTERIORES = mapOf("crema" to SOL, "niebla" to CIELO, "grafito" to CARBON, "ciruela" to MARINO)

        fun desdeId(id: String?): FondoAvatar = entries.find { it.id == id } ?: ANTERIORES[id] ?: PREDETERMINADO
    }
}

/** Mezcla dos colores en sRGB, como en las maquetas, para que la sombra y la luz no cambien de tono. */
private fun mezclar(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t
)

/** Lo que se ve en el círculo del avatar. */
sealed interface Avatar {
    data object Iniciales : Avatar
    /** Avatar antiguo de trazo. */
    data class Predefinido(val avatar: AvatarMonera) : Avatar
    /** Personaje de Monera con el color y el fondo que eligió el usuario. */
    data class Dibujo(
        val dibujo: DibujoAvatar,
        val color: ColorAvatar = ColorAvatar.PREDETERMINADO,
        val fondo: FondoAvatar = FondoAvatar.PREDETERMINADO
    ) : Avatar
    data class Foto(val imagen: ImageBitmap) : Avatar
}

private val NegroAvatar = Color(0xFF111418)
private val NaranjaAvatar = Color(0xFFFF9A3D)

/**
 * Círculo con el avatar: foto, personaje de Monera o iniciales. Con [animado], el personaje parpadea y hace su gesto
 * de vez en cuando: solo en los grandes, porque en una lista distraería.
 */
@Composable
fun CirculoAvatar(
    avatar: Avatar,
    iniciales: String,
    tamano: Dp,
    modifier: Modifier = Modifier,
    animado: Boolean = false
) {
    val esquema = MaterialTheme.colorScheme
    val (fondo, trazo) = when (avatar) {
        is Avatar.Dibujo -> avatar.fondo.color to avatar.color.color
        is Avatar.Predefinido -> when (avatar.avatar.estilo) {
            EstiloAvatar.NEGRO -> NegroAvatar to NaranjaAvatar
            EstiloAvatar.NARANJA -> NaranjaAvatar to NegroAvatar
            EstiloAvatar.NEUTRO -> esquema.surfaceVariant to esquema.onSurface
        }
        else -> esquema.surfaceVariant to esquema.onSurface
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(fondo)
            .border(1.dp, if (avatar is Avatar.Dibujo) esquema.onSurface.copy(alpha = 0.10f) else esquema.outlineVariant, CircleShape)
    ) {
        when (avatar) {
            is Avatar.Foto -> Image(
                bitmap = avatar.imagen,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            is Avatar.Dibujo -> Personaje(avatar, animado, Modifier.fillMaxSize())
            is Avatar.Predefinido -> TrazoAvatar(avatar.avatar, trazo, Modifier.fillMaxSize().padding(tamano * 0.16f))
            Avatar.Iniciales -> Text(
                text = iniciales,
                color = trazo,
                fontWeight = FontWeight.Bold,
                fontSize = (tamano.value * 0.36f).sp
            )
        }
    }
}

@Composable
private fun TrazoAvatar(avatar: AvatarMonera, color: Color, modifier: Modifier) {
    val path = remember(avatar) { PathParser().parsePathString(avatar.trazo).toPath() }
    Canvas(modifier = modifier) {
        // El dibujo ocupa la cuadrícula de 48; se recorta un margen para que respire dentro del círculo
        val escala = size.minDimension / 38f
        scale(escala, pivot = Offset.Zero) {
            translate(left = -5f, top = -5f) {
                drawPath(path, color, style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** El personaje con sus colores. Animado, repite su gesto cada pocos segundos y parpadea entre medias. */
@Composable
private fun Personaje(avatar: Avatar.Dibujo, animado: Boolean, modifier: Modifier) {
    val gesto = remember { Animatable(0f) }
    val ojos = remember { Animatable(1f) }
    if (animado && !movimientoReducido()) {
        // Al elegir otro personaje, el nuevo saluda enseguida con su gesto
        LaunchedEffect(avatar.dibujo) {
            gesto.snapTo(0f)
            delay(250)
            while (true) {
                gesto.animateTo(1f, tween(1500, easing = FastOutSlowInEasing))
                gesto.snapTo(0f)
                delay(4200)
            }
        }
        LaunchedEffect(Unit) {
            while (true) {
                delay(2300)
                ojos.animateTo(0f, tween(80))
                ojos.animateTo(1f, tween(130))
            }
        }
    }
    Canvas(modifier = modifier) {
        scale(size.minDimension / 100f, pivot = Offset.Zero) {
            avatar.dibujo.pintar(
                Pincel(this, avatar.color.color, avatar.color.sombra, avatar.color.luz, gesto.value, ojos.value)
            )
        }
    }
}
