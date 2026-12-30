package com.josemanuel.monera.viewmodel

import androidx.lifecycle.ViewModel
import com.josemanuel.monera.data.remote.mensajeMercado
import com.josemanuel.monera.data.remote.MercadoRepository
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.SeriePrecios
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.josemanuel.monera.data.remote.Cotizacion

class MercadoViewModel(private val repositorio: MercadoRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<MercadoUiState>(MercadoUiState.Cargando)
    val uiState: StateFlow<MercadoUiState> = _uiState.asStateFlow()

    suspend fun actualizarMientrasVisible() {
        while (true) {
            cargar()
            delay(INTERVALO_ACTUALIZACION_MS)
        }
    }

    /** Históricos de 1 mes, 1 año y 5 años por «idCoinGecko@días». */
    private val _historicos = MutableStateFlow<Map<String, EstadoHistorico>>(emptyMap())
    val historicos: StateFlow<Map<String, EstadoHistorico>> = _historicos.asStateFlow()

    // La pantalla cancela su petición al cambiar de periodo, salir o recuperar la red.
    suspend fun cargarHistoricos(ids: Collection<String>, dias: Int) {
        val claves = ids.distinct().associateWith { claveHistorico(it, dias) }
        _historicos.update { actual -> actual + claves.values
            .filter { actual[it] !is EstadoHistorico.Listo }.associateWith { EstadoHistorico.Cargando } }
        for ((id, clave) in claves) {
            fun publicar(c: Cotizacion<SeriePrecios>) {
                val estado = EstadoHistorico.Listo(c.datos, c.fecha.takeIf { c.aviso != null })
                _historicos.update { it + (clave to estado) }
            }
            try {
                publicar(repositorio.grafica(id, dias, ::publicar))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Un fallo (p. ej. CoinGecko cortando con 429) no borra un histórico bueno que ya hubiera
                _historicos.update { it + (clave to (it[clave] as? EstadoHistorico.Listo ?: EstadoHistorico.Error)) }
            }
        }
    }

    /** Precios exactos de los extremos de los tramos, por su instante. */
    private val _preciosDia = MutableStateFlow<Map<Long, EstadoPreciosDia>>(emptyMap())
    val preciosDia: StateFlow<Map<Long, EstadoPreciosDia>> = _preciosDia.asStateFlow()
    private val pedidasDia = mutableMapOf<Long, Set<String>>()

    /** Una petición por instante, con todas las criptos a la vez. */
    suspend fun cargarPreciosDia(ids: Set<String>, instantes: Collection<Long>) {
        for (t in instantes) {
            val previo = _preciosDia.value[t] as? EstadoPreciosDia.Listo
            if (previo != null && pedidasDia[t].orEmpty().containsAll(ids)) continue
            if (previo == null) _preciosDia.update { it + (t to EstadoPreciosDia.Cargando) }
            try {
                val precios = repositorio.preciosEn(ids, t)
                pedidasDia[t] = ids
                _preciosDia.update { it + (t to EstadoPreciosDia.Listo(precios)) }
            } catch (e: CancellationException) {
                if (previo == null) _preciosDia.update { it - t }
                throw e
            } catch (_: Exception) {
                _preciosDia.update { it + (t to (previo ?: EstadoPreciosDia.Error)) }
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
            publicar(repositorio.obtenerMonedas {
                if (!hayDatos || (_uiState.value as? MercadoUiState.Exito)?.aviso != null) publicar(it)
            })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val mensaje = mensajeMercado(e)
            _uiState.update { (it as? MercadoUiState.Exito)?.copy(aviso = mensaje) ?: MercadoUiState.Error(mensaje) }
        }
    }

    private companion object {
        const val INTERVALO_ACTUALIZACION_MS = 60_000L
    }
}
