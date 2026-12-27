@file:OptIn(ExperimentalForeignApi::class)

package com.josemanuel.monera.app

import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerEditedImage
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UIModalPresentationFullScreen
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.posix.memcpy

internal actual fun origenesFoto(): List<OrigenFoto> = OrigenFoto.entries.filter {
    UIImagePickerController.isSourceTypeAvailable(it.tipo)
}

private val OrigenFoto.tipo: UIImagePickerControllerSourceType
    get() = when (this) {
        OrigenFoto.CAMARA -> UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        OrigenFoto.GALERIA -> UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
    }

/** La ventana del sistema solo guarda una referencia débil a quien la atiende: se retiene mientras está abierta. */
private var atendiendo: AtencionFoto? = null

/**
 * La ventana del propio iPhone, que también deja mover y ampliar la foto dentro del cuadrado. Con la galería iOS no
 * pide permiso, porque la app solo recibe la foto elegida.
 */
internal actual suspend fun elegirFoto(origen: OrigenFoto, alElegir: () -> Unit): ByteArray? {
    val imagen = try {
        suspendCancellableCoroutine<UIImage?> { espera ->
            val ventana = UIImagePickerController()
            val atencion = AtencionFoto { if (espera.isActive) espera.resume(it) }
            atendiendo = atencion
            ventana.sourceType = origen.tipo
            ventana.allowsEditing = true
            ventana.delegate = atencion
            // A pantalla completa solo se cierra con sus botones, y siempre avisa
            ventana.modalPresentationStyle = UIModalPresentationFullScreen
            espera.invokeOnCancellation { ventana.dismissViewControllerAnimated(true, null) }
            pantallaVisible()?.presentViewController(ventana, animated = true, completion = null)
                ?: error("No hay ninguna pantalla donde abrir las fotos")
        }
    } finally {
        atendiendo = null
    } ?: return null
    alElegir()
    return imagen.aJpegCuadrado()
}

internal fun pantallaVisible(): UIViewController? {
    var pantalla = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (true) pantalla = pantalla?.presentedViewController ?: return pantalla
}

private class AtencionFoto(private val alCerrar: (UIImage?) -> Unit) :
    NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {

    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        val elegida = didFinishPickingMediaWithInfo[UIImagePickerControllerEditedImage]
            ?: didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage]
        picker.dismissViewControllerAnimated(true) { alCerrar(elegida as? UIImage) }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true) { alCerrar(null) }
    }
}

/** Recorta al centro y reduce. Al dibujarla, UIKit la endereza y se pierden los datos de la foto (lugar, fecha…). */
private fun UIImage.aJpegCuadrado(): ByteArray {
    val lado = LADO_FOTO.toDouble()
    val (ancho, alto) = size.useContents { width to height }
    val escala = lado / minOf(ancho, alto)
    UIGraphicsBeginImageContextWithOptions(CGSizeMake(lado, lado), true, 1.0)
    drawInRect(CGRectMake((lado - ancho * escala) / 2, (lado - alto * escala) / 2, ancho * escala, alto * escala))
    val cuadrada = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    return listOf(0.85, 0.7, 0.5).firstNotNullOf { calidad ->
        cuadrada?.let { UIImageJPEGRepresentation(it, calidad) }?.aBytes()?.takeIf { it.size <= PESO_MAXIMO_FOTO }
    }
}

private fun NSData.aBytes(): ByteArray {
    val salida = ByteArray(length.toInt())
    if (salida.isNotEmpty()) salida.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return salida
}
