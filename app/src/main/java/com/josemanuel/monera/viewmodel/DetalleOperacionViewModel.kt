package com.josemanuel.monera.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.OperacionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetalleUiState {
    object Cargando : DetalleUiState
    data class Exito(val operacion: OperacionEntity) : DetalleUiState
    data class Error(val mensaje: String) : DetalleUiState
}

class DetalleOperacionViewModel(private val repositorio: OperacionRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<DetalleUiState>(DetalleUiState.Cargando)

    val uiState: StateFlow<DetalleUiState> = _uiState.asStateFlow()

    fun cargarDetalle(operacionId: String) {
        viewModelScope.launch {
            _uiState.value = DetalleUiState.Cargando

            repositorio.abrirDetalle(operacionId).collect { operacion ->
                _uiState.value = if (operacion != null) {
                    DetalleUiState.Exito(operacion)
                } else {
                    DetalleUiState.Error("Operación no encontrada")
                }
            }
        }
    }

    fun eliminar(operacion: OperacionEntity) {
        viewModelScope.launch { repositorio.eliminar(operacion) }
    }
}
