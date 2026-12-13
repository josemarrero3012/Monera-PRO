package com.josemanuel.monera.data.earn

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Posiciones de staking de la cuenta en Firestore: usuarios/{uid}/staking/{id}.
 * Como las operaciones, solo las lee y cambia su dueño y funcionan sin conexión.
 */
class StakingRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val _stakings = MutableStateFlow<List<Staking>>(emptyList())
    val stakings: StateFlow<List<Staking>> = _stakings.asStateFlow()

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
        _stakings.value = emptyList()
        if (nuevo == null) return

        escucha = coleccion(nuevo).addSnapshotListener { snap, error ->
            if (error != null || snap == null) {
                Log.w(TAG, "No se pudieron leer los stakings", error)
                return@addSnapshotListener
            }
            _stakings.value = snap.documents.mapNotNull { it.aStaking() }.sortedByDescending { it.fechaInicio }
        }
    }

    fun guardar(staking: Staking) {
        val actual = uid ?: return
        val doc = if (staking.id.isEmpty()) coleccion(actual).document() else coleccion(actual).document(staking.id)
        doc.set(staking.aMapa())
            .addOnFailureListener { Log.w(TAG, "No se pudo guardar el staking", it) }
    }

    fun marcarRetirado(id: String, fecha: Long, cantidadRecibida: Double?, devolver: Boolean) {
        val actual = uid ?: return
        coleccion(actual).document(id).update(
            mapOf(
                "fechaRetiro" to fecha,
                "cantidadRecibida" to (cantidadRecibida ?: FieldValue.delete()),
                "devueltoACartera" to devolver
            )
        ).addOnFailureListener { Log.w(TAG, "No se pudo marcar como retirado", it) }
    }

    fun eliminar(id: String) {
        val actual = uid ?: return
        coleccion(actual).document(id).delete()
            .addOnFailureListener { Log.w(TAG, "No se pudo borrar el staking", it) }
    }

    private fun coleccion(uid: String) = db.collection("usuarios").document(uid).collection("staking")

    private fun Staking.aMapa(): Map<String, Any> = buildMap {
        put("tipo", tipo.name)
        cripto?.let { put("cripto", it) }
        netuid?.let { put("netuid", it.toLong()) }
        nombreSubnet?.let { put("nombreSubnet", it) }
        idCoinGecko?.let { put("idCoinGecko", it) }
        put("cantidad", cantidad)
        plataforma?.let { put("plataforma", it) }
        put("fechaInicio", fechaInicio)
        put("salidaCartera", salidaCartera)
        taoAportados?.let { put("taoAportados", it) }
        fechaRetiro?.let { put("fechaRetiro", it) }
        cantidadRecibida?.let { put("cantidadRecibida", it) }
        put("devueltoACartera", devueltoACartera)
    }

    private fun DocumentSnapshot.aStaking(): Staking? {
        val tipo = runCatching { TipoStaking.valueOf(getString("tipo").orEmpty()) }.getOrNull() ?: return null
        return Staking(
            id = id,
            tipo = tipo,
            cripto = getString("cripto"),
            netuid = getLong("netuid")?.toInt(),
            nombreSubnet = getString("nombreSubnet"),
            idCoinGecko = getString("idCoinGecko"),
            cantidad = getDouble("cantidad") ?: return null,
            plataforma = getString("plataforma"),
            fechaInicio = getLong("fechaInicio") ?: return null,
            salidaCartera = getDouble("salidaCartera") ?: 0.0,
            taoAportados = getDouble("taoAportados"),
            fechaRetiro = getLong("fechaRetiro"),
            cantidadRecibida = getDouble("cantidadRecibida"),
            devueltoACartera = getBoolean("devueltoACartera") ?: false
        )
    }

    private companion object {
        const val TAG = "StakingRepository"
    }
}
