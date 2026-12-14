package com.josemanuel.monera.data.alertas

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Alertas de la cuenta en Firestore: usuarios/{uid}/alertas/{id}. Solo las lee y cambia su dueño;
 * el backend las evalúa cada 5 minutos y marca las que ya avisaron.
 */
class AlertasRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val _alertas = MutableStateFlow<List<Alerta>>(emptyList())
    val alertas: StateFlow<List<Alerta>> = _alertas.asStateFlow()

    private val _errores = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val errores: SharedFlow<String> = _errores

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
        _alertas.value = emptyList()
        if (nuevo == null) return
        escucha = coleccion(nuevo).addSnapshotListener { snap, error ->
            if (error != null || snap == null) {
                Log.w(TAG, "No se pudieron leer las alertas", error)
                return@addSnapshotListener
            }
            _alertas.value = snap.documents.mapNotNull { doc ->
                val datos = doc.data.orEmpty().mapValues { (_, v) -> if (v is Timestamp) v.toDate().time else v }
                Alerta.desdeMapa(doc.id, datos)
            }.sortedByDescending { it.creada }
        }
    }

    /** Crea la alerta, o guarda los cambios de una existente (sin tocar lo que escribe el backend). */
    fun guardar(alerta: Alerta) {
        val actual = uid ?: return
        val doc = if (alerta.id.isEmpty()) coleccion(actual).document() else coleccion(actual).document(alerta.id)
        val creada = if (alerta.creada == 0L) System.currentTimeMillis() else alerta.creada
        doc.set(alerta.copy(creada = creada).aMapa(), SetOptions.merge())
            .addOnFailureListener { avisarError("No se ha podido guardar la alerta", it) }
    }

    /**
     * Guarda los valores recalculados de una alerta que depende de tus datos (precio medio, staking, cartera).
     * Solo toca esos campos, y las posiciones se sustituyen enteras (un merge dejaría monedas que ya no tienes).
     */
    fun recalcular(alerta: Alerta) {
        val actual = uid ?: return
        if (alerta.id.isEmpty()) return
        val campos = buildMap<String, Any> {
            put("umbral", alerta.umbral.toPlainString())
            put("umbralNum", alerta.umbral.toDouble())
            if (alerta.posiciones.isNotEmpty()) put("posiciones", alerta.posiciones.mapValues { it.value.toPlainString() })
            if (alerta.estado == EstadoAlerta.PAUSADA) put("estado", EstadoAlerta.PAUSADA.name)
        }
        coleccion(actual).document(alerta.id).update(campos)
            .addOnFailureListener { Log.w(TAG, "No se pudo recalcular la alerta", it) }
    }

    /** Activa (también una que ya avisó) o pausa una alerta. */
    fun activar(id: String, activa: Boolean) {
        val actual = uid ?: return
        coleccion(actual).document(id)
            .update(mapOf("estado" to if (activa) EstadoAlerta.ACTIVA.name else EstadoAlerta.PAUSADA.name))
            .addOnFailureListener { avisarError("No se ha podido cambiar la alerta", it) }
    }

    fun eliminar(id: String) {
        val actual = uid ?: return
        coleccion(actual).document(id).delete()
            .addOnFailureListener { avisarError("No se ha podido borrar la alerta", it) }
    }

    private fun avisarError(texto: String, error: Exception) {
        Log.w(TAG, texto, error)
        val permiso = (error as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
        _errores.tryEmit(if (permiso) "$texto: Firestore lo ha rechazado (¿reglas sin publicar?)" else texto)
    }

    private fun coleccion(uid: String) = db.collection("usuarios").document(uid).collection("alertas")

    private companion object {
        const val TAG = "AlertasRepository"
    }
}
