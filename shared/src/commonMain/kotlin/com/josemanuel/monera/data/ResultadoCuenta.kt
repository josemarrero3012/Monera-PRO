package com.josemanuel.monera.data

/** Resultado de registrarse, iniciar sesión o guardar el perfil. */
sealed interface ResultadoCuenta {
    data object Correcto : ResultadoCuenta
    data class Error(val mensaje: String) : ResultadoCuenta
}

/** Qué hacer con la foto de perfil (fotosPerfil/{uid}) al guardar el perfil. */
sealed interface CambioFoto {
    data object SinCambios : CambioFoto
    data object Borrar : CambioFoto
    class Nueva(val jpeg: ByteArray) : CambioFoto
}
