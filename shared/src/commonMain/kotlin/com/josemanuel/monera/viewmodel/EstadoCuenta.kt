package com.josemanuel.monera.viewmodel

/** Estado de las pantallas de entrar y registrarse: si está esperando a Firebase y el error que enseñar. */
data class CuentaUiState(
    val cargando: Boolean = false,
    val error: String? = null
)
