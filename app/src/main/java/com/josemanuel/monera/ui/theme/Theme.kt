package com.josemanuel.monera.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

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

private fun coloresClaros(tema: TemaMonera) = ColoresMoneraClaro.copy(
    botonNaranja = tema.principal.profundo,
    sobreBotonNaranja = Color.White
)

/** Tema elegido en Personalización. Es null en modo oscuro, que no usa temas. */
val LocalTemaMonera = staticCompositionLocalOf<TemaMonera?> { null }

@Composable
fun MoneraTheme(
    darkTheme: Boolean = false,
    tema: TemaMonera = TemaMonera.PREDETERMINADO,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> esquemaClaro(tema)
    }

    CompositionLocalProvider(
        LocalColoresMonera provides if (darkTheme) ColoresMoneraOscuro else coloresClaros(tema),
        LocalTemaMonera provides if (darkTheme) null else tema
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
