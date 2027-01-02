package com.josemanuel.monera.ui.theme

import android.os.Build
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.josemanuel.monera.ui.R

@Composable
internal actual fun esquemaDinamico(oscuro: Boolean): ColorScheme? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val contexto = LocalContext.current
        if (oscuro) dynamicDarkColorScheme(contexto) else dynamicLightColorScheme(contexto)
    } else {
        null
    }

@Composable
internal actual fun alPasarseDelBorde(): OverscrollFactory? = LocalOverscrollFactory.current

actual val Outfit: FontFamily = FontFamily(
    PESOS_OUTFIT.map { peso ->
        Font(
            R.font.outfit,
            weight = FontWeight(peso),
            variationSettings = FontVariation.Settings(FontVariation.weight(peso))
        )
    }
)

/** Android ya usa Roboto como letra del sistema. */
actual val FuenteTexto: FontFamily? = null

actual val Anybody: FontFamily = FontFamily(Font(R.font.anybody, weight = FontWeight.ExtraBold))
