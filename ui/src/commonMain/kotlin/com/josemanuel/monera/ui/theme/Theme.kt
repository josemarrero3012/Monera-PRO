package com.josemanuel.monera.ui.theme

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = NaranjaPrimarioOscuro,
    onPrimary = SobreNaranjaPrimarioOscuro,
    primaryContainer = NaranjaContenedorOscuro,
    onPrimaryContainer = SobreNaranjaContenedorOscuro,
    secondary = MarronSecundarioOscuro,
    onSecondary = SobreMarronSecundarioOscuro,
    secondaryContainer = MarronContenedorOscuro,
    onSecondaryContainer = SobreMarronContenedorOscuro,
    tertiary = OlivaTerciarioOscuro,
    onTertiary = SobreOlivaTerciarioOscuro,
    tertiaryContainer = OlivaContenedorOscuro,
    onTertiaryContainer = SobreOlivaContenedorOscuro,
    error = RojoErrorOscuro,
    onError = SobreRojoErrorOscuro,
    errorContainer = RojoErrorContenedorOscuro,
    onErrorContainer = SobreRojoErrorContenedorOscuro,
    background = FondoOscuro,
    onBackground = TextoSobreFondoOscuro,
    surface = FondoOscuro,
    onSurface = TextoSobreFondoOscuro,
    surfaceVariant = SuperficieVarianteOscuro,
    onSurfaceVariant = TextoSobreSuperficieVarianteOscuro,
    outline = BordeOscuro,
    outlineVariant = BordeVarianteOscuro,
    surfaceContainerLowest = FondoOscuro,
    surfaceContainerLow = SuperficieBajaOscuro,
    surfaceContainer = BarraOscuro,
    surfaceContainerHigh = TarjetaAltaOscuro,
    surfaceContainerHighest = TarjetaOscuro,
    inverseSurface = TextoSobreFondoOscuro,
    inverseOnSurface = TarjetaOscuro,
    inversePrimary = NaranjaPrimario
)

private val LightColorScheme = lightColorScheme(
    primary = NaranjaPrimarioClaro,
    onPrimary = SobreNaranjaPrimario,
    primaryContainer = NaranjaContenedorClaro,
    onPrimaryContainer = SobreNaranjaContenedorClaro,
    secondary = MarronSecundario,
    onSecondary = SobreMarronSecundario,
    secondaryContainer = MarronContenedor,
    onSecondaryContainer = SobreMarronContenedor,
    tertiary = OlivaTerciario,
    onTertiary = SobreOlivaTerciario,
    tertiaryContainer = OlivaContenedor,
    onTertiaryContainer = SobreOlivaContenedor,
    error = RojoError,
    onError = SobreRojoError,
    errorContainer = RojoErrorContenedor,
    onErrorContainer = SobreRojoErrorContenedor,
    background = FondoClaro,
    onBackground = TextoSobreFondoClaro,
    surface = FondoClaro,
    onSurface = TextoSobreFondoClaro,
    surfaceVariant = SuperficieVarianteClaro,
    onSurfaceVariant = TextoSobreSuperficieVarianteClaro,
    outline = BordeClaro,
    outlineVariant = BordeVarianteClaro,
    surfaceContainerLowest = FondoClaro,
    surfaceContainerLow = SuperficieBajaClaro,
    surfaceContainer = SuperficieClaro,
    surfaceContainerHigh = SuperficieAltaClaro,
    surfaceContainerHighest = SuperficieMasAltaClaro,
    surfaceTint = Color.Transparent,
    inverseSurface = TextoSobreFondoClaro,
    inverseOnSurface = FondoClaro,
    inversePrimary = NaranjaPrimarioOscuro
)

/**
 * Colores propios de Monera que no existen en Material 3 (ganancia/pérdida y compra/venta).
 * Cambian según el modo claro u oscuro para mantener el contraste.
 */
@Immutable
data class ColoresMonera(
    val ganancia: Color,
    val perdida: Color,
    val compra: Color,
    val venta: Color,
    val fondoCompra: Color,
    val fondoVenta: Color,
    val botonNaranja: Color,
    val sobreBotonNaranja: Color
)

