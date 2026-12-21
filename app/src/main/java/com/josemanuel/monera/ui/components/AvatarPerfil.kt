package com.josemanuel.monera.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.josemanuel.monera.data.EstadoPerfil
import com.josemanuel.monera.data.Perfil

/** Avatar de un perfil: su foto (si se ha cargado), su dibujo con sus colores, un avatar antiguo o sus iniciales. */
fun Perfil.aAvatar(foto: Bitmap?): Avatar = when {
    avatar == Perfil.AVATAR_FOTO && foto != null -> Avatar.Foto(foto.asImageBitmap())
    else -> DibujoAvatar.desdeId(avatar)?.let {
        Avatar.Dibujo(it, ColorAvatar.desdeId(avatarColor), FondoAvatar.desdeId(avatarFondo))
    } ?: AvatarMonera.desdeId(avatar)?.let { Avatar.Predefinido(it) } ?: Avatar.Iniciales
}

/** Avatar del perfil guardado; si aún no hay perfil, un círculo vacío con las iniciales. */
fun EstadoPerfil.avatar(): Avatar = when (this) {
    is EstadoPerfil.Listo -> perfil.aAvatar(foto)
    else -> Avatar.Iniciales
}

fun EstadoPerfil.iniciales(): String = (this as? EstadoPerfil.Listo)?.perfil?.iniciales.orEmpty()
