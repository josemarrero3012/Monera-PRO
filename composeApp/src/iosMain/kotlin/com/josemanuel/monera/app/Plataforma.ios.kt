@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.josemanuel.monera.app

import com.josemanuel.monera.ui.components.DatosCampoNativo
import androidx.compose.ui.Modifier
import platform.UIKit.popoverPresentationController
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.Foundation.writeToFile
import platform.Foundation.create
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSURL
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSString
import platform.Foundation.NSFileManager
import platform.CoreGraphics.CGRectMake
import kotlinx.cinterop.useContents
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.BetaInteropApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos

@Composable
actual fun AtrasDelSistema(profundidad: Int, onIrA: (Int) -> Boolean) = Unit

@Composable
actual fun AparienciaDelSistema(oscuro: Boolean?) = LaunchedEffect(oscuro) {
    val estilo = when (oscuro) {
        true -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        false -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
        null -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
    }
    fun ventanas() = UIApplication.sharedApplication.connectedScenes.flatMap { (it as? UIWindowScene)?.windows.orEmpty() }.filterIsInstance<UIWindow>()
    // Al arrancar, la primera pantalla se compone antes de que la ventana esté puesta
    while (ventanas().isEmpty()) withFrameNanos { }
    ventanas().forEach { it.overrideUserInterfaceStyle = estilo }
}

internal actual fun vigilarEscriturasPendientes() = Unit

internal actual fun enlacePideRegistro(): Boolean = false

internal actual fun guardarFichero(nombre: String, contenido: String): Boolean {
    val ruta = NSTemporaryDirectory() + nombre
    val escrito = NSString.create(string = contenido).writeToFile(ruta, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    val pantalla = pantallaVisible()
    if (!escrito || pantalla == null) return false
    val hoja = UIActivityViewController(activityItems = listOf(NSURL.fileURLWithPath(ruta)), applicationActivities = null)
    // En un iPad la hoja sale de un punto de la pantalla y sin él la app se cierra
    hoja.popoverPresentationController?.let { salida ->
        salida.sourceView = pantalla.view
        salida.sourceRect = pantalla.view.bounds.useContents { CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
    }
    // Al acabar, el fichero con las operaciones no se queda en el iPhone
    hoja.completionWithItemsHandler = { _, _, _, _ -> NSFileManager.defaultManager.removeItemAtPath(ruta, error = null) }
    pantalla.presentViewController(hoja, animated = true, completion = null)
    return true
}

internal actual fun campoNativo(): (@Composable (DatosCampoNativo, Modifier) -> Unit)? = null
