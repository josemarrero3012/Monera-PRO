package com.josemanuel.monera.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.josemanuel.monera.data.remote.MercadoRepository
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.SeriePrecios
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/** Estado del histórico de precios de una cripto para un periodo largo. */
sealed interface EstadoHistorico {
    data object Cargando : EstadoHistorico
    data class Listo(val serie: SeriePrecios) : EstadoHistorico
    data object Error : EstadoHistorico
}

/** Clave de un histórico en [MercadoViewModel.historicos]. */
fun claveHistorico(idCoinGecko: String, dias: Int) = "$idCoinGecko@$dias"

sealed interface MercadoUiState {
    object Cargando : MercadoUiState
    data class Exito(val monedas: List<MonedaMercado>, val actualizado: Long) : MercadoUiState
    data class Error(val mensaje: String) : MercadoUiState
}

class MercadoViewModel(private val repositorio: MercadoRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<MercadoUiState>(MercadoUiState.Cargando)
    val uiState: StateFlow<MercadoUiState> = _uiState.asStateFlow()

    init {
        // Actualiza los precios periódicamente para que el patrimonio se muestre en tiempo real
        viewModelScope.launch {
            while (isActive) {
                cargar()
                delay(INTERVALO_ACTUALIZACION_MS)
            }
        }
    }

    fun cargarMonedas() {
        viewModelScope.launch { cargar() }
    }

    /** Históricos de 1 mes y 1 año por «idCoinGecko@días». */
    private val _historicos = MutableStateFlow<Map<String, EstadoHistorico>>(emptyMap())
    val historicos: StateFlow<Map<String, EstadoHistorico>> = _historicos.asStateFlow()

    /**
     * Pide los históricos de [dias] días de las criptos que falten. Los que ya están cargados o cargándose
     * no se piden otra vez (el repositorio además los guarda en caché).
     */
    fun cargarHistoricos(ids: Collection<String>, dias: Int) {
        val pendientes = ids.distinct().filter { id ->
            when (_historicos.value[claveHistorico(id, dias)]) {
                is EstadoHistorico.Listo, EstadoHistorico.Cargando -> false
                else -> true
            }
        }
        if (pendientes.isEmpty()) return
        _historicos.update { actual -> actual + pendientes.associate { claveHistorico(it, dias) to EstadoHistorico.Cargando } }
        viewModelScope.launch {
            pendientes.forEach { id ->
                val estado = try {
                    EstadoHistorico.Listo(repositorio.grafica(id, dias))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    EstadoHistorico.Error
                }
                _historicos.update { it + (claveHistorico(id, dias) to estado) }
            }
        }
    }

    private suspend fun cargar() {
        val hayDatos = _uiState.value is MercadoUiState.Exito
        if (!hayDatos) _uiState.value = MercadoUiState.Cargando
        try {
            val monedas = repositorio.obtenerMonedas()
            _uiState.value = MercadoUiState.Exito(monedas, System.currentTimeMillis())
        } catch (e: IOException) {
            // Si ya hay precios, se mantienen los últimos en lugar de mostrar un error
            if (!hayDatos) _uiState.value = MercadoUiState.Error("Sin conexión a Internet")
        } catch (e: HttpException) {
            if (!hayDatos) _uiState.value = MercadoUiState.Error("Error HTTP (${e.code()})")
        }
    }

    private companion object {
        const val INTERVALO_ACTUALIZACION_MS = 60_000L
    }
}
