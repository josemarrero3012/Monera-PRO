package com.josemanuel.monera.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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

/** En qué punto está el perfil del usuario con la sesión abierta. */
sealed interface EstadoPerfil {
    /** Sin sesión, o esperando la primera respuesta de Firestore. */
    data object Cargando : EstadoPerfil
    /** La cuenta existe pero aún no ha creado su perfil: hay que mostrarle el formulario. */
    data object SinPerfil : EstadoPerfil
    data class Listo(val perfil: Perfil, val foto: Bitmap? = null) : EstadoPerfil
}

/** Qué cambiar de la foto al guardar el perfil. */
sealed interface CambioFoto {
    data object SinCambios : CambioFoto
    data object Borrar : CambioFoto
    class Nueva(val jpeg: ByteArray) : CambioFoto
}

/**
 * Perfiles en Cloud Firestore:
 * - usuarios/{uid}: ficha pública: nombre, apellidos, usuario y avatar. Las reglas no admiten otros campos.
 * - usuarios/{uid}/privado/perfil: moneda, experiencia y objetivo. Solo los lee y escribe su dueño.
 * - nombresUsuario/{usuario}: { uid } reserva cada nombre de usuario para que sea único.
 * - fotosPerfil/{uid}: la foto ya recortada y comprimida (unos 30 KB), aparte para no cargarla con el perfil.
 * Así la misma cuenta servirá tal cual para la web, el escritorio e iOS.
 */
class PerfilRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val _estado = MutableStateFlow<EstadoPerfil>(EstadoPerfil.Cargando)
    val estado: StateFlow<EstadoPerfil> = _estado.asStateFlow()

    private var uidEscuchado: String? = null
    private var escuchaPerfil: ListenerRegistration? = null
    private var escuchaFoto: ListenerRegistration? = null
    private var escuchaPrivado: ListenerRegistration? = null
    private var fotoActual: Bitmap? = null
    private var docPublico: DocumentSnapshot? = null
    private var docPrivado: DocumentSnapshot? = null
    private var privadoCargado = false
    private var migrando = false

    init {
        auth.addAuthStateListener { escuchar(it.currentUser?.uid) }
    }

    private fun escuchar(uid: String?) {
        if (uid == uidEscuchado) return
        uidEscuchado = uid
        escuchaPerfil?.remove()
        escuchaFoto?.remove()
        escuchaPrivado?.remove()
        fotoActual = null
        docPublico = null
        docPrivado = null
        privadoCargado = false
        migrando = false
        _estado.value = EstadoPerfil.Cargando
        if (uid == null) return

        escuchaPerfil = db.collection(USUARIOS).document(uid).addSnapshotListener { doc, error ->
            if (error != null || doc == null) return@addSnapshotListener
            if (!doc.exists() && doc.metadata.isFromCache) {
                // Sin conexión la caché puede decir que no existe: solo se cree al servidor
                return@addSnapshotListener
            }
            docPublico = doc
            combinar(uid)
        }
        escuchaPrivado = privado(uid).addSnapshotListener { doc, error ->
            if (error != null || doc == null) return@addSnapshotListener
            docPrivado = doc.takeIf { it.exists() }
            // Hasta que el servidor confirme que no existe, no se decide si hay que migrar
            if (doc.exists() || !doc.metadata.isFromCache) privadoCargado = true
            combinar(uid)
        }
        escuchaFoto = db.collection(FOTOS).document(uid).addSnapshotListener { doc, error ->
            if (error != null || doc == null) return@addSnapshotListener
            val bytes = doc.getBlob("jpeg")?.toBytes()
            fotoActual = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            _estado.update { if (it is EstadoPerfil.Listo) it.copy(foto = fotoActual) else it }
        }
    }

    /** Junta la ficha pública y los datos privados. Los perfiles anteriores tenían todo en la ficha pública. */
    private fun combinar(uid: String) {
        val publico = docPublico ?: return
        val base = publico.aPerfil()
        if (base == null) {
            _estado.value = EstadoPerfil.SinPerfil
            return
        }
        val privados = docPrivado ?: publico
        val perfil = base.copy(
            moneda = privados.getString("moneda"),
            experiencia = privados.getString("experiencia"),
            objetivo = privados.getString("objetivo")
        )
        _estado.value = EstadoPerfil.Listo(perfil, fotoActual)
        if (privadoCargado && CAMPOS_PRIVADOS.any { publico.contains(it) }) migrar(uid, publico)
    }

    /**
     * Saca de la ficha pública los campos privados de un perfil anterior, en una sola escritura:
     * se copian a privado/perfil (si aún no existe) y se borran de usuarios/{uid}.
     */
    private fun migrar(uid: String, publico: DocumentSnapshot) {
        if (migrando) return
        migrando = true
        val lote = db.batch()
        if (docPrivado == null) {
            lote.set(privado(uid), CAMPOS_PRIVADOS.associateWith { publico.getString(it) } +
                ("actualizado" to FieldValue.serverTimestamp()))
        }
        lote.update(db.collection(USUARIOS).document(uid), CAMPOS_PRIVADOS.associateWith { FieldValue.delete() })
        lote.commit().addOnCompleteListener { migrando = false }
    }

    private fun privado(uid: String) = db.collection(USUARIOS).document(uid).collection(PRIVADO).document(PERFIL_PRIVADO)

    /** true si el nombre de usuario está libre o ya es de esta cuenta. */
    suspend fun usuarioDisponible(usuario: String): Boolean {
        val doc = db.collection(NOMBRES).document(usuario).get().esperar()
        return !doc.exists() || doc.getString("uid") == auth.currentUser?.uid
    }

    /** Guarda el perfil y reserva el nombre de usuario (liberando el anterior si lo cambia). */
    suspend fun guardar(perfil: Perfil, foto: CambioFoto): ResultadoCuenta {
        val uid = auth.currentUser?.uid ?: return ResultadoCuenta.Error("Tu sesión ha caducado. Vuelve a entrar")
        return try {
            when (foto) {
                is CambioFoto.Nueva -> db.collection(FOTOS).document(uid).set(
                    mapOf("jpeg" to Blob.fromBytes(foto.jpeg), "actualizado" to FieldValue.serverTimestamp())
                ).esperar()
                CambioFoto.Borrar -> db.collection(FOTOS).document(uid).delete().esperar()
                CambioFoto.SinCambios -> Unit
            }

            val refPerfil = db.collection(USUARIOS).document(uid)
            val refNombre = db.collection(NOMBRES).document(perfil.usuario)
            db.runTransaction { tx ->
                val nombre = tx.get(refNombre)
                if (nombre.exists() && nombre.getString("uid") != uid) throw UsuarioCogido()
                val anterior = tx.get(refPerfil).getString("usuario")
                if (anterior != null && anterior != perfil.usuario) {
                    tx.delete(db.collection(NOMBRES).document(anterior))
                }
                if (!nombre.exists()) tx.set(refNombre, mapOf("uid" to uid))
                // set reemplaza el documento: la ficha pública queda solo con sus campos
                tx.set(refPerfil, perfil.aMapaPublico())
                tx.set(privado(uid), perfil.aMapaPrivado())
                null
            }.esperar()
            ResultadoCuenta.Correcto
        } catch (e: Exception) {
            ResultadoCuenta.Error(traducirError(e))
        }
    }

    /**
     * Cambia solo el dibujo del avatar y sus colores, sin tocar el resto del perfil ni la foto guardada
     * (si después se vuelve a elegir la foto en Editar perfil, sigue ahí).
     */
    suspend fun cambiarAvatar(avatar: String, color: String, fondo: String): ResultadoCuenta {
        val uid = auth.currentUser?.uid ?: return ResultadoCuenta.Error("Tu sesión ha caducado. Vuelve a entrar")
        return try {
            db.collection(USUARIOS).document(uid).update(
                mapOf(
                    "avatar" to avatar,
                    "avatarColor" to color,
                    "avatarFondo" to fondo,
                    "actualizado" to FieldValue.serverTimestamp()
                )
            ).esperar()
            ResultadoCuenta.Correcto
        } catch (e: Exception) {
            ResultadoCuenta.Error(traducirError(e))
        }
    }

    private fun traducirError(e: Exception): String {
        val causa = generateSequence<Throwable>(e) { it.cause }
        return when {
            causa.any { it is UsuarioCogido } -> "Ese nombre de usuario ya está cogido"
            causa.any { it is FirebaseNetworkException } ||
                (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE) ->
                "No hay conexión a internet. Inténtalo de nuevo"
            else -> "No se ha podido guardar tu perfil. Inténtalo de nuevo"
        }
    }

    private class UsuarioCogido : Exception()

    private fun DocumentSnapshot.aPerfil(): Perfil? {
        if (!exists()) return null
        return Perfil(
            nombre = getString("nombre").orEmpty(),
            apellidos = getString("apellidos").orEmpty(),
            usuario = getString("usuario") ?: return null,
            avatar = getString("avatar"),
            avatarColor = getString("avatarColor"),
            avatarFondo = getString("avatarFondo"),
            moneda = getString("moneda"),
            experiencia = getString("experiencia"),
            objetivo = getString("objetivo")
        )
    }

    private fun Perfil.aMapaPublico(): Map<String, Any?> = mapOf(
        "nombre" to nombre,
        "apellidos" to apellidos,
        "usuario" to usuario,
        "avatar" to avatar,
        "avatarColor" to avatarColor,
        "avatarFondo" to avatarFondo,
        "actualizado" to FieldValue.serverTimestamp()
    )

    private fun Perfil.aMapaPrivado(): Map<String, Any?> = mapOf(
        "moneda" to moneda,
        "experiencia" to experiencia,
        "objetivo" to objetivo,
        "actualizado" to FieldValue.serverTimestamp()
    )

    private companion object {
        const val PRIVADO = "privado"
        const val PERFIL_PRIVADO = "perfil"
        val CAMPOS_PRIVADOS = listOf("moneda", "experiencia", "objetivo")
        const val USUARIOS = "usuarios"
        const val NOMBRES = "nombresUsuario"
        const val FOTOS = "fotosPerfil"
    }
}

/** Espera a que termine una tarea de Firebase sin bloquear el hilo principal. */
internal suspend fun <T> Task<T>.esperar(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { tarea ->
        val error = tarea.exception
        if (error != null) cont.resumeWithException(error)
        else if (tarea.isCanceled) cont.cancel()
        else cont.resume(tarea.result)
    }
}
