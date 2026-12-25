package com.josemanuel.monera.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import com.josemanuel.monera.ui.theme.TemaMonera

/** De qué color del tema va cada pieza. Los terminados en 2 son del segundo tono (o del único, si solo hay uno). */
private enum class Rol(val color: (TemaMonera) -> Color) {
    TINTE({ it.principal.tinte }),
    BRILLO({ it.principal.brillo }),
    ACENTO({ it.principal.acento }),
    PROFUNDO({ it.principal.profundo }),
    TINTE_2({ it.secundario.tinte }),
    ACENTO_2({ it.secundario.acento }),
    PROFUNDO_2({ it.secundario.profundo }),
    BLANCO({ Color(0xFFFFFDF8) })
}

/** Una pieza del dibujo en una cuadrícula de 100 x 100. Con [grosor] es una línea; sin él, una figura rellena. */
private class Pieza(val rol: Rol, val trazado: String, val grosor: Float = 0f)

/**
 * El icono de un tema: un dibujo de lo que nombra (un melocotón, un faro, una palmera…) con los colores del propio tema.
 * Es decorativo: el nombre del tema siempre va escrito al lado.
 */
@Composable
fun IconoTema(tema: TemaMonera, modifier: Modifier = Modifier) {
    val piezas = remember(tema) { dibujoDe(tema).map { it to PathParser().parsePathString(it.trazado).toPath() } }
    Canvas(modifier) {
        scale(size.minDimension / 100f, Offset.Zero) {
            piezas.forEach { (pieza, trazado) ->
                val estilo = if (pieza.grosor > 0f) Stroke(pieza.grosor, cap = StrokeCap.Round, join = StrokeJoin.Round) else Fill
                drawPath(trazado, pieza.rol.color(tema), style = estilo)
            }
        }
    }
}

