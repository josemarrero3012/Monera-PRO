package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.OperacionEntity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.josemanuel.monera.viewmodel.DetalleOperacionViewModel
import com.josemanuel.monera.viewmodel.DetalleUiState

/** El detalle de una operación (DetalleOperacion, común en :ui) leído del ViewModel de Android. */
@Composable
fun DetalleOperacionScreen(
    operacionId: String,
    viewModel: DetalleOperacionViewModel,
    onVolver: () -> Unit,
    onEditar: (String) -> Unit,
    onEliminada: (OperacionEntity) -> Unit = {}
) {
    LaunchedEffect(operacionId) { viewModel.cargarDetalle(operacionId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DetalleOperacion(
        operacion = (uiState as? DetalleUiState.Exito)?.operacion,
        onVolver = onVolver,
        onEditar = onEditar,
        onEliminar = {
            viewModel.eliminar(it)
            onEliminada(it)
        },
        error = (uiState as? DetalleUiState.Error)?.mensaje
    )
}
