package com.josemanuel.monera.data.contacto

enum class TipoMensaje(val etiqueta: String) {
    STAKING("Añadir un staking"),
    SUGERENCIA("Sugerencia"),
    PROBLEMA("Problema")
}

/** Mensaje de un usuario al desarrollador. La respuesta la escribe el desarrollador desde la consola de Firebase. */
data class MensajeContacto(
    val id: String,
    val tipo: TipoMensaje,
    val plataforma: String?,
    val texto: String,
    val fecha: Long,
    val respuesta: String? = null
)
