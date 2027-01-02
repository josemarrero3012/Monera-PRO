package com.josemanuel.monera.ui.theme

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import com.josemanuel.monera.ui.recursos.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** El navegador no tiene colores dinámicos del sistema: siempre el tema de Monera. */
@Composable
internal actual fun esquemaDinamico(oscuro: Boolean): ColorScheme? = null

@Composable
internal actual fun alPasarseDelBorde(): OverscrollFactory? = LocalOverscrollFactory.current

private var datosOutfit: ByteArray? = null
private var datosRoboto: ByteArray? = null
private var datosAnybody: ByteArray? = null

/**
 * Descarga las fuentes. En el navegador no se puede esperar a una descarga a mitad de un cálculo, así que hay que
 * llamarla antes de pintar nada: [Outfit] y [FuenteTexto] se crean con lo que haya traído.
 */
@OptIn(ExperimentalResourceApi::class)
suspend fun cargarFuentes() {
    datosOutfit = Res.readBytes("font/outfit.ttf")
    datosRoboto = Res.readBytes("font/roboto.ttf")
    datosAnybody = Res.readBytes("font/anybody.ttf")
}

private fun familia(nombre: String, datos: ByteArray?, pesos: List<Int>): FontFamily {
    val bytes = checkNotNull(datos) { "Falta llamar a cargarFuentes()" }
    return FontFamily(
        pesos.map { peso ->
            Font(
                identity = "$nombre-$peso",
                data = bytes,
                weight = FontWeight(peso),
                variationSettings = FontVariation.Settings(FontVariation.weight(peso))
            )
        }
    )
}

actual val Outfit: FontFamily by lazy { familia("Outfit", datosOutfit, PESOS_OUTFIT) }

/** Roboto, para que el texto mida lo mismo que en Android. */
actual val FuenteTexto: FontFamily? by lazy { familia("Roboto", datosRoboto, PESOS_TEXTO) }

actual val Anybody: FontFamily by lazy {
    val bytes = checkNotNull(datosAnybody) { "Falta llamar a cargarFuentes()" }
    FontFamily(Font(identity = "Anybody", data = bytes, weight = FontWeight.ExtraBold))
}
