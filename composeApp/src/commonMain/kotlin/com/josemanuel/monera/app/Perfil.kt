package com.josemanuel.monera.app

import androidx.compose.ui.graphics.ImageBitmap
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.serialization.setData
import com.josemanuel.monera.data.CambioFoto
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.ResultadoCuenta
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.aAvatar
import com.josemanuel.monera.viewmodel.RepositorioPerfil
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseNetworkException
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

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
    // Sin ficha en la caché aún no se sabe si hay perfil: se espera al servidor (como Android)
    val publico = confirmada(
        abrir = { usuario(uid).snapshots(it).deLaSesion(uid) },
        sirve = { it.exists || !it.metadata.isFromCache },
        leer = { it }
    )
    val privado = usuario(uid).collection("privado").document("perfil").snapshots
        .map<DocumentSnapshot, DocumentSnapshot?> { it }
        .onStart { emit(null) }
        .catch { emit(null) }
    val perfil = combine(publico, privado) { p, priv -> p.aPerfilCompleto(priv?.takeIf { it.exists }) }
        .distinctUntilChanged()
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

/** Pone una foto de perfil: primero se sube y después la ficha pasa a usarla. Los colores del personaje se conservan. */
suspend fun cambiarFoto(uid: String, jpeg: ByteArray) {
    Firebase.firestore.compat.collection("fotosPerfil").document(uid).setData(
        mapOf<String, Any>(
            "jpeg" to Blob.fromBytes(jpeg),
            "actualizado" to com.google.firebase.firestore.FieldValue.serverTimestamp()
        )
    ).await()
    usuario(uid).update(
        *arrayOf<Pair<String, Any?>>("avatar" to Perfil.AVATAR_FOTO, "actualizado" to FieldValue.serverTimestamp)
    )
}

/**
 * Guardar el perfil desde el iPhone, igual que PerfilRepository de Android: la foto en fotosPerfil/{uid} y, en una
 * transacción, el nombre de usuario reservado en nombresUsuario (liberando el anterior), la ficha pública y los
 * datos privados.
 */
class RepositorioPerfilIphone(private val uid: String) : RepositorioPerfil {
    private val db get() = Firebase.firestore.compat

    override suspend fun usuarioDisponible(usuario: String): Boolean {
        val doc = db.collection(NOMBRES).document(usuario).get().await()
        return !doc.exists() || doc.getString("uid") == uid
    }

    override suspend fun guardar(perfil: Perfil, foto: CambioFoto): ResultadoCuenta = try {
        when (foto) {
            is CambioFoto.Nueva -> db.collection(FOTOS).document(uid).setData(
                mapOf<String, Any>(
                    "jpeg" to Blob.fromBytes(foto.jpeg),
                    "actualizado" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            ).await()
            CambioFoto.Borrar -> db.collection(FOTOS).document(uid).delete().await()
            CambioFoto.SinCambios -> Unit
        }
        val refPerfil = usuario(uid)
        val refPrivado = refPerfil.collection("privado").document("perfil")
        val nombres = Firebase.firestore.collection(NOMBRES)
        val refNombre = nombres.document(perfil.usuario)
        // La transacción devuelve false si el nombre ya es de otra cuenta (sin lanzar desde dentro).
        // Con la API suspendida: en el navegador, la compatible no puede leer dentro de una transacción
        val guardado = Firebase.firestore.runTransaction {
            val nombre = get(refNombre)
            if (nombre.exists && nombre.texto("uid") != uid) {
                false
            } else {
                val anterior = get(refPerfil).takeIf { it.exists }?.texto("usuario")
                if (anterior != null && anterior != perfil.usuario) delete(nombres.document(anterior))
                if (!nombre.exists) compat.setData(refNombre.compat, mapOf<String, Any>("uid" to uid))
                // set reemplaza el documento: la ficha pública queda solo con sus campos
                compat.setData(refPerfil.compat, perfil.aMapaPublico())
                compat.setData(refPrivado.compat, perfil.aMapaPrivado())
                true
            }
        }
        if (guardado) ResultadoCuenta.Correcto else ResultadoCuenta.Error("Ese nombre de usuario ya está cogido")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val sinRed = generateSequence<Throwable>(e) { it.cause }.any {
            it is FirebaseNetworkException ||
                (it is FirebaseFirestoreException && it.code == FirebaseFirestoreException.Code.UNAVAILABLE)
        }
        ResultadoCuenta.Error(
            if (sinRed) "No hay conexión a internet. Inténtalo de nuevo"
            else "No se ha podido guardar tu perfil. Inténtalo de nuevo"
        )
    }

    private fun Perfil.aMapaPublico(): Map<String, Any?> = mapOf(
        "nombre" to nombre,
        "apellidos" to apellidos,
        "usuario" to usuario,
        "avatar" to avatar,
        "avatarColor" to avatarColor,
        "avatarFondo" to avatarFondo,
        "actualizado" to com.google.firebase.firestore.FieldValue.serverTimestamp()
    )

    private fun Perfil.aMapaPrivado(): Map<String, Any?> = mapOf(
        "moneda" to moneda,
        "experiencia" to experiencia,
        "objetivo" to objetivo,
        "actualizado" to com.google.firebase.firestore.FieldValue.serverTimestamp()
    )

    private companion object {
        const val NOMBRES = "nombresUsuario"
        const val FOTOS = "fotosPerfil"
    }
}
