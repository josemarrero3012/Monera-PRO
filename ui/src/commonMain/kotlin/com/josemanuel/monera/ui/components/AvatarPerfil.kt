package com.josemanuel.monera.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import com.josemanuel.monera.data.Perfil

/** Avatar de un perfil: su foto (si se ha cargado), su dibujo con sus colores, un avatar antiguo o sus iniciales. */
fun Perfil.aAvatar(foto: ImageBitmap?): Avatar = when {
    avatar == Perfil.AVATAR_FOTO && foto != null -> Avatar.Foto(foto)
    else -> DibujoAvatar.desdeId(avatar)?.let {
        Avatar.Dibujo(it, ColorAvatar.desdeId(avatarColor), FondoAvatar.desdeId(avatarFondo))
    } ?: AvatarMonera.desdeId(avatar)?.let { Avatar.Predefinido(it) } ?: Avatar.Iniciales
}

/** Avatar de otra persona a partir de su perfil público. */
@Composable
fun AvatarDe(perfil: Perfil?, foto: ImageBitmap?, tamano: Dp, modifier: Modifier = Modifier, animado: Boolean = false) {
    val avatar = perfil?.aAvatar(foto) ?: Avatar.Iniciales
    CirculoAvatar(avatar = avatar, iniciales = perfil?.iniciales.orEmpty(), tamano = tamano, modifier = modifier, animado = animado)
}
