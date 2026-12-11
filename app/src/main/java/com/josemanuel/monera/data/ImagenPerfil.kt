package com.josemanuel.monera.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import kotlin.math.min

/** Prepara una foto de la galería o la cámara para usarla de avatar: cuadrada, derecha y ligera. */
object ImagenPerfil {

    /** Lado en píxeles de la foto guardada. Suficiente para el círculo más grande de la app. */
    private const val LADO = 384
    private const val CALIDAD_JPEG = 85

    /** Devuelve el JPEG recortado al centro, o null si no se ha podido leer la imagen. */
    fun preparar(context: Context, uri: Uri): ByteArray? = try {
        val resolver = context.contentResolver
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        val ladoOriginal = min(limites.outWidth, limites.outHeight)
        if (ladoOriginal <= 0) {
            null
        } else {
            // Se lee ya reducida para no cargar en memoria una foto de 12 megapíxeles
            var reduccion = 1
            while (ladoOriginal / (reduccion * 2) >= LADO) reduccion *= 2
            val opciones = BitmapFactory.Options().apply { inSampleSize = reduccion }
            val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
            val giro = resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
            bitmap?.let { recortar(it, giro) }
        }
    } catch (e: Exception) {
        null
    }

    private fun recortar(bitmap: Bitmap, giro: Int): ByteArray {
        val lado = min(bitmap.width, bitmap.height)
        val escala = min(1f, LADO.toFloat() / lado)
        val matriz = Matrix().apply {
            postScale(escala, escala)
            postRotate(giro.toFloat())
        }
        val cuadrada = Bitmap.createBitmap(
            bitmap, (bitmap.width - lado) / 2, (bitmap.height - lado) / 2, lado, lado, matriz, true
        )
        return ByteArrayOutputStream().use { salida ->
            cuadrada.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida)
            salida.toByteArray()
        }
    }
}
