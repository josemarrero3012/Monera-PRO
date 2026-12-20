package com.josemanuel.monera.viewmodel

import com.josemanuel.monera.data.MotorFinanciero
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.tasks.Task
import com.josemanuel.monera.data.CambioOperacion
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.EstadoSync
import com.josemanuel.monera.data.FECHA_DESCONOCIDA
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.OperacionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Cómo acabó un guardado, para avisar con la verdad (B1). */
enum class ResultadoGuardado {
    /** El servidor lo aceptó. */
    SUBIDO,
    /** Está en el móvil y se subirá solo cuando haya conexión. */
    EN_EL_MOVIL,
    /** El servidor no lo aceptó (o no hay sesión). Queda en «No se ha guardado» para reintentar. */
    RECHAZADO
}

/** Lo que se espera al servidor antes de decir «guardado en el móvil». */
private const val ESPERA_SERVIDOR_MS = 3_000L

/** Espera a la respuesta del servidor como mucho [espera] ms. */
internal suspend fun Task<Void>?.resultado(espera: Long = ESPERA_SERVIDOR_MS): ResultadoGuardado {
    val tarea = this ?: return ResultadoGuardado.RECHAZADO
    val aceptada = withTimeoutOrNull(espera) {
        suspendCancellableCoroutine { continuacion ->
            tarea.addOnCompleteListener { if (continuacion.isActive) continuacion.resume(it.isSuccessful) }
        }
    }
    return when (aceptada) {
        true -> ResultadoGuardado.SUBIDO
        false -> ResultadoGuardado.RECHAZADO
        null -> ResultadoGuardado.EN_EL_MOVIL
    }
}

class OperacionViewModel(private val repositorio: OperacionRepository) : ViewModel() {
    val listaOperaciones: StateFlow<List<OperacionEntity>> = repositorio.todasLasOperaciones
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** true cuando ya se conocen las operaciones de la cuenta, no solo la lista vacía del arranque. */
    val operacionesCargadas: StateFlow<Boolean> = repositorio.cargadas

    /** Cargando, lista o error al leer las operaciones. */
    val carga: StateFlow<EstadoCarga> = repositorio.carga

    /** Operaciones pendientes de subir o rechazadas, por id. */
    val estados: StateFlow<Map<Int, EstadoSync>> = repositorio.estados

    /** Cambios que el servidor no aceptó, con lo que escribió el usuario. */
    val rechazados: StateFlow<List<CambioOperacion>> = repositorio.rechazados

    fun reintentar(cambio: CambioOperacion, onResultado: (ResultadoGuardado) -> Unit = {}) {
        viewModelScope.launch { onResultado(repositorio.reintentar(cambio).resultado()) }
    }

    fun descartar(cambio: CambioOperacion) = repositorio.descartar(cambio)

    fun insertarOperacion(nombreCriptomoneda: String, importeEuros: Double, precioUnidad: Double, fecha: Long, esVenta: Boolean, comisionEuros: Double = 0.0, nota: String? = null, unidadesIndicadas: Double? = null, onResultado: (ResultadoGuardado) -> Unit = {}) {
        viewModelScope.launch {
            val calculoTotalUnidades = unidadesIndicadas ?: MotorFinanciero.unidades(importeEuros, precioUnidad)
            val nuevaOperacion = OperacionEntity(
                nombreCriptomoneda = nombreCriptomoneda,
                importeEuros = importeEuros,
                precioUnidad = precioUnidad,
                fecha = fecha,
                esVenta = esVenta,
                totalUnidades = calculoTotalUnidades,
                comisionEuros = comisionEuros,
                nota = nota?.trim()?.takeIf { it.isNotEmpty() }
            )
            onResultado(repositorio.insertar(nuevaOperacion).resultado())
        }
    }

    /**
     * Guarda un saldo inicial: unidades que el usuario ya tenía. Si no indica el precio medio,
     * se toma el precio de mercado de este momento como coste de referencia.
     */
    fun insertarSaldoInicial(nombreCriptomoneda: String, unidades: Double, precioMedio: Double?, precioMercado: Double?, fecha: Long?, id: Int = 0, onResultado: (ResultadoGuardado) -> Unit = {}) {
        viewModelScope.launch {
            val precio = precioMedio ?: precioMercado ?: 0.0
            val saldo = OperacionEntity(
                id = id,
                nombreCriptomoneda = nombreCriptomoneda,
                importeEuros = MotorFinanciero.producto(unidades, precio),
                precioUnidad = precio,
                fecha = fecha ?: FECHA_DESCONOCIDA,
                esVenta = false,
                totalUnidades = unidades,
                esSaldoInicial = true,
                precioMedioConocido = precioMedio != null
            )
            onResultado(repositorio.insertar(saldo).resultado())
        }
    }

    fun actualizarOperacion(id: Int, nombreCriptomoneda: String, importeEuros: Double, precioUnidad: Double, fecha: Long, esVenta: Boolean, comisionEuros: Double = 0.0, nota: String? = null, unidadesIndicadas: Double? = null, onResultado: (ResultadoGuardado) -> Unit = {}) {
        viewModelScope.launch {
            val calculoTotalUnidades = unidadesIndicadas ?: MotorFinanciero.unidades(importeEuros, precioUnidad)
            val operacionEditada = OperacionEntity(
                id = id,
                nombreCriptomoneda = nombreCriptomoneda,
                importeEuros = importeEuros,
                precioUnidad = precioUnidad,
                fecha = fecha,
                esVenta = esVenta,
                totalUnidades = calculoTotalUnidades,
                comisionEuros = comisionEuros,
                nota = nota?.trim()?.takeIf { it.isNotEmpty() }
            )
            onResultado(repositorio.actualizar(operacionEditada).resultado())
        }
    }

    fun eliminarOperacion(operacion: OperacionEntity) {
        viewModelScope.launch {
            repositorio.eliminar(operacion)
        }
    }

    fun abrirDetalle(id: Int): Flow<OperacionEntity?> {
        return repositorio.abrirDetalle(id)
    }
}
