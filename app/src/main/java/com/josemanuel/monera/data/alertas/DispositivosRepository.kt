package com.josemanuel.monera.data.alertas

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.josemanuel.monera.data.esperar
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Token de Firebase Cloud Messaging de este móvil, guardado en usuarios/{uid}/dispositivos/{token}
 * para que el backend sepa a dónde enviar los avisos. Se quita al cerrar sesión.
 */
class DispositivosRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val mensajeria: () -> FirebaseMessaging = { FirebaseMessaging.getInstance() }
) {
    private var registrado: Pair<String, String>? = null

    init {
        auth.addAuthStateListener { if (it.currentUser != null) registrar() }
    }

    /** Guarda el token actual (o el nuevo que llega en onNewToken) en la cuenta con la sesión abierta. */
    fun registrar(token: String? = null) {
        val uid = auth.currentUser?.uid ?: return
        if (token == null) {
            mensajeria().token.addOnSuccessListener { registrar(it) }
                .addOnFailureListener { Log.w(TAG, "No se pudo obtener el token de FCM", it) }
            return
        }
        if (registrado == uid to token) return
        registrado = uid to token
        documento(uid, token).set(mapOf("plataforma" to "android", "actualizado" to FieldValue.serverTimestamp()))
            .addOnFailureListener { Log.w(TAG, "No se pudo guardar el token", it) }
    }

    /** Antes de cerrar sesión: este móvil deja de recibir los avisos de la cuenta. */
    suspend fun olvidar() {
        val uid = auth.currentUser?.uid ?: return
        // Sin conexión el borrado no termina nunca: se espera como mucho unos segundos
        withTimeoutOrNull(4_000) {
            val token = registrado?.second ?: runCatching { mensajeria().token.esperar() }.getOrNull() ?: return@withTimeoutOrNull
            registrado = null
            runCatching { documento(uid, token).delete().esperar() }
                .onFailure { Log.w(TAG, "No se pudo borrar el token", it) }
        }
    }

    private fun documento(uid: String, token: String) =
        db.collection("usuarios").document(uid).collection("dispositivos").document(token)

    private companion object {
        const val TAG = "Dispositivos"
    }
}
