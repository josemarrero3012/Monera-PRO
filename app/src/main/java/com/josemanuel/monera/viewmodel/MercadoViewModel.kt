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
import kotlinx.coroutines.launch
import com.josemanuel.monera.data.remote.Cotizacion
import java.io.IOException

/** Estado del histórico de precios de una cripto para un periodo largo. */
sealed interface EstadoHistorico {
    data object Cargando : EstadoHistorico
    data class Listo(val serie: SeriePrecios, val copia: Long? = null) : EstadoHistorico
    data object Error : EstadoHistorico
}

/** Clave de un histórico en [MercadoViewModel.historicos]. */
fun claveHistorico(idCoinGecko: String, dias: Int) = "$idCoinGecko@$dias"

sealed interface MercadoUiState {
    object Cargando : MercadoUiState
    data class Exito(val monedas: List<MonedaMercado>, val actualizado: Long, val aviso: String? = null) : MercadoUiState
    data class Error(val mensaje: String) : MercadoUiState
}

class MercadoViewModel(private val repositorio: MercadoRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<MercadoUiState>(MercadoUiState.Cargando)
    val uiState: StateFlow<MercadoUiState> = _uiState.asStateFlow()

    suspend fun actualizarMientrasVisible() {
        while (true) {
            cargar()
            delay(INTERVALO_ACTUALIZACION_MS)
        }
    }

    fun cargarMonedas() {
        viewModelScope.launch { cargar() }
    }

    /** Históricos de 1 mes, 1 año y 5 años por «idCoinGecko@días». */
    private val _historicos = MutableStateFlow<Map<String, EstadoHistorico>>(emptyMap())
    val historicos: StateFlow<Map<String, EstadoHistorico>> = _historicos.asStateFlow()

    private val cargando = mutableSetOf<String>()

    fun cargarHistoricos(ids: Collection<String>, dias: Int) {
        val pendientes = ids.distinct().filter { id ->
            cargando.add(claveHistorico(id, dias))
        }
        if (pendientes.isEmpty()) return
        _historicos.update { actual -> actual + pendientes.map { claveHistorico(it, dias) }
            .filter { actual[it] !is EstadoHistorico.Listo }.associateWith { EstadoHistorico.Cargando } }
        viewModelScope.launch {
            pendientes.forEach { id ->
                val clave = claveHistorico(id, dias)
                fun publicar(c: Cotizacion<SeriePrecios>) {
                    val estado = EstadoHistorico.Listo(c.datos, c.fecha.takeIf { c.aviso != null })
                    _historicos.update { it + (clave to estado) }
                }
                try {
                    publicar(repositorio.grafica(id, dias, ::publicar))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _historicos.update { it + (clave to EstadoHistorico.Error) }
                } finally {
                    cargando.remove(clave)
                }
            }
        }
    }

    private suspend fun cargar() {
        val hayDatos = _uiState.value is MercadoUiState.Exito
        if (!hayDatos) _uiState.value = MercadoUiState.Cargando
        fun publicar(c: Cotizacion<Array<MonedaMercado>>) {
            _uiState.value = MercadoUiState.Exito(c.datos.toList(), c.fecha, c.aviso)
        }
        try {
            publicar(repositorio.obtenerMonedas { if (!hayDatos) publicar(it) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val mensaje = when {
                e is IOException && e.message == "Esperando wifi" -> "Esperando wifi"
                e is IOException -> "Sin conexión a Internet"
                else -> "No se pudo actualizar el mercado"
            }
            _uiState.update { (it as? MercadoUiState.Exito)?.copy(aviso = mensaje) ?: MercadoUiState.Error(mensaje) }
        }
    }

    private companion object {
        const val INTERVALO_ACTUALIZACION_MS = 60_000L
    }
}