// La web usa los mismos dibujos (web/public/js/iconos.js)
private fun dibujoDe(tema: TemaMonera): List<Pieza> = when (tema) {
    TemaMonera.MELOCOTON -> listOf(
        Pieza(Rol.PROFUNDO, "M53 24C60 8 76 6 88 12C82 27 66 32 53 24z"),
        Pieza(Rol.ACENTO, "M50 32C38 20 10 26 10 56C10 80 33 93 50 93C67 93 90 80 90 56C90 26 62 20 50 32z"),
        Pieza(Rol.PROFUNDO, "M50 33C40 46 40 64 51 77", 5f),
        Pieza(Rol.PROFUNDO, "M50 33C49 25 50 18 46 12", 5f),
        Pieza(Rol.TINTE, "M23 56C23 47 27 41 33 39", 6f)
    )
    TemaMonera.LAVANDA -> listOf(
        Pieza(Rol.PROFUNDO, "M50 95V26", 5f),
        Pieza(Rol.PROFUNDO, "M50 92C38.1 95.5 23.4 87 20.6 75C32.4 71.5 47.1 80 50 92zM50 92C52.9 80 67.6 71.5 79.4 75C76.6 87 61.9 95.5 50 92z"),
        Pieza(Rol.ACENTO, "M50 74C40.1 78.7 29.3 72.4 28.3 61.5C38.3 56.8 49.1 63.1 50 74zM50 74C50.9 63.1 61.7 56.8 71.7 61.5C70.7 72.4 59.9 78.7 50 74zM50 58C40.1 62.7 29.3 56.4 28.3 45.5C38.3 40.8 49.1 47.1 50 58zM50 58C50.9 47.1 61.7 40.8 71.7 45.5C70.7 56.4 59.9 62.7 50 58zM50 42C40.1 46.7 29.3 40.4 28.3 29.5C38.3 24.8 49.1 31.1 50 42zM50 42C50.9 31.1 61.7 24.8 71.7 29.5C70.7 40.4 59.9 46.7 50 42zM50 26C40.1 30.7 29.3 24.4 28.3 13.5C38.3 8.8 49.1 15.1 50 26zM50 26C50.9 15.1 61.7 8.8 71.7 13.5C70.7 24.4 59.9 30.7 50 26zM50 24C41 18.5 41 7.5 50 2C59 7.5 59 18.5 50 24z")
    )
    TemaMonera.MENTA -> listOf(
        Pieza(Rol.PROFUNDO, "M50 92C29.6 103.8 7.5 92.1 5.9 68.5C26.3 56.7 48.4 68.5 50 92zM50 92C51.6 68.5 73.7 56.7 94.1 68.5C92.5 92.1 70.4 103.8 50 92z"),
        Pieza(Rol.ACENTO, "M50 92C12 70.5 12 27.5 50 6C88 27.5 88 70.5 50 92z"),
        Pieza(Rol.TINTE, "M50 80V28M50 46L38 36M50 46L62 36M50 64L34 52M50 64L66 52", 4f)
    )
    TemaMonera.CIELO -> listOf(
        Pieza(Rol.ACENTO, "M48 60a14 14 0 0 1 2 -28a19 19 0 0 1 36 -2a15 15 0 0 1 -2 30z"),
        Pieza(Rol.BLANCO, "M24 84a18 18 0 0 1 -1 -36a24 24 0 0 1 45 -5a21 21 0 0 1 2 41z"),
        Pieza(Rol.BRILLO, "M27 50a19 19 0 0 1 15 -14", 5f)
    )
    TemaMonera.MANTEQUILLA -> listOf(
        Pieza(Rol.BLANCO, "M8 83H92", 8f),
        Pieza(Rol.ACENTO, "M36 50H70V79H36z"),
        Pieza(Rol.TINTE, "M36 50L52 32H88L70 50z"),
        Pieza(Rol.PROFUNDO, "M70 50L88 32V60L70 79z"),
        Pieza(Rol.ACENTO, "M12 50H21V79H12z"),
        Pieza(Rol.TINTE, "M12 50L28 32H37L21 50z"),
        Pieza(Rol.PROFUNDO, "M21 50L37 32V60L21 79z")
    )
    TemaMonera.ATARDECER -> listOf(
        Pieza(Rol.ACENTO, "M21 58a29 29 0 0 1 58 0z"),
        Pieza(Rol.ACENTO, "M50 9V18M15 23L22 30M85 23L78 30M4 55H11M89 55H96", 6f),
        Pieza(Rol.ACENTO_2, "M8 69H92M22 82H78M36 95H64", 7f)
    )
    TemaMonera.BRISA -> listOf(
        Pieza(Rol.ACENTO, "M8 42H60a15 15 0 1 0 -15 -15", 8f),
        Pieza(Rol.PROFUNDO, "M8 58H78a14 14 0 1 1 -14 14", 8f),
        Pieza(Rol.ACENTO_2, "M8 74H40a10 10 0 1 1 -10 10", 8f)
    )
    TemaMonera.LIMONADA -> listOf(
        Pieza(Rol.BLANCO, "M20 26H74L67 94H27z"),
        Pieza(Rol.ACENTO, "M22.500 44H71.500L67 94H27z"),
        Pieza(Rol.ACENTO_2, "M42 82L54 8H68", 6f),
        Pieza(Rol.PROFUNDO, "M57 30a18 18 0 1 0 36 0a18 18 0 1 0 -36 0z"),
        Pieza(Rol.TINTE, "M61 30a14 14 0 1 0 28 0a14 14 0 1 0 -28 0z"),
        Pieza(Rol.ACENTO, "M75 18V42M64.600 24L85.400 36M64.600 36L85.400 24", 3.5f),
        Pieza(Rol.TINTE, "M31 58H45V72H31zM49 72H61V84H49z")
    )
    TemaMonera.LILA -> listOf(
        Pieza(Rol.PROFUNDO, "M50 96V62", 5f),
        Pieza(Rol.PROFUNDO, "M50 92C38.5 97.7 24 90.9 21 78.5C32.5 72.8 47 79.6 50 92zM50 92C53 79.6 67.5 72.8 79 78.5C76 90.9 61.5 97.7 50 92z"),
        Pieza(Rol.ACENTO, "M41.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM49.5 20a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM41.5 28a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM33.5 20a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0z"),
        Pieza(Rol.TINTE, "M46 20a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z"),
        Pieza(Rol.ACENTO_2, "M20.5 32a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM28.5 40a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM20.5 48a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM12.5 40a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0z"),
        Pieza(Rol.TINTE, "M25 40a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z"),
        Pieza(Rol.ACENTO_2, "M62.5 32a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM70.5 40a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM62.5 48a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM54.5 40a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0z"),
        Pieza(Rol.TINTE, "M67 40a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z"),
        Pieza(Rol.ACENTO, "M41.5 46a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM49.5 54a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM41.5 62a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM33.5 54a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0z"),
        Pieza(Rol.TINTE, "M46 54a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z")
    )
    TemaMonera.ARRECIFE -> listOf(
        Pieza(Rol.ACENTO, "M50 88V16M50 74L28 56V30M50 62L72 46V20M28 48L14 38M72 38L86 30", 9f),
        Pieza(Rol.ACENTO_2, "M6 94C16 80 34 78 50 82C66 78 84 80 94 94z"),
        Pieza(Rol.ACENTO_2, "M10 18a6 6 0 1 0 12 0a6 6 0 1 0 -12 0zM83 58a5 5 0 1 0 10 0a5 5 0 1 0 -10 0zM30 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z")
    )
    TemaMonera.OLIVAR -> listOf(
        Pieza(Rol.PROFUNDO, "M12 90C38 78 62 54 76 26", 5f),
        Pieza(Rol.ACENTO, "M30 81C18.3 83.8 5.2 74.6 3.8 62.6C15.5 59.9 28.6 69 30 81zM47 67C34.7 70.3 19.1 61.3 15.8 49C28.1 45.7 43.7 54.7 47 67zM62 50C50.1 53.5 35.4 45 32.6 33C44.4 29.5 59.1 38 62 50zM76 28C69.8 20.1 72.9 8.5 82.2 4.8C88.4 12.7 85.3 24.3 76 28zM66 43C70 32 84.1 26.8 94.2 32.7C90.2 43.8 76.1 48.9 66 43z"),
        Pieza(Rol.PROFUNDO_2, "M39 83a11 11 0 1 0 22 0a11 11 0 1 0 -22 0zM63 68a11 11 0 1 0 22 0a11 11 0 1 0 -22 0z"),
        Pieza(Rol.TINTE_2, "M46 79a6 6 0 0 1 4 -3M70 64a6 6 0 0 1 4 -3", 3f)
    )
    TemaMonera.CREPUSCULO -> listOf(
        Pieza(Rol.TINTE, "M66 6a27 27 0 1 0 25 38a22 22 0 1 1 -25 -38z"),
        Pieza(Rol.ACENTO_2, "M18 22a4 4 0 1 0 8 0a4 4 0 1 0 -8 0zM35 10a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"),
        Pieza(Rol.ACENTO, "M30 94L64 48L98 94z"),
        Pieza(Rol.PROFUNDO, "M2 94L36 38L70 94z"),
        Pieza(Rol.ACENTO_2, "M36 38L48 58L40 54L34 62L25 56z")
    )
    TemaMonera.SORBETE -> listOf(
        Pieza(Rol.ACENTO_2, "M32 24a18 18 0 1 0 36 0a18 18 0 1 0 -36 0z"),
        Pieza(Rol.ACENTO, "M15 42a19 19 0 1 0 38 0a19 19 0 1 0 -38 0z"),
        Pieza(Rol.BLANCO, "M47 42a19 19 0 1 0 38 0a19 19 0 1 0 -38 0z"),
        Pieza(Rol.PROFUNDO, "M14 48H86C84 68 70 78 50 78C30 78 16 68 14 48z"),
        Pieza(Rol.PROFUNDO, "M50 76V92M32 94H68", 7f)
    )
    TemaMonera.COSTA -> listOf(
        Pieza(Rol.TINTE, "M58 26L96 14V42zM42 26L4 14V42z"),
        Pieza(Rol.BLANCO, "M39 38H61L68 84H32z"),
        Pieza(Rol.PROFUNDO_2, "M37.200 50H62.800L64.600 62H35.400zM33.500 74H66.500L68 84H32z"),
        Pieza(Rol.PROFUNDO, "M40 20H60V38H40z"),
        Pieza(Rol.TINTE, "M45 24H55V34H45z"),
        Pieza(Rol.PROFUNDO_2, "M34 21L50 6L66 21z"),
        Pieza(Rol.ACENTO, "M10 94C22 78 78 78 90 94z")
    )
    TemaMonera.JARDIN -> listOf(
        Pieza(Rol.PROFUNDO_2, "M50 58V95", 6f),
        Pieza(Rol.ACENTO_2, "M50 95C33.7 95.7 18.2 80.2 18.9 63.9C35.2 63.2 50.7 78.7 50 95zM50 95C49.3 78.7 64.8 63.2 81.1 63.9C81.8 80.2 66.3 95.7 50 95z"),
        Pieza(Rol.PROFUNDO, "M28 16C40 20 48 28 50 40C52 28 60 20 72 16C78 44 70 62 50 62C30 62 22 44 28 16z"),
        Pieza(Rol.ACENTO, "M50 8C64 24 66 50 50 62C34 50 36 24 50 8z")
    )
    TemaMonera.VERANO -> listOf(
        Pieza(Rol.ACENTO, "M29 44a21 21 0 1 0 42 0a21 21 0 1 0 -42 0z"),
        Pieza(Rol.ACENTO, "M50 5V13M19 15L26 22M81 15L74 22M8 46H17M83 46H92", 7f),
        Pieza(Rol.ACENTO_2, "M8 84C17 75 26 75 36 84C46 93 54 93 64 84C74 75 83 75 92 84", 8f)
    )
    TemaMonera.FLAMENCO -> listOf(
        Pieza(Rol.PROFUNDO, "M54 70V95H64M66 70V82L58 86", 4f),
        Pieza(Rol.ACENTO, "M34 54C14 42 44 32 38 16C35 6 21 8 21 20", 9f),
        Pieza(Rol.ACENTO, "M28 54C30 42 46 38 62 43C74 47 84 48 94 42C92 62 76 74 58 74C40 74 27 66 28 54z"),
        Pieza(Rol.ACENTO_2, "M48 54C58 48 72 54 82 52C76 64 56 68 48 54z"),
        Pieza(Rol.PROFUNDO, "M16.500 18L25.500 20C25 27 23 32 18 35C15 30 15 24 16.500 18z")
    )
    TemaMonera.TROPICAL -> listOf(
        Pieza(Rol.ACENTO_2, "M61 24a15 15 0 1 0 30 0a15 15 0 1 0 -30 0z"),
        Pieza(Rol.PROFUNDO, "M44 90C44 70 46 58 52 42", 7f),
        Pieza(Rol.ACENTO_2, "M12 95C22 80 74 80 84 95z"),
        Pieza(Rol.ACENTO, "M52 42C44 26 26 20 10 30C26 30 38 36 52 42zM52 42C46 26 40 12 24 8C40 18 40 32 52 42zM52 42C52 26 60 12 78 10C64 18 60 30 52 42zM52 42C62 28 80 24 94 36C78 32 66 38 52 42zM52 42C36 42 24 48 18 62C30 50 42 48 52 42zM52 42C68 44 80 50 84 66C74 54 62 50 52 42z", 4f),
        Pieza(Rol.PROFUNDO, "M52 42C44 26 26 20 10 30C26 30 38 36 52 42zM52 42C52 26 60 12 78 10C64 18 60 30 52 42z"),
        Pieza(Rol.ACENTO, "M52 42C46 26 40 12 24 8C40 18 40 32 52 42zM52 42C62 28 80 24 94 36C78 32 66 38 52 42zM52 42C36 42 24 48 18 62C30 50 42 48 52 42zM52 42C68 44 80 50 84 66C74 54 62 50 52 42z"),
        Pieza(Rol.PROFUNDO, "M42 46a5 5 0 1 0 10 0a5 5 0 1 0 -10 0zM51 47a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z")
    )
}
