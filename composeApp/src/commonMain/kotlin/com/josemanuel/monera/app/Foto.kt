package com.josemanuel.monera.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.screens.BotonFoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal enum class OrigenFoto { CAMARA, GALERIA }

/** De dónde se puede sacar una foto en este dispositivo. */
internal expect fun origenesFoto(): List<OrigenFoto>

/**
 * Abre la cámara o la galería y devuelve la foto cuadrada, derecha y ligera ([LADO_FOTO] píxeles, en JPEG); null si se
 * cierra sin elegir. [alElegir] avisa de que ya hay foto y se está preparando. Falla si no se puede leer.
 */
internal expect suspend fun elegirFoto(origen: OrigenFoto, alElegir: () -> Unit): ByteArray?

/** Lado de la foto guardada, como en Android: suficiente para el círculo más grande de la app. */
internal const val LADO_FOTO = 384

/** Las reglas de Firestore no admiten fotos de 100 KB o más. */
internal const val PESO_MAXIMO_FOTO = 95 * 1024

/** «Hacer foto» y «Elegir foto» del iPhone y de la web. */
@Composable
internal fun BotonesFotoApp(preparando: () -> Unit, lista: (ByteArray?, ImageBitmap?) -> Unit) {
    val alcance = rememberCoroutineScope()
    val origenes = remember { origenesFoto() }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        origenes.forEach { origen ->
            val camara = origen == OrigenFoto.CAMARA
            BotonFoto(
                texto = if (camara) "Hacer foto" else "Elegir foto",
                icono = rememberVectorPainter(if (camara) IconosMonera.Camara else IconosMonera.Imagen),
                modifier = Modifier.weight(1f)
            ) {
                alcance.launch {
                    val jpeg = try {
                        elegirFoto(origen, preparando) ?: return@launch
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        lista(null, null)
                        return@launch
                    }
                    lista(jpeg, jpeg.aImagen())
                }
            }
        }
    }
}
