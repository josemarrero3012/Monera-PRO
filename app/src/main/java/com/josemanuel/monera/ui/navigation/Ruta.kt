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

    /** Una cripto; con tramo=true enseña la cuenta del tramo elegido en Cartera, que es desde donde se abre. */
    object DetalleCriptoScreen : Ruta("cripto/{cripto}?tramo={tramo}") {
        fun crearRuta(cripto: String, tramo: Boolean = false) = if (tramo) "cripto/$cripto?tramo=true" else "cripto/$cripto"
    }

    /** Formulario de operación. Si recibe una cripto, aparece ya seleccionada. */
    object FormularioNuevaOperacionScreen : Ruta("formulario?cripto={cripto}&editar={editar}&saldo={saldo}&venta={venta}") {
        fun crearRuta(cripto: String? = null) =
            if (cripto == null) "formulario" else "formulario?cripto=$cripto"

        /** Para apuntar la compra que le falta a una venta, con la fecha de esa venta. */
        fun rutaCompra(cripto: String, venta: Long?) = crearRuta(cripto) + venta?.let { "&venta=$it" }.orEmpty()

        /** Para registrar lo que ya se tenía. */
        fun rutaSaldo() = "formulario?saldo=true"

        /** El mismo formulario, relleno con una operación para editarla. */
        fun rutaEditar(id: String) = "formulario?editar=$id"
    }

    object PerfilScreen : Ruta("perfil")

    object AjustesScreen : Ruta("ajustes")

    /** Elegir el tema. Con bienvenida=true es el último paso al crear la cuenta; si no, se abre desde Ajustes. */
    object ElegirTemaScreen : Ruta("tema?bienvenida={bienvenida}") {
        fun crearRuta(bienvenida: Boolean = false) = if (bienvenida) "tema?bienvenida=true" else "tema"
    }

    /** Mis operaciones. Con una cripto, se abre filtrada por ella (desde su detalle). */
    object ListaOperacionesScreen : Ruta("operaciones?cripto={cripto}") {
        fun crearRuta(cripto: String? = null) = if (cripto == null) "operaciones" else "operaciones?cripto=$cripto"
    }

    object DetalleScreen : Ruta("detalle/{operacionId}") {
        fun crearRuta(operacionId: String) = "detalle/$operacionId"
    }

    object AmigosScreen : Ruta("amigos?pestana={pestana}") {
        fun crearRuta(novedades: Boolean = false) = if (novedades) "amigos?pestana=1" else "amigos"
    }

    object AmigoPerfilScreen : Ruta("amigo/{uid}") {
        fun crearRuta(uid: String) = "amigo/$uid"
    }

    object PrivacidadScreen : Ruta("privacidad")

    /** Correo y contraseña de la cuenta. */
    object CuentaScreen : Ruta("cuenta")

    /** Contraseña olvidada, con el correo que ya se hubiera escrito al entrar. */
    object RecuperarContrasenaScreen : Ruta("recuperar?correo={correo}") {
        fun crearRuta(correo: String) = "recuperar?correo=${android.net.Uri.encode(correo.trim())}"
    }

    /** «¿Y si…?»: tu dinero repartido como un amigo. */
    object YSiScreen : Ruta("ysi?amigo={amigo}") {
        fun crearRuta(amigo: String? = null) = if (amigo == null) "ysi" else "ysi?amigo=$amigo"
    }

    object EarnScreen : Ruta("earn")

    object NuevoStakingScreen : Ruta("earn/nuevo")

    object DetalleStakingScreen : Ruta("earn/staking/{id}") {
        fun crearRuta(id: String) = "earn/staking/$id"
    }

    /** Contacto con el desarrollador; con staking=true se abre en «Añadir un staking». */
    object ContactoScreen : Ruta("contacto?staking={staking}") {
        fun crearRuta(staking: Boolean = false) = if (staking) "contacto?staking=true" else "contacto"
    }

    /** Mis alertas: las que vigilan y las que ya avisaron. */
    object AlertasScreen : Ruta("alertas")

    /** Nueva alerta; con una cripto o un staking, aparece ya elegido. */
    object NuevaAlertaScreen : Ruta("alertas/nueva?cripto={cripto}&staking={staking}") {
        fun crearRuta(cripto: String? = null, staking: String? = null) = when {
            cripto != null -> "alertas/nueva?cripto=$cripto"
            staking != null -> "alertas/nueva?staking=$staking"
            else -> "alertas/nueva"
        }
    }
}
