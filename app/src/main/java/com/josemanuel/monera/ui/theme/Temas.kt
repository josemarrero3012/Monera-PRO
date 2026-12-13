package com.josemanuel.monera.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Una familia de color claro: tintes para fondos y tarjetas, un brillo, un acento y un tono profundo para botones y textos. */
@Immutable
data class Tono(
    val nombre: String,
    val tinte: Color,
    val tinte2: Color,
    val brillo: Color,
    val acento: Color,
    val profundo: Color
)

object Tonos {
    val Melocoton = Tono("melocotón", Color(0xFFFFF1E8), Color(0xFFFFDDC8), Color(0xFFFFC3A0), Color(0xFFF2763A), Color(0xFF7A300F))
    val Lavanda = Tono("lavanda", Color(0xFFF0EDFF), Color(0xFFDFD9FF), Color(0xFFC6BBFF), Color(0xFF7B68EE), Color(0xFF3A2E8A))
    val Menta = Tono("menta", Color(0xFFE4F6EE), Color(0xFFC4EBDA), Color(0xFF9FDEC4), Color(0xFF2BAE7A), Color(0xFF0F5A3F))
    val Cielo = Tono("cielo", Color(0xFFE8F1FD), Color(0xFFCDE0FA), Color(0xFFA9CBF6), Color(0xFF3C86E8), Color(0xFF123F7D))
    val Amarillo = Tono("amarillo", Color(0xFFFFF6D6), Color(0xFFFFEAA6), Color(0xFFFFDC6E), Color(0xFFE0A800), Color(0xFF6B4E00))
    val Rosa = Tono("rosa", Color(0xFFFFEEF2), Color(0xFFFFD9E2), Color(0xFFFFBFD0), Color(0xFFE5577E), Color(0xFF8A2443))
    val Coral = Tono("coral", Color(0xFFFFEDEA), Color(0xFFFFD5CE), Color(0xFFFFB6A8), Color(0xFFF0654F), Color(0xFF8A2E22))
    val Salvia = Tono("salvia", Color(0xFFEDF3EA), Color(0xFFD6E5D0), Color(0xFFB9D3AF), Color(0xFF6E9A5E), Color(0xFF3B5A2F))
    val Arena = Tono("arena", Color(0xFFF7F0E6), Color(0xFFECDDC6), Color(0xFFDEC6A2), Color(0xFFB88A4A), Color(0xFF6A4A22))
    val Turquesa = Tono("turquesa", Color(0xFFE3F7F7), Color(0xFFC2ECEC), Color(0xFF97DDDD), Color(0xFF22A6A6), Color(0xFF0D5858))
    val Pervinca = Tono("pervinca", Color(0xFFECEFFF), Color(0xFFD5DCFF), Color(0xFFB5C1FF), Color(0xFF5B6EE8), Color(0xFF2B3A8C))
}

private val FondoDuo = Color(0xFFFBFAF8)

/**
 * Temas de la app (solo modo claro). El primer tono viste la cartera y los botones;
 * el segundo, si lo hay, Earn y Amigos. Cada tema tiene su nombre, que es lo que ve el usuario.
 */
enum class TemaMonera(
    val nombre: String,
    val principal: Tono,
    val segundo: Tono? = null,
    val fondo: Color = FondoDuo,
    val linea: Color = Color(0xFFECE9E4)
) {
    MELOCOTON("Melocotón", Tonos.Melocoton, fondo = Color(0xFFFBF8F5), linea = Color(0xFFF1E6DD)),
    LAVANDA("Lavanda", Tonos.Lavanda, fondo = Color(0xFFF8F7FC), linea = Color(0xFFE9E6F4)),
    MENTA("Menta", Tonos.Menta, fondo = Color(0xFFF5FAF8), linea = Color(0xFFE0EEE8)),
    CIELO("Cielo", Tonos.Cielo, fondo = Color(0xFFF5F8FC), linea = Color(0xFFE1E8F2)),
    MANTEQUILLA("Mantequilla", Tonos.Amarillo, fondo = Color(0xFFFDFBF3), linea = Color(0xFFF1ECDA)),
    ATARDECER("Atardecer", Tonos.Melocoton, Tonos.Lavanda),
    BRISA("Brisa", Tonos.Menta, Tonos.Cielo),
    LIMONADA("Limonada", Tonos.Amarillo, Tonos.Menta),
    LILA("Lila", Tonos.Lavanda, Tonos.Rosa),
    ARRECIFE("Arrecife", Tonos.Coral, Tonos.Turquesa),
    OLIVAR("Olivar", Tonos.Salvia, Tonos.Arena),
    CREPUSCULO("Crepúsculo", Tonos.Pervinca, Tonos.Melocoton),
    SORBETE("Sorbete", Tonos.Rosa, Tonos.Menta),
    COSTA("Costa", Tonos.Arena, Tonos.Cielo),
    JARDIN("Jardín", Tonos.Lavanda, Tonos.Menta),
    VERANO("Verano", Tonos.Amarillo, Tonos.Cielo),
    FLAMENCO("Flamenco", Tonos.Coral, Tonos.Lavanda),
    TROPICAL("Tropical", Tonos.Turquesa, Tonos.Amarillo);

    /** El tono de Earn y Amigos: el segundo si lo hay, si no el mismo. */
    val secundario: Tono get() = segundo ?: principal

    val descripcion: String
        get() = segundo?.let { "${principal.nombre} + ${it.nombre}" } ?: "${principal.nombre} · tono único"

    companion object {
        val PREDETERMINADO = MELOCOTON

        fun desdeId(id: String?): TemaMonera = entries.firstOrNull { it.name == id } ?: PREDETERMINADO
    }
}
