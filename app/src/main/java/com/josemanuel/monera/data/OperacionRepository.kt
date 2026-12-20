package com.josemanuel.monera.data

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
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
 *
 * B1: cada alta, edición o borrado se apunta (también en el móvil, por cuenta) hasta saber si el servidor
 * lo aceptó. Así la app puede enseñar «pendiente» o «no se ha guardado» y ofrecer reintentar con lo que
 * escribió el usuario, en lugar de que el cambio desaparezca sin avisar.
 */
class OperacionRepository(
    private val almacen: AlmacenCambios? = null,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val _operaciones = MutableStateFlow<List<OperacionEntity>>(emptyList())
    val todasLasOperaciones: StateFlow<List<OperacionEntity>> = _operaciones.asStateFlow()

    /** false hasta saber las operaciones reales de la cuenta (para no publicar estadísticas vacías al arrancar). */
    private val _cargadas = MutableStateFlow(false)
    val cargadas: StateFlow<Boolean> = _cargadas.asStateFlow()

    /** Cargando, lista o error de lectura (para no decir «no tienes operaciones» mientras se cargan). */
    private val _carga = MutableStateFlow(EstadoCarga.CARGANDO)
    val carga: StateFlow<EstadoCarga> = _carga.asStateFlow()

    /** Cambios sin resolver de la cuenta con sesión: pendientes y rechazados. */
    private val _cambios = MutableStateFlow<Map<Int, CambioOperacion>>(emptyMap())
    private val _conEscrituraLocal = MutableStateFlow<Set<Int>>(emptySet())

    /** Operaciones que no están simplemente subidas: pendientes de subir o rechazadas. */
    private val _estados = MutableStateFlow<Map<Int, EstadoSync>>(emptyMap())
    val estados: StateFlow<Map<Int, EstadoSync>> = _estados.asStateFlow()

    /** Cambios que el servidor no aceptó, con lo que escribió el usuario, hasta que decida qué hacer. */
    private val _rechazados = MutableStateFlow<List<CambioOperacion>>(emptyList())
    val rechazados: StateFlow<List<CambioOperacion>> = _rechazados.asStateFlow()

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
        _carga.value = EstadoCarga.CARGANDO
        _conEscrituraLocal.value = emptySet()
        cambiarCambios(if (nuevo == null) emptyMap() else almacen?.leer(nuevo).orEmpty().associateBy { it.id }, guardar = false)
        if (nuevo == null) return

        // Con los metadatos se sabe qué documentos tienen cambios locales aún sin subir
        escucha = coleccion(nuevo).addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
            if (uid != nuevo) return@addSnapshotListener
            if (error != null || snap == null) {
                Log.w(TAG, "No se pudieron leer las operaciones", error)
                if (_carga.value == EstadoCarga.CARGANDO) _carga.value = EstadoCarga.ERROR
                return@addSnapshotListener
            }
            val operaciones = snap.documents.mapNotNull { it.aOperacion() }
            _operaciones.value = operaciones.sortedByDescending { it.fecha }
            _conEscrituraLocal.value = snap.documents.filter { it.metadata.hasPendingWrites() }
                .mapNotNull { it.id.toIntOrNull() }.toSet()
            // Una caché vacía no significa que la cuenta no tenga operaciones: se espera al servidor
            _carga.value = estadoCarga(snap.metadata.isFromCache, snap.isEmpty)
            if (_carga.value == EstadoCarga.LISTA) _cargadas.value = true
            // Solo una lectura del servidor dice si un cambio de antes de cerrar la app llegó o no
            if (!snap.metadata.isFromCache) {
                cambiarCambios(conciliar(_cambios.value, operaciones.associateBy { it.id }, _conEscrituraLocal.value))
            } else {
                recalcularEstados()
            }
        }
    }

    /**
     * Guarda una operación nueva (id 0) o reemplaza la que tenga el mismo id.
     * Devuelve la tarea de Firestore, que acaba cuando el servidor responde (null sin sesión).
     */
    fun insertar(operacion: OperacionEntity): Task<Void>? {
        val conId = if (operacion.id == 0) operacion.copy(id = Random.nextInt(1, Int.MAX_VALUE)) else operacion
        return guardar(conId)
    }

    fun actualizar(operacion: OperacionEntity): Task<Void>? = guardar(operacion)

    /** Sin esperar al servidor: la copia local cambia al momento y se sincroniza cuando haya red. */
    fun eliminar(operacion: OperacionEntity): Task<Void>? {
        val actual = uid ?: return null
        val anterior = _operaciones.value.find { it.id == operacion.id } ?: operacion
        val cambio = CambioOperacion(TipoCambio.BORRAR, anterior, anterior = anterior, instante = System.currentTimeMillis())
        cambiarCambios(_cambios.value.registrar(cambio))
        return seguir(actual, cambio, coleccion(actual).document(operacion.id.toString()).delete())
    }

    /** Vuelve a intentar un cambio rechazado con lo que escribió el usuario. */
    fun reintentar(cambio: CambioOperacion): Task<Void>? = when (cambio.tipo) {
        TipoCambio.GUARDAR -> guardar(cambio.operacion)
        TipoCambio.BORRAR -> eliminar(cambio.operacion)
    }

    /** El usuario se queda con lo que hay en el servidor y se olvida el cambio rechazado. */
    fun descartar(cambio: CambioOperacion) {
        if (uid == null) return
        if (_cambios.value[cambio.id]?.estado == EstadoCambio.RECHAZADO) cambiarCambios(_cambios.value - cambio.id)
    }

    fun abrirDetalle(id: Int): Flow<OperacionEntity?> =
        todasLasOperaciones.map { lista -> lista.find { it.id == id } }

    private fun guardar(operacion: OperacionEntity): Task<Void>? {
        val actual = uid ?: return null
        val anterior = _operaciones.value.find { it.id == operacion.id }
        // Se apunta antes de escribir: la copia local cambia en cuanto se llama a set
        val cambio = CambioOperacion(TipoCambio.GUARDAR, operacion, anterior, instante = System.currentTimeMillis())
        cambiarCambios(_cambios.value.registrar(cambio))
        return seguir(actual, cambio, coleccion(actual).document(operacion.id.toString()).set(operacion.aMapa()))
    }

    /** Apunta cómo acaba la escritura, siempre que siga abierta la misma cuenta. */
    private fun seguir(cuenta: String, cambio: CambioOperacion, tarea: Task<Void>): Task<Void> = tarea
        .addOnSuccessListener {
            if (uid == cuenta) cambiarCambios(_cambios.value.confirmar(cambio))
            else almacen?.let { a -> a.escribir(cuenta, a.leer(cuenta).associateBy { it.id }.confirmar(cambio).values) }
        }
        .addOnFailureListener { error ->
            Log.w(TAG, "El servidor no aceptó el cambio de la operación", error)
            val motivo = motivo(error)
            if (uid == cuenta) cambiarCambios(_cambios.value.rechazar(cambio, motivo))
            else almacen?.let { a -> a.escribir(cuenta, a.leer(cuenta).associateBy { it.id }.rechazar(cambio, motivo).values) }
        }

    private fun motivo(error: Exception): String =
        if ((error as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) MOTIVO_SIN_CONFIRMAR
        else "No se ha podido subir"

    private fun cambiarCambios(nuevos: Map<Int, CambioOperacion>, guardar: Boolean = true) {
        _cambios.value = nuevos
        if (guardar) uid?.let { almacen?.escribir(it, nuevos.values) }
        recalcularEstados()
    }

    private fun recalcularEstados() {
        _estados.value = estadosSync(_cambios.value, _conEscrituraLocal.value)
        _rechazados.value = _cambios.value.values.filter { it.estado == EstadoCambio.RECHAZADO }.sortedByDescending { it.instante }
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
