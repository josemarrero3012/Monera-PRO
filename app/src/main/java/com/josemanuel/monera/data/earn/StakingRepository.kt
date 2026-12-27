package com.josemanuel.monera.data.earn

import android.util.Log
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.estadoCarga
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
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

    /** true cuando ya llegó la lista de la cuenta (las alertas de staking esperan a tenerla). */
    private val _cargados = MutableStateFlow(false)
    val cargados: StateFlow<Boolean> = _cargados.asStateFlow()

    private val _errores = MutableSharedFlow<String>(extraBufferCapacity = 4)

    /**
     * Fallos al guardar en Firestore. La app muestra el cambio al momento (copia local), pero si el
     * servidor lo rechaza desaparece: así se puede avisar en lugar de que el staking se esfume sin más.
     */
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
        _stakings.value = emptyList()
        _cargados.value = false
        if (nuevo == null) return

        // Con los metadatos: si el servidor confirma una caché vacía, sin ellos no hay otro aviso
        escucha = coleccion(nuevo).addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
            if (error != null || snap == null) {
                Log.w(TAG, "No se pudieron leer los stakings", error)
                return@addSnapshotListener
            }
            _stakings.value = snap.documents.mapNotNull { it.aStaking() }.sortedByDescending { it.fechaInicio }
            // B1: una caché vacía no significa que no haya stakings (pausaría alertas o dejaría la cartera a medias)
            if (estadoCarga(snap.metadata.isFromCache, snap.isEmpty) == EstadoCarga.LISTA) _cargados.value = true
        }
    }

    fun guardar(staking: Staking) {
        val actual = uid ?: return
        val doc = if (staking.id.isEmpty()) coleccion(actual).document() else coleccion(actual).document(staking.id)
        doc.set(staking.aMapa())
            .addOnFailureListener { avisarError("No se ha podido guardar el staking", it) }
    }

    fun marcarRetirado(id: String, fecha: Long, cantidadRecibida: Double?, devolver: Boolean) {
        val actual = uid ?: return
        coleccion(actual).document(id).update(
            mapOf(
                "fechaRetiro" to fecha,
                "cantidadRecibida" to (cantidadRecibida ?: FieldValue.delete()),
                "devueltoACartera" to devolver
            )
        ).addOnFailureListener { avisarError("No se ha podido marcar como retirado", it) }
    }

    fun eliminar(id: String) {
        val actual = uid ?: return
        coleccion(actual).document(id).delete()
            .addOnFailureListener { avisarError("No se ha podido borrar el staking", it) }
    }

    private fun avisarError(texto: String, error: Exception) {
        Log.w(TAG, texto, error)
        val permiso = (error as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
        _errores.tryEmit(if (permiso) "$texto: el servidor no lo ha aceptado" else texto)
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
            cantidad = getDouble("cantidad")?.takeIf { it.isFinite() && it > 0 } ?: return null,
            plataforma = getString("plataforma"),
            fechaInicio = getLong("fechaInicio") ?: return null,
            salidaCartera = getDouble("salidaCartera")?.takeIf { it.isFinite() && it >= 0 } ?: 0.0,
            taoAportados = getDouble("taoAportados")?.takeIf { it.isFinite() && it >= 0 },
            fechaRetiro = getLong("fechaRetiro"),
            cantidadRecibida = getDouble("cantidadRecibida")?.takeIf { it.isFinite() && it >= 0 },
            devueltoACartera = getBoolean("devueltoACartera") ?: false
        )
    }

    private companion object {
        const val TAG = "StakingRepository"
    }
}
