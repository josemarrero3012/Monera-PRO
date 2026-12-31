package com.josemanuel.monera.data

/**
 * Cuándo se usó la app por última vez, para poder ver qué ha cambiado «desde tu última visita».
 * Se guarda en el dispositivo, por cuenta. Una visita nueva empieza al volver después de una hora sin usarla.
 */
data class Visitas(val ultima: Long, val anterior: Long? = null) {
    fun conActividad(ahora: Long): Visitas = when {
        ahora <= ultima -> this
        ahora - ultima > PAUSA_MS -> Visitas(ahora, ultima)
        else -> copy(ultima = ahora)
    }

    fun texto(): String = "$ultima,${anterior ?: ""}"

    companion object {
        private const val PAUSA_MS = 60 * 60 * 1000L

        fun leer(texto: String?): Visitas? {
            val partes = texto?.split(",") ?: return null
            return Visitas(partes[0].toLongOrNull() ?: return null, partes.getOrNull(1)?.toLongOrNull())
        }

        fun conActividad(guardadas: Visitas?, ahora: Long): Visitas = guardadas?.conActividad(ahora) ?: Visitas(ahora)
    }
}
