package com.josemanuel.monera.ui.theme

import androidx.compose.foundation.OverscrollFactory
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import com.josemanuel.monera.ui.components.FabricaRebote
import com.josemanuel.monera.ui.recursos.Res
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** iOS no tiene colores dinámicos del sistema: siempre el tema de Monera. */
@Composable
internal actual fun esquemaDinamico(oscuro: Boolean): ColorScheme? = null

@Composable
internal actual fun alPasarseDelBorde(): OverscrollFactory? = FabricaRebote(LocalDensity.current.density)

/** En iOS la fuente se lee una vez del paquete de la app (recursos de Compose). */
@OptIn(ExperimentalResourceApi::class)
actual val Outfit: FontFamily = run {
    val datos = runBlocking { Res.readBytes("font/outfit.ttf") }
    FontFamily(
        PESOS_OUTFIT.map { peso ->
            Font(
                identity = "Outfit-$peso",
                data = datos,
                weight = FontWeight(peso),
                variationSettings = FontVariation.Settings(FontVariation.weight(peso))
            )
        }
    )
}

/** Roboto (fuente variable) desde los recursos de Compose, para que el texto mida lo mismo que en Android. */
@OptIn(ExperimentalResourceApi::class)
actual val FuenteTexto: FontFamily? = run {
    val datos = runBlocking { Res.readBytes("font/roboto.ttf") }
    FontFamily(
        PESOS_TEXTO.map { peso ->
            Font(
                identity = "Roboto-$peso",
                data = datos,
                weight = FontWeight(peso),
                variationSettings = FontVariation.Settings(FontVariation.weight(peso))
            )
        }
    )
}

@OptIn(ExperimentalResourceApi::class)
actual val Anybody: FontFamily = FontFamily(
    Font(identity = "Anybody", data = runBlocking { Res.readBytes("font/anybody.ttf") }, weight = FontWeight.ExtraBold)
)
