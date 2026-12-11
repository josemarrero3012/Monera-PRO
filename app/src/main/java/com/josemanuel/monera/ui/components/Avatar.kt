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

/** Estilos de los avatares de Monera: negro con naranja, naranja con negro, o gris claro (oscuro en modo oscuro). */
enum class EstiloAvatar { NEGRO, NARANJA, NEUTRO }

/**
 * Avatares predeterminados de la app. Cada uno es un dibujo de trazo en una cuadrícula de 48 x 48,
 * escrito como un path de SVG para poder usar los mismos en la web, el escritorio e iOS.
 */
enum class AvatarMonera(val id: String, val etiqueta: String, val estilo: EstiloAvatar, val trazo: String) {
    PULSO("pulso", "Pulso", EstiloAvatar.NEGRO, "M9 26 L15 26 L19 16 L24 32 L29 12 L33 26 L39 26"),
    COHETE("cohete", "Cohete", EstiloAvatar.NARANJA, "M24 9 C30 13 32 21 30 29 L18 29 C16 21 18 13 24 9 Z M18 29 L14 35 L19 33 M30 29 L34 35 L29 33 M24 17 a3 3 0 1 0 0.01 0"),
    TORO("toro", "Toro", EstiloAvatar.NEUTRO, "M11 14 C11 21 15 23 19 23 M37 14 C37 21 33 23 29 23 M18 21 C18 30 20 36 24 36 C28 36 30 30 30 21 Z"),
    DIAMANTE("diamante", "Diamante", EstiloAvatar.NEGRO, "M16 14 L32 14 L38 21 L24 36 L10 21 Z M10 21 L38 21 M20 14 L24 21 L28 14 M24 21 L24 36"),
    RAYO("rayo", "Rayo", EstiloAvatar.NARANJA, "M26 9 L16 26 L24 26 L22 39 L32 22 L24 22 Z"),
    PLANETA("planeta", "Planeta", EstiloAvatar.NEUTRO, "M24 15 a9 9 0 1 0 0.01 0 M9 29 C13 35 37 25 39 17"),
    GRAFICA("grafica", "Gráfica", EstiloAvatar.NEGRO, "M11 34 L19 26 L25 30 L36 16 M30 16 L36 16 L36 22"),
    LUNA("luna", "Luna", EstiloAvatar.NARANJA, "M27 11 a13 13 0 1 0 10 19 a10 10 0 0 1 -10 -19 Z"),
    MONEDA("moneda", "Moneda", EstiloAvatar.NEUTRO, "M24 11 a13 13 0 1 0 0.01 0 M21 17 L21 31 M21 17 L26 17 a3.5 3.5 0 0 1 0 7 L21 24 M21 24 L27 24 a3.5 3.5 0 0 1 0 7 L21 31"),
    CIMA("cima", "Cima", EstiloAvatar.NEGRO, "M9 35 L19 18 L25 27 L29 21 L39 35 Z"),
    LLAVE("llave", "Llave", EstiloAvatar.NARANJA, "M17 17 a6 6 0 1 0 0.01 0 M21 21 L36 36 M31 31 L35 27 M34 34 L37 31");

    companion object {
        fun desdeId(id: String?): AvatarMonera? = entries.find { it.id == id }
    }
}

/** Lo que se ve en el círculo del avatar. */
sealed interface Avatar {
    data object Iniciales : Avatar
    data class Predefinido(val avatar: AvatarMonera) : Avatar
    data class Foto(val bitmap: Bitmap) : Avatar
}

/** Avatar del perfil guardado; si aún no hay perfil, un círculo vacío con las iniciales. */
fun EstadoPerfil.avatar(): Avatar = when (this) {
    is EstadoPerfil.Listo -> when {
        perfil.avatar == Perfil.AVATAR_FOTO && foto != null -> Avatar.Foto(foto)
        else -> AvatarMonera.desdeId(perfil.avatar)?.let { Avatar.Predefinido(it) } ?: Avatar.Iniciales
    }
    else -> Avatar.Iniciales
}

fun EstadoPerfil.iniciales(): String = (this as? EstadoPerfil.Listo)?.perfil?.iniciales.orEmpty()

private val NegroAvatar = Color(0xFF111418)
private val NaranjaAvatar = Color(0xFFFF9A3D)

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
            is Avatar.Predefinido -> DibujoAvatar(avatar.avatar, trazo, Modifier.fillMaxSize().padding(tamano * 0.16f))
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
private fun DibujoAvatar(avatar: AvatarMonera, color: Color, modifier: Modifier) {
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
