package com.josemanuel.monera.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

/**
 * Operaciones del usuario en Cloud Firestore: usuarios/{uid}/operaciones/{id}.
 * Son de la cuenta, no del móvil: al iniciar sesión en otro dispositivo aparecen las mismas,
 * y otra cuenta en el mismo móvil no ve las tuyas (las reglas solo dejan leerlas a su dueño).
 * Firestore guarda una copia en el móvil, así que se ven y se pueden añadir sin conexión;
 * los cambios se suben solos cuando vuelve la red.
 */
class OperacionRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val _operaciones = MutableStateFlow<List<OperacionEntity>>(emptyList())
    val todasLasOperaciones: StateFlow<List<OperacionEntity>> = _operaciones.asStateFlow()

    /** false hasta saber las operaciones reales de la cuenta (para no publicar estadísticas vacías al arrancar). */
    private val _cargadas = MutableStateFlow(false)
    val cargadas: StateFlow<Boolean> = _cargadas.asStateFlow()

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
        _operaciones.value = emptyList()
        _cargadas.value = false
        if (nuevo == null) return

        escucha = coleccion(nuevo).addSnapshotListener { snap, error ->
            if (error != null || snap == null) {
                Log.w(TAG, "No se pudieron leer las operaciones", error)
                return@addSnapshotListener
            }
            _operaciones.value = snap.documents.mapNotNull { it.aOperacion() }
                .sortedByDescending { it.fecha }
            // Una caché vacía no significa que la cuenta no tenga operaciones: se espera al servidor
            if (!snap.metadata.isFromCache || !snap.isEmpty) _cargadas.value = true
        }
    }

    /** Guarda una operación nueva (id 0) o reemplaza la que tenga el mismo id. */
    fun insertar(operacion: OperacionEntity) {
        val conId = if (operacion.id == 0) operacion.copy(id = Random.nextInt(1, Int.MAX_VALUE)) else operacion
        guardar(conId)
    }

    fun actualizar(operacion: OperacionEntity) = guardar(operacion)

    fun eliminar(operacion: OperacionEntity) {
        val actual = uid ?: return
        // Sin esperar al servidor: la copia local cambia al momento y se sincroniza cuando haya red
        coleccion(actual).document(operacion.id.toString()).delete()
            .addOnFailureListener { Log.w(TAG, "No se pudo borrar la operación", it) }
    }

    fun abrirDetalle(id: Int): Flow<OperacionEntity?> =
        todasLasOperaciones.map { lista -> lista.find { it.id == id } }

    private fun guardar(operacion: OperacionEntity) {
        val actual = uid ?: return
        coleccion(actual).document(operacion.id.toString()).set(operacion.aMapa())
            .addOnFailureListener { Log.w(TAG, "No se pudo guardar la operación", it) }
    }

    private fun coleccion(uid: String) = db.collection(USUARIOS).document(uid).collection(OPERACIONES)

    private fun OperacionEntity.aMapa(): Map<String, Any> = mapOf(
        "nombreCriptomoneda" to nombreCriptomoneda,
        "importeEuros" to importeEuros,
        "precioUnidad" to precioUnidad,
        "fecha" to fecha,
        "esVenta" to esVenta,
        "totalUnidades" to totalUnidades,
        "esSaldoInicial" to esSaldoInicial,
        "precioMedioConocido" to precioMedioConocido,
        "comisionEuros" to comisionEuros,
        // La nota solo se guarda si hay texto (Firestore no admite null en un mapa de Any)
        "nota" to (nota ?: "")
    )

    private fun DocumentSnapshot.aOperacion(): OperacionEntity? {
        val id = id.toIntOrNull() ?: return null
        return OperacionEntity(
            id = id,
            nombreCriptomoneda = getString("nombreCriptomoneda") ?: return null,
            importeEuros = getDouble("importeEuros")?.takeIf { it.isFinite() && it >= 0 } ?: return null,
            precioUnidad = getDouble("precioUnidad")?.takeIf { it.isFinite() && it >= 0 } ?: return null,
            fecha = getLong("fecha") ?: return null,
            esVenta = getBoolean("esVenta") ?: false,
            totalUnidades = getDouble("totalUnidades")?.takeIf { it.isFinite() && it >= 0 } ?: return null,
            esSaldoInicial = getBoolean("esSaldoInicial") ?: false,
            precioMedioConocido = getBoolean("precioMedioConocido") ?: true,
            // Campos nuevos del rediseño: las operaciones guardadas antes no los tienen y se leen como 0 y sin nota
            comisionEuros = (getDouble("comisionEuros") ?: 0.0).takeIf { it.isFinite() && it >= 0 } ?: return null,
            nota = getString("nota")?.takeIf { it.isNotBlank() }
        )
    }

    private companion object {
        const val TAG = "OperacionRepository"
        const val USUARIOS = "usuarios"
        const val OPERACIONES = "operaciones"
    }
}
