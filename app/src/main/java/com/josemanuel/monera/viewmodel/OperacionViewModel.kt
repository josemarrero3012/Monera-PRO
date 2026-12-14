package com.josemanuel.monera.viewmodel

import com.josemanuel.monera.data.MotorFinanciero
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.josemanuel.monera.data.FECHA_DESCONOCIDA
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.OperacionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OperacionViewModel(private val repositorio: OperacionRepository) : ViewModel() {
    val listaOperaciones: StateFlow<List<OperacionEntity>> = repositorio.todasLasOperaciones
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** true cuando ya se conocen las operaciones de la cuenta, no solo la lista vacía del arranque. */
    val operacionesCargadas: StateFlow<Boolean> = repositorio.cargadas

    fun insertarOperacion(nombreCriptomoneda: String, importeEuros: Double, precioUnidad: Double, fecha: Long, esVenta: Boolean, comisionEuros: Double = 0.0, nota: String? = null, unidadesIndicadas: Double? = null) {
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
            repositorio.insertar(nuevaOperacion)
        }
    }

    /**
     * Guarda un saldo inicial: unidades que el usuario ya tenía. Si no indica el precio medio,
     * se toma el precio de mercado de este momento como coste de referencia.
     */
    fun insertarSaldoInicial(nombreCriptomoneda: String, unidades: Double, precioMedio: Double?, precioMercado: Double?, fecha: Long?, id: Int = 0) {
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
            repositorio.insertar(saldo)
        }
    }

    fun actualizarOperacion(id: Int, nombreCriptomoneda: String, importeEuros: Double, precioUnidad: Double, fecha: Long, esVenta: Boolean, comisionEuros: Double = 0.0, nota: String? = null, unidadesIndicadas: Double? = null) {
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
            repositorio.actualizar(operacionEditada)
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
