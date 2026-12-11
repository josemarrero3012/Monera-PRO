package com.josemanuel.monera.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.josemanuel.monera.data.CuentaRepository
import com.josemanuel.monera.data.ResultadoCuenta
import com.josemanuel.monera.data.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de los formularios de inicio de sesión y registro. */
data class CuentaUiState(
    val cargando: Boolean = false,
    val error: String? = null
)

class CuentaViewModel(private val repositorio: CuentaRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CuentaUiState())
    val uiState: StateFlow<CuentaUiState> = _uiState.asStateFlow()

    val usuarioActual: StateFlow<Usuario?> = repositorio.usuarioActual

    fun haySesion(): Boolean = repositorio.haySesion()

    fun iniciarSesion(email: String, contrasena: String, onCorrecto: () -> Unit) {
        val error = when {
            email.isBlank() || contrasena.isEmpty() -> "Escribe tu correo y tu contraseña"
            else -> null
        }
        ejecutar(error, onCorrecto) { repositorio.iniciarSesion(email, contrasena) }
    }

    fun registrar(
        nombre: String,
        email: String,
        contrasena: String,
        repetirContrasena: String,
        onCorrecto: () -> Unit
    ) {
        val error = when {
            nombre.isBlank() -> "Escribe tu nombre"
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "El correo no es válido"
            contrasena.length < LONGITUD_MINIMA -> "La contraseña debe tener al menos $LONGITUD_MINIMA caracteres"
            contrasena != repetirContrasena -> "Las contraseñas no coinciden"
            else -> null
        }
        ejecutar(error, onCorrecto) { repositorio.registrar(nombre, email, contrasena) }
    }

    fun cerrarSesion() = repositorio.cerrarSesion()

    fun limpiarError() = _uiState.update { it.copy(error = null) }

    private fun ejecutar(
        errorValidacion: String?,
        onCorrecto: () -> Unit,
        accion: suspend () -> ResultadoCuenta
    ) {
        if (_uiState.value.cargando) return
        if (errorValidacion != null) {
            _uiState.value = CuentaUiState(error = errorValidacion)
            return
        }
        _uiState.value = CuentaUiState(cargando = true)
        viewModelScope.launch {
            when (val resultado = accion()) {
                ResultadoCuenta.Correcto -> {
                    _uiState.value = CuentaUiState()
                    onCorrecto()
                }
                is ResultadoCuenta.Error -> _uiState.value = CuentaUiState(error = resultado.mensaje)
            }
        }
    }

    private companion object {
        const val LONGITUD_MINIMA = 6
    }
}

class CuentaViewModelFactory(private val repositorio: CuentaRepository) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CuentaViewModel::class.java)) {
            return CuentaViewModel(repositorio) as T
        }
        throw IllegalArgumentException("Clase ViewModel no reconocida por la fábrica.")
    }
}
