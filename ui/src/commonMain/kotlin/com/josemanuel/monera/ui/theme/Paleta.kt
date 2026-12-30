package com.josemanuel.monera.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Los colores planos con los que se viste la app, los mismos que la web de presentación:
 * dos bloques lisos por tema ([campo] y [suelo]), tinta casi negra encima y dos colores con significado fijo,
 * [puesto] (el dinero que pones) y [ganado] (lo que has ganado, siempre naranja).
 */
@Immutable
data class Paleta(
    /** Bloque principal: patrimonio, detalle de una cripto, acceso. */
    val campo: Color,
    /** Bloque secundario: Earn, amigos, resumen. */
    val suelo: Color,
    /** Texto y dibujos sobre [campo], [suelo] y el fondo. */
    val tinta: Color,
    /** El dinero puesto: el segundo tono del tema, o el principal si el segundo se parece al naranja. */
    val puesto: Color,
    /** Lo ganado: el naranja de Monera en todos los temas. */
    val ganado: Color,
    /** Botón principal. */
    val boton: Color,
    val sobreBoton: Color,
    val oscura: Boolean
)

private val Tinta = Color(0xFF17130E)
private val Noche = FondoOscuro
private val NaranjaGanado = Color(0xFFF58A24)

/** Tonos cuyo acento se confunde con el naranja de lo ganado: se quedan cerca del brillo. */
private val TONOS_CALIDOS = setOf(Tonos.Melocoton, Tonos.Amarillo, Tonos.Coral, Tonos.Arena)

internal fun paletaDe(tema: TemaMonera, oscura: Boolean): Paleta {
    val a = tema.principal
    val b = tema.secundario
    val puesto = when {
        // Un segundo tono melocotón o arena se confunde con el naranja de lo ganado (Crepúsculo): lo puesto va en el principal
        (b == Tonos.Melocoton || b == Tonos.Arena) && a !in TONOS_CALIDOS -> lerp(a.brillo, a.acento, 0.62f)
        b == a && b == Tonos.Melocoton && oscura -> lerp(b.brillo, Color.White, 0.4f)
        b !in TONOS_CALIDOS -> lerp(b.brillo, b.acento, 0.62f)
        // Un solo tono cálido: el brillo ya es el color del bloque y ahí no se vería
        b == a && !oscura -> lerp(b.brillo, b.profundo, 0.5f)
        else -> lerp(b.brillo, b.acento, 0.12f)
    }
    return if (oscura) Paleta(
        campo = lerp(Noche, a.profundo, 0.62f),
        suelo = lerp(Noche, b.profundo, 0.42f),
        tinta = TextoSobreFondoOscuro,
        puesto = puesto,
        ganado = NaranjaGanado,
        boton = a.brillo,
        sobreBoton = Tinta,
        oscura = true
    ) else Paleta(
        campo = a.brillo,
        suelo = if (tema.segundo != null) b.brillo else a.tinte2,
        tinta = Tinta,
        puesto = puesto,
        ganado = NaranjaGanado,
        boton = Tinta,
        sobreBoton = Color.White,
        oscura = false
    )
}

val LocalPaleta = staticCompositionLocalOf { paletaDe(TemaMonera.PREDETERMINADO, oscura = false) }

val paleta: Paleta
    @Composable
    @ReadOnlyComposable
    get() = LocalPaleta.current

/**
 * Contenido sobre un bloque de color: los textos pasan a tinta y el verde y el rojo se oscurecen
 * lo justo para leerse bien sobre cualquiera de los temas.
 */
@Composable
fun SobreBloque(contenido: @Composable () -> Unit) {
    val p = paleta
    val esquema = MaterialTheme.colorScheme.copy(
        primary = p.tinta,
        secondary = p.tinta,
        onSurface = p.tinta,
        onBackground = p.tinta,
        onSurfaceVariant = p.tinta.copy(alpha = 0.74f),
        outlineVariant = p.tinta.copy(alpha = 0.14f)
    )
    val colores = if (p.oscura) coloresMonera
    else coloresMonera.copy(ganancia = Color(0xFF0A4F35), perdida = Color(0xFF8C1D1A))
    CompositionLocalProvider(LocalColoresMonera provides colores) {
        MaterialTheme(colorScheme = esquema, typography = MaterialTheme.typography) {
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides p.tinta, content = contenido)
        }
    }
}
