package com.josemanuel.monera.app

import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.AvatarMonera
import com.josemanuel.monera.ui.components.ColorAvatar
import com.josemanuel.monera.ui.components.DibujoAvatar
import com.josemanuel.monera.ui.components.FondoAvatar
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Lo que el iPhone necesita del perfil para la cabecera: el avatar y las iniciales. */
data class PerfilCabecera(val avatar: Avatar, val iniciales: String)

/**
 * Ficha pública del usuario (usuarios/{uid}), con los mismos campos que Android.
 * La foto de perfil aún no se lee en el iPhone: si el usuario tiene foto, se ven sus iniciales.
 */
fun perfilDe(uid: String): Flow<PerfilCabecera> =
    Firebase.firestore.collection("usuarios").document(uid).snapshots.map { it.aCabecera() }

private fun DocumentSnapshot.aCabecera(): PerfilCabecera {
    fun texto(campo: String): String? =
        if (!exists || !contains(campo)) null else runCatching { get<String?>(campo) }.getOrNull()

    val id = texto("avatar")
    val avatar = DibujoAvatar.desdeId(id)?.let {
        Avatar.Dibujo(it, ColorAvatar.desdeId(texto("avatarColor")), FondoAvatar.desdeId(texto("avatarFondo")))
    } ?: AvatarMonera.desdeId(id)?.let { Avatar.Predefinido(it) } ?: Avatar.Iniciales
    val iniciales = listOf(texto("nombre"), texto("apellidos"))
        .mapNotNull { it?.trim()?.firstOrNull()?.uppercaseChar() }.joinToString("")
    return PerfilCabecera(avatar, iniciales)
}
