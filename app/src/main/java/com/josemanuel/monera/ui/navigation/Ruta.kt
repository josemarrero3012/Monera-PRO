package com.josemanuel.monera.ui.navigation

sealed class Ruta(val path: String) {

    object IniciarSesionScreen : Ruta("iniciar_sesion")

    object RegistroScreen : Ruta("registro")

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
