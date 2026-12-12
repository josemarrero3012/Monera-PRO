package com.josemanuel.monera.ui.components

import android.graphics.Bitmap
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.EstadoPerfil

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

/** Color principal del dibujo. La sombra y la luz se calculan a partir de él. */
enum class ColorAvatar(val id: String, val etiqueta: String, val color: Color) {
    NARANJA("naranja", "Naranja", Color(0xFFFF8A1F)),
    AZUL("azul", "Azul", Color(0xFF4B8DF8)),
    VERDE("verde", "Verde", Color(0xFF22A861)),
    VIOLETA("violeta", "Violeta", Color(0xFF9A6BF8)),
    ROJO("rojo", "Rojo", Color(0xFFF05252)),
    GRIS("gris", "Gris", Color(0xFF8E98A8));

    val sombra: Color get() = mezclar(color, Color.Black, 0.28f)
    val luz: Color get() = mezclar(color, Color.White, 0.45f)

    companion object {
        val PREDETERMINADO = NARANJA
        fun desdeId(id: String?): ColorAvatar = entries.find { it.id == id } ?: PREDETERMINADO
    }
}

/** Fondo del círculo. En los claros el dibujo lleva un contorno oscuro para que los blancos no se pierdan. */
enum class FondoAvatar(val id: String, val etiqueta: String, val color: Color, val claro: Boolean) {
    CREMA("crema", "Crema", Color(0xFFFFF1E2), true),
    NIEBLA("niebla", "Niebla", Color(0xFFECEEF2), true),
    CIELO("cielo", "Cielo", Color(0xFFE3EDFC), true),
    MENTA("menta", "Menta", Color(0xFFE2F4E9), true),
    CARBON("carbon", "Carbón", Color(0xFF111418), false),
    GRAFITO("grafito", "Grafito", Color(0xFF2A2E35), false),
    MARINO("marino", "Marino", Color(0xFF15233F), false),
    CIRUELA("ciruela", "Ciruela", Color(0xFF2B1F3B), false);

    companion object {
        val PREDETERMINADO = CARBON
        fun desdeId(id: String?): FondoAvatar = entries.find { it.id == id } ?: PREDETERMINADO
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
    /** Dibujo de Monera con el color y el fondo que eligió el usuario. */
    data class Dibujo(
        val dibujo: DibujoAvatar,
        val color: ColorAvatar = ColorAvatar.PREDETERMINADO,
        val fondo: FondoAvatar = FondoAvatar.PREDETERMINADO
    ) : Avatar
    data class Foto(val bitmap: Bitmap) : Avatar
}

/** Avatar de un perfil: su foto (si se ha cargado), su dibujo con sus colores, un avatar antiguo o sus iniciales. */
fun Perfil.aAvatar(foto: Bitmap?): Avatar = when {
    avatar == Perfil.AVATAR_FOTO && foto != null -> Avatar.Foto(foto)
    else -> DibujoAvatar.desdeId(avatar)?.let {
        Avatar.Dibujo(it, ColorAvatar.desdeId(avatarColor), FondoAvatar.desdeId(avatarFondo))
    } ?: AvatarMonera.desdeId(avatar)?.let { Avatar.Predefinido(it) } ?: Avatar.Iniciales
}

/** Avatar del perfil guardado; si aún no hay perfil, un círculo vacío con las iniciales. */
fun EstadoPerfil.avatar(): Avatar = when (this) {
    is EstadoPerfil.Listo -> perfil.aAvatar(foto)
    else -> Avatar.Iniciales
}

fun EstadoPerfil.iniciales(): String = (this as? EstadoPerfil.Listo)?.perfil?.iniciales.orEmpty()

private val NegroAvatar = Color(0xFF111418)
private val NaranjaAvatar = Color(0xFFFF9A3D)
private val TintaAvatar = Color(0xFF111418)

/** Círculo con el avatar: foto, dibujo de Monera o iniciales. */
@Composable
fun CirculoAvatar(
    avatar: Avatar,
    iniciales: String,
    tamano: Dp,
    modifier: Modifier = Modifier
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
            .border(1.dp, esquema.outlineVariant, CircleShape)
    ) {
        when (avatar) {
            is Avatar.Foto -> Image(
                bitmap = remember(avatar.bitmap) { avatar.bitmap.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            is Avatar.Dibujo -> CapasAvatar(avatar, Modifier.fillMaxSize())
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

/** Paths ya leídos de cada dibujo, para no volver a interpretarlos en cada recomposición. */
private class PathsDibujo(capas: CapasDibujo) {
    val contorno = leer(capas.contorno)
    val base = leer(capas.base)
    val sombra = leer(capas.sombra)
    val luz = leer(capas.luz)
    val blanco = leer(capas.blanco)
    val tinta = leer(capas.tinta)

    private fun leer(d: String): Path? =
        if (d.isEmpty()) null else PathParser().parsePathString(d).toPath().apply { fillType = PathFillType.EvenOdd }
}

private val pathsDibujos = HashMap<DibujoAvatar, PathsDibujo>()

private fun pathsDe(dibujo: DibujoAvatar): PathsDibujo = pathsDibujos.getOrPut(dibujo) { PathsDibujo(dibujo.capas) }

/** Pinta las capas del dibujo sobre el círculo (cuadrícula de 100 x 100). Solo cambia el color principal y sus tonos. */
@Composable
private fun CapasAvatar(avatar: Avatar.Dibujo, modifier: Modifier) {
    val paths = remember(avatar.dibujo) { pathsDe(avatar.dibujo) }
    Canvas(modifier = modifier) {
        scale(size.minDimension / 100f, pivot = Offset.Zero) {
            if (avatar.fondo.claro) paths.contorno?.let { drawPath(it, TintaAvatar) }
            paths.base?.let { drawPath(it, avatar.color.color) }
            paths.sombra?.let { drawPath(it, avatar.color.sombra) }
            paths.luz?.let { drawPath(it, avatar.color.luz) }
            paths.blanco?.let { drawPath(it, Color.White) }
            paths.tinta?.let { drawPath(it, TintaAvatar) }
        }
    }
}
