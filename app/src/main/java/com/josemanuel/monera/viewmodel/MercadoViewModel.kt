package com.josemanuel.monera.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.josemanuel.monera.data.remote.MercadoRepository
import com.josemanuel.monera.data.remote.MonedaMercado
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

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
