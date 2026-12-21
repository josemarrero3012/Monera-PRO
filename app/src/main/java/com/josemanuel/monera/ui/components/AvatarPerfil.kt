package com.josemanuel.monera.ui.components

import androidx.compose.ui.graphics.asImageBitmap
import com.josemanuel.monera.data.EstadoPerfil

// Perfil.aAvatar y AvatarDe son comunes (:ui, AvatarPerfil.kt); aquí solo lo que usa la foto como Bitmap.

/** Avatar del perfil guardado; si aún no hay perfil, un círculo vacío con las iniciales. */
fun EstadoPerfil.avatar(): Avatar = when (this) {
    is EstadoPerfil.Listo -> perfil.aAvatar(foto?.asImageBitmap())
    else -> Avatar.Iniciales
}

fun EstadoPerfil.iniciales(): String = (this as? EstadoPerfil.Listo)?.perfil?.iniciales.orEmpty()
