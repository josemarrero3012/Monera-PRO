package com.josemanuel.monera.data

/**
 * Perfil del usuario. La parte pública (nombre, usuario y avatar) está en usuarios/{uid}, que puede leer
 * cualquier cuenta con sesión para buscarte por tu usuario; moneda, experiencia y objetivo son privados y
 * van en usuarios/{uid}/privado/perfil, que solo lee su dueño.
 * [avatar] es el id de un avatar de Monera, [AVATAR_FOTO] si subió una foto, o null para usar sus iniciales.
 * [avatarColor] y [avatarFondo] son el color del dibujo y el del círculo (null en perfiles anteriores: naranja sobre carbón).
 * Moneda, experiencia y objetivo son opcionales (null si se omitió el paso 3).
 */
data class Perfil(
    val nombre: String,
    val apellidos: String,
    val usuario: String,
    val avatar: String? = null,
    val avatarColor: String? = null,
    val avatarFondo: String? = null,
    val moneda: String? = null,
    val experiencia: String? = null,
    val objetivo: String? = null
) {
    val nombreCompleto: String get() = "$nombre $apellidos".trim()
    val iniciales: String
        get() = listOf(nombre, apellidos).mapNotNull { it.trim().firstOrNull()?.uppercaseChar() }.joinToString("")

    companion object {
        const val AVATAR_FOTO = "foto"
    }
}
