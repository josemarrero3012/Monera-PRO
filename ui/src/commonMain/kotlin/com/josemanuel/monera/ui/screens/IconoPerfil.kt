package com.josemanuel.monera.ui.screens

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.Medidas

/** Icono de perfil de la esquina superior derecha: abre el perfil y, desde ahí, los ajustes. */
@Composable
fun IconoPerfil(avatar: Avatar, iniciales: String, onClick: () -> Unit) {
    CirculoAvatar(
        avatar = avatar,
        iniciales = iniciales,
        tamano = Medidas.avatarCabecera,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClickLabel = "Perfil y ajustes", onClick = onClick)
            // Nombre para VoiceOver y TalkBack (el avatar no tiene texto)
            .clearAndSetSemantics { contentDescription = "Perfil"; role = Role.Button }
    )
}
