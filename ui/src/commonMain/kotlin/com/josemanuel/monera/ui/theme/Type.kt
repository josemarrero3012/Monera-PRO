package com.josemanuel.monera.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Outfit: nombres e importes de las filas. Es una fuente variable (en Android 7 se ve con un solo grosor).
 * Cada plataforma la carga a su manera: Android desde sus recursos e iOS desde los de Compose.
 */
expect val Outfit: FontFamily

/**
 * Anybody (ancho 75, grosor 800): titulares y cifras grandes, la misma letra que los titulares de la web.
 * Lleva solo un corte (licencia OFL, en docs/licencias).
 */
expect val Anybody: FontFamily

/**
 * Letra del texto normal. En Android es la del sistema (Roboto): null deja la de siempre.
 * En iOS es Roboto, la misma que en Android, para que los textos midan igual (la del sistema, SF, es más ancha).
 */
expect val FuenteTexto: FontFamily?

/** Grosores de Roboto que usa la app en iOS. */
internal val PESOS_TEXTO = listOf(400, 500, 600, 700)

/** Grosores de Outfit que usa la app. */
internal val PESOS_OUTFIT = listOf(200, 260, 300, 400, 500, 550, 600)

/**
 * Estilos de la app, con solo siete tamaños: 50, 34, 26, 20, 16, 14 y 13.
 * Las cifras usan números tabulares para que no bailen.
 */
object EstilosMonera {
    /** Patrimonio y cifras destacadas: el elemento más grande de cada pantalla. */
    val cifra = TextStyle(
        fontFamily = Anybody,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 50.sp,
        lineHeight = 54.sp,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = "tnum"
    )

    /** Título de pantalla; [tituloGrande] para las secciones de la barra inferior. */
    val titulo = TextStyle(fontFamily = Anybody, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-0.02).em)
    val tituloGrande = titulo.copy(fontSize = 34.sp, lineHeight = 38.sp)

    /** Título de una sección («Mis activos», «Tu posición»…). */
    val tituloBloque = titulo.copy(fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = (-0.01).em)

    /** Cifra mediana: los datos de un mosaico o de una fila protagonista. */
    val cifraMedia = cifra.copy(fontSize = 26.sp, lineHeight = 30.sp)

    /** Nombre de un activo o de una opción dentro de una fila. */
    val nombre = TextStyle(fontFamily = Outfit, fontWeight = FontWeight(550), fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.15).sp)

    /** Importe a la derecha de una fila. */
    val valor = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.15).sp, fontFeatureSettings = "tnum")

    /** Valor de una fila etiqueta-valor dentro de un panel. */
    val valorPar = valor

    /** Texto secundario bajo un nombre (unidades, fecha, símbolo…). */
    val sub = TextStyle(fontFamily = FuenteTexto, fontSize = 13.sp, lineHeight = 17.sp)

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
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp)
)

/** Pone [FuenteTexto] en los estilos que usan la letra del sistema. */
private fun TextStyle.conFuenteTexto(): TextStyle {
    val fuente = FuenteTexto ?: return this
    return if (fontFamily == null || fontFamily == FontFamily.Default || fontFamily == FontFamily.SansSerif) copy(fontFamily = fuente) else this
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
