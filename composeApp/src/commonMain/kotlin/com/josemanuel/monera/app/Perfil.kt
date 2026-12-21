package com.josemanuel.monera.app

import androidx.compose.ui.graphics.ImageBitmap
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.aAvatar
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** Tu perfil en el iPhone: los datos, el avatar ya resuelto (con la foto, si la usas) y las iniciales. */
data class PerfilIphone(val perfil: Perfil?, val avatar: Avatar, val iniciales: String)

private fun usuario(uid: String) = Firebase.firestore.collection("usuarios").document(uid)

/**
 * Como PerfilRepository de Android: la ficha pública (usuarios/{uid}), los datos privados
 * (usuarios/{uid}/privado/perfil: moneda, experiencia y objetivo) y la foto (fotosPerfil/{uid}).
 * Los perfiles anteriores tenían los datos privados en la ficha pública: si aún no hay privado/perfil, se leen de ahí.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun perfilDe(uid: String): Flow<PerfilIphone> {
    val publico = usuario(uid).snapshots
    val privado = usuario(uid).collection("privado").document("perfil").snapshots
        .map<DocumentSnapshot, DocumentSnapshot?> { it }
        .onStart { emit(null) }
        .catch { emit(null) }
    val perfil = combine(publico, privado) { p, priv -> p.aPerfilCompleto(priv?.takeIf { it.exists }) }
    val foto: Flow<ImageBitmap?> = perfil.map { it?.avatar == Perfil.AVATAR_FOTO }
        .distinctUntilChanged()
        .flatMapLatest { usaFoto ->
            if (!usaFoto) flowOf(null)
            else Firebase.firestore.collection("fotosPerfil").document(uid).snapshots
                .map { doc -> runCatching { doc.compat.getBlob("jpeg")?.toBytes()?.aImagen() }.getOrNull() }
                .onStart { emit(null) }
                .catch { emit(null) }
        }
    return combine(perfil, foto) { p, f ->
        PerfilIphone(p, p?.aAvatar(f) ?: Avatar.Iniciales, p?.iniciales.orEmpty())
    }
}

private fun DocumentSnapshot.aPerfilCompleto(privado: DocumentSnapshot?): Perfil? {
    val base = aPerfil() ?: return null
    val datos = privado ?: this
    return base.copy(
        moneda = datos.texto("moneda"),
        experiencia = datos.texto("experiencia"),
        objetivo = datos.texto("objetivo")
    )
}

/** Guarda el dibujo del avatar y sus colores, como cambiarAvatar de Android. */
suspend fun cambiarAvatar(uid: String, dibujo: String, color: String, fondo: String) {
    usuario(uid).update(
        *arrayOf<Pair<String, Any?>>(
            "avatar" to dibujo,
            "avatarColor" to color,
            "avatarFondo" to fondo,
            "actualizado" to FieldValue.serverTimestamp
        )
    )
}
