package com.josemanuel.monera.app

import com.josemanuel.monera.data.contacto.MensajeContacto
import com.josemanuel.monera.data.contacto.TipoMensaje
import com.josemanuel.monera.ui.screens.ahoraMs
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable

/** Mensajes de contacto (contacto/{id}) de la cuenta, como ContactoRepository de Android. */
fun mensajesContactoDe(uid: String): Flow<List<MensajeContacto>> =
    // Sin orderBy en la consulta para no necesitar un índice compuesto: se ordena aquí
    Firebase.firestore.collection("contacto").where { "uid" equalTo uid }.snapshots
        .map { snap ->
            snap.documents.mapNotNull { doc ->
                MensajeContacto(
                    id = doc.id,
                    tipo = runCatching { TipoMensaje.valueOf(doc.texto("tipo").orEmpty()) }.getOrDefault(TipoMensaje.SUGERENCIA),
                    plataforma = doc.texto("plataforma"),
                    texto = doc.texto("texto") ?: return@mapNotNull null,
                    fecha = runCatching { doc.get<Long?>("fecha") }.getOrNull() ?: 0L,
                    respuesta = doc.texto("respuesta")?.takeIf { it.isNotBlank() }
                )
            }.sortedByDescending { it.fecha }
        }
        .catch { emit(emptyList()) }

@Serializable
private data class DocumentoContacto(
    val uid: String,
    val tipo: String,
    val texto: String,
    val fecha: Long,
    val usuario: String? = null,
    val email: String? = null,
    val plataforma: String? = null
)

/** Envía un mensaje. Lanza una excepción si Firestore lo rechaza o no responde en 15 s (sin conexión). */
suspend fun enviarContacto(uid: String, tipo: TipoMensaje, plataforma: String?, texto: String, usuario: String?) {
    val documento = DocumentoContacto(
        uid = uid,
        tipo = tipo.name,
        texto = texto.trim(),
        fecha = ahoraMs(),
        usuario = usuario,
        email = Firebase.auth.currentUser?.email,
        plataforma = plataforma?.takeIf { it.isNotBlank() }?.trim()
    )
    withTimeout(15_000) {
        Firebase.firestore.collection("contacto").add(documento) { encodeDefaults = false }
    }
}
