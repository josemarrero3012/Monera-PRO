@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalEncodingApi::class)

package com.josemanuel.monera.app

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.suspendCancellableCoroutine

/** En un móvil, el propio navegador ofrece también la cámara al elegir una imagen. */
internal actual fun origenesFoto(): List<OrigenFoto> = listOf(OrigenFoto.GALERIA)

internal actual suspend fun elegirFoto(origen: OrigenFoto, alElegir: () -> Unit): ByteArray? {
    val base64 = suspendCancellableCoroutine<String?> { espera ->
        pedirImagen(
            LADO_FOTO, PESO_MAXIMO_FOTO,
            alElegir = alElegir,
            alAcabar = { if (espera.isActive) espera.resume(it) },
            alFallar = { if (espera.isActive) espera.resumeWithException(IllegalArgumentException("No es una imagen que se pueda leer")) }
        )
    }
    return base64?.let { Base64.decode(it) }
}

/** Todo ocurre en el navegador: recorta la imagen al centro, la endereza y la pasa a JPEG (sin sus datos ocultos). */
private fun pedirImagen(lado: Int, maximo: Int, alElegir: () -> Unit, alAcabar: (String?) -> Unit, alFallar: () -> Unit) {
    js(
        """{
        const campo = document.createElement('input');
        campo.type = 'file';
        campo.accept = 'image/*';
        campo.style.display = 'none';
        document.body.appendChild(campo);
        campo.addEventListener('cancel', () => { campo.remove(); alAcabar(null); });
        campo.addEventListener('change', async () => {
            const fichero = campo.files[0];
            campo.remove();
            if (!fichero) { alAcabar(null); return; }
            alElegir();
            try {
                const imagen = await createImageBitmap(fichero, { imageOrientation: 'from-image' });
                const corte = Math.min(imagen.width, imagen.height);
                const lienzo = document.createElement('canvas');
                lienzo.width = lienzo.height = lado;
                const c = lienzo.getContext('2d');
                c.fillStyle = '#fff';
                c.fillRect(0, 0, lado, lado);
                c.imageSmoothingQuality = 'high';
                c.drawImage(imagen, (imagen.width - corte) / 2, (imagen.height - corte) / 2, corte, corte, 0, 0, lado, lado);
                imagen.close();
                for (const calidad of [0.85, 0.7, 0.5]) {
                    const datos = lienzo.toDataURL('image/jpeg', calidad).split(',')[1];
                    if (datos.length * 0.75 <= maximo) { alAcabar(datos); return; }
                }
                alFallar();
            } catch (e) { alFallar(); }
        });
        campo.click();
    }"""
    )
}
