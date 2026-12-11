package com.josemanuel.monera.ui.navigation

sealed class Ruta(val path: String) {

    object IniciarSesionScreen : Ruta("iniciar_sesion")

    object RegistroScreen : Ruta("registro")

    /** Formulario de perfil en tres pasos, justo después de crear la cuenta. */
    object CrearPerfilScreen : Ruta("crear_perfil")

    /** El mismo formulario, relleno, para cambiar el perfil desde Perfil. */
    object EditarPerfilScreen : Ruta("editar_perfil")

    object InicioScreen : Ruta("inicio")

    object BuscarCriptoScreen : Ruta("buscar")

    object DetalleCriptoScreen : Ruta("cripto/{cripto}") {
        fun crearRuta(cripto: String) = "cripto/$cripto"
    }

    /** Formulario de operación. Si recibe una cripto, aparece ya seleccionada. */
    object FormularioNuevaOperacionScreen : Ruta("formulario?cripto={cripto}") {
        fun crearRuta(cripto: String? = null) =
            if (cripto == null) "formulario" else "formulario?cripto=$cripto"
    }

    object PerfilScreen : Ruta("perfil")

    object AjustesScreen : Ruta("ajustes")

    object ListaOperacionesScreen : Ruta("operaciones")

    object DetalleScreen : Ruta("detalle/{operacionId}") {
        fun crearRuta(operacionId: Int) = "detalle/$operacionId"
    }
}
