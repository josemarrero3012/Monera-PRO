package com.josemanuel.monera.data.amigos

import androidx.compose.ui.graphics.ImageBitmap
import com.josemanuel.monera.data.Perfil

// Los modelos sin imágenes están en :shared (ModelosAmigos.kt); estos llevan la foto ya decodificada,
// así sirven igual en Android y en el iPhone.

data class Amigo(
    val uid: String,
    val perfil: Perfil?,
    val foto: ImageBitmap? = null,
    val desde: Long? = null,
    val estadisticas: EstadisticasAmigo? = null
) {
    val nombre: String get() = perfil?.nombreCompleto?.ifBlank { null } ?: perfil?.usuario?.let { "@$it" } ?: "Amigo"
    val nombreCorto: String get() = perfil?.nombre?.ifBlank { null } ?: nombre
}

data class Solicitud(val uid: String, val perfil: Perfil?, val foto: ImageBitmap? = null)

enum class Relacion { NINGUNA, AMIGO, ENVIADA, RECIBIDA, TU }

data class UsuarioEncontrado(val uid: String, val perfil: Perfil, val foto: ImageBitmap?, val relacion: Relacion)
