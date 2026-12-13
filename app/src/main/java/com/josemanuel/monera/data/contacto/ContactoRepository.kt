package com.josemanuel.monera.data.contacto

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.josemanuel.monera.data.esperar
import kotlinx.coroutines.withTimeout

enum class TipoMensaje(val etiqueta: String) {
    STAKING("Añadir un staking"),
    SUGERENCIA("Sugerencia"),
    PROBLEMA("Problema")
}

/** Mensaje de un usuario al desarrollador. La respuesta la escribe el desarrollador desde la consola de Firebase. */
data class MensajeContacto(
    val id: String,
    val tipo: TipoMensaje,
    val plataforma: String?,
    val texto: String,
    val fecha: Long,
    val respuesta: String? = null
)

/**
 * Mensajes de contacto en Firestore: contacto/{id}, con el uid de quien escribe.
 * Cada usuario solo lee los suyos; el desarrollador los ve todos en la consola de Firebase
 * y contesta rellenando el campo «respuesta» del documento.
 */
class ContactoRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val _mensajes = MutableStateFlow<List<MensajeContacto>>(emptyList())
    val mensajes: StateFlow<List<MensajeContacto>> = _mensajes.asStateFlow()

    private var uid: String? = null
    private var escucha: ListenerRegistration? = null

    init {
        auth.addAuthStateListener { escuchar(it.currentUser?.uid) }
    }

    private fun escuchar(nuevo: String?) {
        if (nuevo == uid) return
        uid = nuevo
        escucha?.remove()
        escucha = null
        _mensajes.value = emptyList()
        if (nuevo == null) return

        // Sin orderBy en la consulta para no necesitar un índice compuesto: se ordena aquí
        escucha = db.collection(CONTACTO).whereEqualTo("uid", nuevo).addSnapshotListener { snap, error ->
            if (error != null || snap == null) {
                Log.w(TAG, "No se pudieron leer los mensajes", error)
                return@addSnapshotListener
            }
            _mensajes.value = snap.documents.mapNotNull { doc ->
                MensajeContacto(
                    id = doc.id,
                    tipo = runCatching { TipoMensaje.valueOf(doc.getString("tipo").orEmpty()) }.getOrDefault(TipoMensaje.SUGERENCIA),
                    plataforma = doc.getString("plataforma"),
                    texto = doc.getString("texto") ?: return@mapNotNull null,
                    fecha = doc.getLong("fecha") ?: 0L,
                    respuesta = doc.getString("respuesta")?.takeIf { it.isNotBlank() }
                )
            }.sortedByDescending { it.fecha }
        }
    }

    /** Envía un mensaje. Lanza una excepción si no hay sesión o Firestore lo rechaza. */
    suspend fun enviar(tipo: TipoMensaje, plataforma: String?, texto: String, usuario: String?) {
        val actual = uid ?: error("Sin sesión")
        val datos = buildMap<String, Any> {
            put("uid", actual)
            usuario?.let { put("usuario", it) }
            auth.currentUser?.email?.let { put("email", it) }
            put("tipo", tipo.name)
            plataforma?.takeIf { it.isNotBlank() }?.let { put("plataforma", it.trim()) }
            put("texto", texto.trim())
            put("fecha", System.currentTimeMillis())
        }
        // Sin conexión Firestore lo dejaría en cola sin avisar: se espera al servidor como mucho 15 s
        withTimeout(15_000) { db.collection(CONTACTO).add(datos).esperar() }
    }

    private companion object {
        const val TAG = "ContactoRepository"
        const val CONTACTO = "contacto"
    }
}