private val ColoresMoneraOscuro = ColoresMonera(
    ganancia = VerdeGanancia,
    perdida = RojoPerdida,
    compra = ColorCompra,
    venta = ColorVenta,
    fondoCompra = FondoCompra,
    fondoVenta = FondoVenta,
    botonNaranja = NaranjaPrimarioOscuro,
    sobreBotonNaranja = SobreNaranjaPrimarioOscuro
)

private val ColoresMoneraClaro = ColoresMonera(
    ganancia = VerdeGananciaClaro,
    perdida = RojoPerdidaClaro,
    compra = ColorCompraClaro,
    venta = ColorVentaClaro,
    fondoCompra = FondoCompraClaro,
    fondoVenta = FondoVentaClaro,
    botonNaranja = NaranjaBotonClaro,
    sobreBotonNaranja = SobreNaranjaBotonClaro
)

val LocalColoresMonera = staticCompositionLocalOf { ColoresMoneraClaro }

val coloresMonera: ColoresMonera
    @Composable
    @ReadOnlyComposable
    get() = LocalColoresMonera.current

/** Esquema claro de un tema: el tono profundo hace de color principal (botones, textos de marca) y los tintes, de contenedores. */
fun esquemaClaro(tema: TemaMonera) = LightColorScheme.copy(
    primary = tema.principal.profundo,
    onPrimary = Color.White,
    primaryContainer = tema.principal.tinte,
    onPrimaryContainer = tema.principal.profundo,
    secondary = tema.secundario.profundo,
    onSecondary = Color.White,
    secondaryContainer = tema.secundario.tinte,
    onSecondaryContainer = tema.secundario.profundo,
    background = tema.fondo,
    surface = tema.fondo,
    outlineVariant = tema.linea,
    inversePrimary = tema.principal.tinte2
)

/** Esquema oscuro de un tema: los fondos son siempre los mismos y el brillo del tema hace de color principal. */
fun esquemaOscuro(tema: TemaMonera): ColorScheme {
    val p = paletaDe(tema, oscura = true)
    return DarkColorScheme.copy(
        primary = tema.principal.brillo,
        onPrimary = p.sobreBoton,
        primaryContainer = p.campo,
        onPrimaryContainer = tema.principal.tinte,
        secondary = tema.secundario.brillo,
        onSecondary = p.sobreBoton,
        secondaryContainer = p.suelo,
        onSecondaryContainer = tema.secundario.tinte,
        inversePrimary = tema.principal.profundo
    )
}

private fun coloresOscuros(tema: TemaMonera) = ColoresMoneraOscuro.copy(
    botonNaranja = tema.principal.brillo,
    sobreBotonNaranja = paletaDe(tema, oscura = true).sobreBoton
)

private fun coloresClaros(tema: TemaMonera) = ColoresMoneraClaro.copy(
    botonNaranja = tema.principal.profundo,
    sobreBotonNaranja = Color.White
)

/** Colores del fondo de pantalla del sistema (Android 12+). null donde no existen, como en iPhone. */
@Composable
internal expect fun esquemaDinamico(oscuro: Boolean): ColorScheme?

/** Qué hace una lista al seguir tirando de ella en el borde. En iPhone, un rebote con tope; en el resto, lo del sistema. */
@Composable
internal expect fun alPasarseDelBorde(): OverscrollFactory?

/** Tema elegido en Personalización. Es null en modo oscuro: sus colores están en [paleta], que sirve para los dos modos. */
val LocalTemaMonera = staticCompositionLocalOf<TemaMonera?> { null }

@Composable
fun MoneraTheme(
    darkTheme: Boolean = false,
    tema: TemaMonera = TemaMonera.PREDETERMINADO,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val dinamico = if (dynamicColor) esquemaDinamico(darkTheme) else null
    val colorScheme = when {
        dinamico != null -> dinamico

        darkTheme -> esquemaOscuro(tema)
        else -> esquemaClaro(tema)
    }

    CompositionLocalProvider(
        LocalColoresMonera provides if (darkTheme) coloresOscuros(tema) else coloresClaros(tema),
        LocalPaleta provides paletaDe(tema, darkTheme),
        LocalTemaMonera provides if (darkTheme) null else tema,
        LocalOverscrollFactory provides alPasarseDelBorde()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TipografiaMonera,
            content = content
        )
    }
}
