package com.josemanuel.monera.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Outfit: cifras grandes y finas y títulos. Es una fuente variable (en Android 7 se ve con un solo grosor).
 * Cada plataforma la carga a su manera: Android desde sus recursos e iOS desde los de Compose.
 */
expect val Outfit: FontFamily

/**
 * Letra del texto normal. En Android es la del sistema (Roboto): null deja la de siempre.
 * En iOS es Roboto, la misma que en Android, para que los textos midan igual (la del sistema, SF, es más ancha).
 */
expect val FuenteTexto: FontFamily?

/** Grosores de Roboto que usa la app en iOS. */
internal val PESOS_TEXTO = listOf(400, 500, 600, 700)

/** Grosores de Outfit que usa la app. */
internal val PESOS_OUTFIT = listOf(200, 260, 300, 400, 500, 550, 600)

/** Estilos del rediseño (medidas de las maquetas aprobadas). Las cifras usan números tabulares para que no bailen. */
object EstilosMonera {
    /** Patrimonio y cifras destacadas: grandes y finas. */
    val cifra = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight(260),
        fontSize = 42.sp,
        lineHeight = 49.sp,
        letterSpacing = (-1.6).sp,
        fontFeatureSettings = "tnum"
    )

    /** Título de pantalla; [tituloGrande] para Cartera. */
    val titulo = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Medium, fontSize = 25.sp, lineHeight = 29.sp, letterSpacing = (-0.65).sp)
    val tituloGrande = titulo.copy(fontSize = 31.sp, lineHeight = 36.sp)

    /** Título de una sección («Mis activos», «Tu posición»…). */
    val tituloBloque = TextStyle(fontFamily = Outfit, fontWeight = FontWeight(550), fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.35).sp)

    /** Nombre de un activo o de una opción dentro de una fila. */
    val nombre = TextStyle(fontFamily = Outfit, fontWeight = FontWeight(550), fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.15).sp)

    /** Importe a la derecha de una fila. */
    val valor = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.15).sp, fontFeatureSettings = "tnum")

    /** Valor de una fila etiqueta-valor dentro de un panel. */
    val valorPar = valor.copy(fontSize = 15.5.sp, lineHeight = 20.sp)

    /** Texto secundario bajo un nombre (unidades, fecha, símbolo…). */
    val sub = TextStyle(fontFamily = FuenteTexto, fontSize = 12.5.sp, lineHeight = 17.sp)

    /** Etiqueta superior de una tarjeta destacada («Patrimonio total»). */
    val antetitulo = TextStyle(fontFamily = FuenteTexto, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)

    /** Texto de los botones principales. */
    val boton = TextStyle(fontFamily = FuenteTexto, fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
}

val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    displaySmall = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.ExtraLight,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    )
)

/** Pone [FuenteTexto] en los estilos que usan la letra del sistema. */
private fun TextStyle.conFuenteTexto(): TextStyle {
    val fuente = FuenteTexto ?: return this
    return if (fontFamily == null || fontFamily == FontFamily.Default) copy(fontFamily = fuente) else this
}

/** [Typography] con la letra de texto de cada plataforma (la que usa MoneraTheme). */
internal val TipografiaMonera: Typography by lazy {
    with(Typography) {
        copy(
            displayLarge = displayLarge.conFuenteTexto(),
            displayMedium = displayMedium.conFuenteTexto(),
            displaySmall = displaySmall.conFuenteTexto(),
            headlineLarge = headlineLarge.conFuenteTexto(),
            headlineMedium = headlineMedium.conFuenteTexto(),
            headlineSmall = headlineSmall.conFuenteTexto(),
            titleLarge = titleLarge.conFuenteTexto(),
            titleMedium = titleMedium.conFuenteTexto(),
            titleSmall = titleSmall.conFuenteTexto(),
            bodyLarge = bodyLarge.conFuenteTexto(),
            bodyMedium = bodyMedium.conFuenteTexto(),
            bodySmall = bodySmall.conFuenteTexto(),
            labelLarge = labelLarge.conFuenteTexto(),
            labelMedium = labelMedium.conFuenteTexto(),
            labelSmall = labelSmall.conFuenteTexto()
        )
    }
}
