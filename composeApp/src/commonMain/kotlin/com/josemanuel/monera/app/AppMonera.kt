package com.josemanuel.monera.app

import com.josemanuel.monera.data.idsSinPrecio
import com.josemanuel.monera.data.preciosDeEntonces
import kotlinx.coroutines.delay
import com.josemanuel.monera.ui.components.LocalCampoNativo
import com.josemanuel.monera.ui.screens.nombreFicheroOperaciones
import com.josemanuel.monera.ui.screens.operacionesEnCsv
import com.josemanuel.monera.ui.screens.CUENTA_ELIMINADA
import com.josemanuel.monera.ui.screens.fechaMercado
import com.josemanuel.monera.ui.screens.AvisoMercado
import com.josemanuel.monera.data.alertas.paraRestaurar
import com.josemanuel.monera.data.alertas.avisosSinVer
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.ui.screens.NotaAvisos
import com.josemanuel.monera.ui.screens.AlertasSinVer
import com.josemanuel.monera.ui.components.PreguntaCambiosSinGuardar
import com.josemanuel.monera.ui.components.LocalCambiosSinGuardar
import com.josemanuel.monera.ui.components.CambiosSinGuardar
import com.josemanuel.monera.ui.components.AccionAviso
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.FichaCripto
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.ResultadoCuenta
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DatosAlertas
import com.josemanuel.monera.data.amigos.ResumenRepository
import com.josemanuel.monera.data.amigos.calcularEstadisticas
import com.josemanuel.monera.data.amigos.semanaDe
import com.josemanuel.monera.data.claveCartera
import com.josemanuel.monera.data.contacto.TipoMensaje
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.errorRegistro
import com.josemanuel.monera.data.posiciones
import com.josemanuel.monera.data.posicionesConEarn
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.Aviso
import com.josemanuel.monera.ui.components.AvisoHost
import com.josemanuel.monera.ui.components.BarraMonera
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.LocalCambiarImportesOcultos
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.LocalMarco
import com.josemanuel.monera.ui.components.Marco
import com.josemanuel.monera.ui.components.PasoPantalla
import com.josemanuel.monera.ui.components.SeccionMovil
import com.josemanuel.monera.ui.components.mostrarAviso
import com.josemanuel.monera.ui.components.movimientoReducido
import com.josemanuel.monera.ui.escritorio.AlertasEscritorio
import com.josemanuel.monera.ui.escritorio.AmigosEscritorio
import com.josemanuel.monera.ui.escritorio.CarteraEscritorio
import com.josemanuel.monera.ui.escritorio.DetalleCriptoEscritorio
import com.josemanuel.monera.ui.escritorio.DialogoEscritorio
import com.josemanuel.monera.ui.escritorio.EarnEscritorio
import com.josemanuel.monera.ui.escritorio.MenuLateral
import com.josemanuel.monera.ui.escritorio.MercadoEscritorio
import com.josemanuel.monera.ui.escritorio.OperacionesEscritorio
import com.josemanuel.monera.ui.escritorio.PerfilEscritorio
import com.josemanuel.monera.ui.escritorio.Seccion
import com.josemanuel.monera.ui.screens.AjustesScreen
import com.josemanuel.monera.ui.screens.AlertasScreen
import com.josemanuel.monera.ui.screens.AmigoPerfilScreen
import com.josemanuel.monera.ui.screens.AmigosScreen
import com.josemanuel.monera.ui.screens.BuscarCriptoScreen
import com.josemanuel.monera.ui.screens.ContactoScreen
import com.josemanuel.monera.ui.screens.CrearPerfilScreen
import com.josemanuel.monera.ui.screens.CuentaScreen
import com.josemanuel.monera.ui.screens.DetalleCriptoScreen
import com.josemanuel.monera.ui.screens.DetalleOperacion
import com.josemanuel.monera.ui.screens.DetalleStakingScreen
import com.josemanuel.monera.ui.screens.EarnScreen
import com.josemanuel.monera.ui.screens.ElegirTemaScreen
import com.josemanuel.monera.ui.screens.FormularioNuevaOperacion
import com.josemanuel.monera.ui.screens.IniciarSesionScreen
import com.josemanuel.monera.ui.screens.InicioScreen
import com.josemanuel.monera.ui.screens.ListaOperaciones
import com.josemanuel.monera.ui.screens.LocalRecarga
import com.josemanuel.monera.ui.screens.NuevaAlertaScreen
import com.josemanuel.monera.ui.screens.NuevoStakingScreen
import com.josemanuel.monera.ui.screens.PerfilScreen
import com.josemanuel.monera.ui.screens.PrivacidadScreen
import com.josemanuel.monera.ui.screens.RecuperarContrasenaScreen
import com.josemanuel.monera.ui.screens.RegistroScreen
import com.josemanuel.monera.ui.screens.ResumenScreen
import com.josemanuel.monera.ui.screens.VerificarCorreoScreen
import com.josemanuel.monera.ui.screens.YSiScreen
import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.ui.screens.calcularSemanaCartera
import com.josemanuel.monera.ui.screens.datosSemana
import com.josemanuel.monera.ui.screens.formatearUnidades
import com.josemanuel.monera.ui.screens.inicioSemana
import com.josemanuel.monera.ui.screens.tituloAlerta
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.ui.theme.TemaMonera
import com.josemanuel.monera.viewmodel.CuentaUiState
import com.josemanuel.monera.viewmodel.FormularioPerfil
import com.josemanuel.monera.viewmodel.MercadoUiState
import com.josemanuel.monera.viewmodel.ResultadoGuardado
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** La app de iPhone y de la web: si no hay sesión, entrar; si la hay, la Cartera. Mismo tema que Android. */
@Composable
fun AppMonera() {
    var tema by remember { mutableStateOf(TemaMonera.desdeId(temaGuardado())) }
    // Como Android: el modo oscuro se elige en el perfil; mientras no se toque, se sigue al iPhone
    var modoOscuroElegido by remember { mutableStateOf(modoOscuroGuardado()) }
    val modoOscuro = modoOscuroElegido ?: isSystemInDarkTheme()
    // El ojo de Cartera: oculta los importes en toda la app y se recuerda al volver a abrirla, como en Android
    var importesOcultos by remember { mutableStateOf(importesOcultosGuardados()) }
    MoneraTheme(darkTheme = modoOscuro, tema = tema) {
        CompositionLocalProvider(
            LocalImportesOcultos provides importesOcultos,
            LocalCambiarImportesOcultos provides {
                importesOcultos = !importesOcultos
                guardarImportesOcultos(importesOcultos)
            }
        ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // Los correos de la cuenta (confirmar, contraseña nueva, cambio de correo) salen en español
            val auth = remember { Firebase.auth.apply { languageCode = "es" } }
            val usuario by auth.authStateChanged.collectAsState(auth.currentUser)
            val uid = usuario?.uid
            var eliminando by remember { mutableStateOf(false) }
            if (uid == null) {
                PantallaEntrar(nota = CUENTA_ELIMINADA.takeIf { eliminando }, alEntrar = { eliminando = false })
            } else {
                PantallaPrincipal(
                    uid, tema, eliminando, { eliminando = it },
                    onCambiarTema = { elegido ->
                        tema = elegido
                        guardarTema(elegido.name)
                    },
                    modoOscuro = modoOscuro,
                    onModoOscuroChange = { activo ->
                        modoOscuroElegido = activo
                        guardarModoOscuro(activo)
                    }
                )
            }
        }
        }
    }
}

/** Desde este tamaño (ordenador, tableta en horizontal) se usa la interfaz de escritorio, con menú lateral. */
private val ANCHO_ESCRITORIO = 900.dp
private val ALTO_ESCRITORIO = 560.dp
/** Correo y contraseña, en una columna centrada. */
private val ANCHO_ACCESO = 460.dp
/** Formularios y fichas pequeñas, en ordenador: se abren sobre lo que estabas viendo. */
private val ANCHO_DIALOGO = 560.dp
private val ALTO_DIALOGO = 780.dp
private val ALTO_FICHA = 600.dp
/** Las pantallas están pensadas para un móvil: más anchas que esto se leen peor. */
private val ANCHO_CONTENIDO = 680.dp

/** Lo que tiene algo escrito que se perdería al abrir otra cosa. */
private val Pantalla.esFormulario: Boolean
    get() = this is Pantalla.NuevaOperacion || this is Pantalla.NuevaAlerta || this is Pantalla.Contacto ||
        this == Pantalla.NuevoStaking || this == Pantalla.EditarPerfil || this == Pantalla.Cuenta

/** Lo que en ordenador se abre en un diálogo, encima de la pantalla en la que estabas. */
private val Pantalla.esDialogo: Boolean
    get() = esFormulario || this is Pantalla.DetalleOperacion || this is Pantalla.DetalleStaking

/** El sitio del menú lateral al que pertenece una pantalla; null si es del perfil o de los ajustes. */
private val Pantalla.seccion: Seccion?
    get() = when (this) {
        Pantalla.Cartera -> Seccion.CARTERA
        Pantalla.Buscar -> Seccion.MERCADO
        is Pantalla.Historial -> Seccion.OPERACIONES
        Pantalla.Earn -> Seccion.EARN
        Pantalla.Resumen -> Seccion.RESUMEN
        Pantalla.Alertas -> Seccion.ALERTAS
        is Pantalla.Amigos, is Pantalla.AmigoPerfil, is Pantalla.YSi -> Seccion.AMIGOS
        else -> null
    }

private val Seccion.pantalla: Pantalla
    get() = when (this) {
        Seccion.CARTERA -> Pantalla.Cartera
        Seccion.MERCADO -> Pantalla.Buscar
        Seccion.OPERACIONES -> Pantalla.Historial(null)
        Seccion.EARN -> Pantalla.Earn
        Seccion.RESUMEN -> Pantalla.Resumen
        Seccion.ALERTAS -> Pantalla.Alertas
        Seccion.AMIGOS -> Pantalla.Amigos()
    }

private val Pantalla.enColumna: Boolean
    get() = this == Pantalla.Privacidad || this == Pantalla.Ajustes || this is Pantalla.YSi

private val PANTALLAS_PERFIL = listOf(Pantalla.Perfil, Pantalla.Ajustes, Pantalla.Privacidad, Pantalla.Tema)

/** Clave del estado guardado de una pantalla según su sitio en la pila. */
private fun claveDePantalla(indice: Int, pantalla: Pantalla): String = "$indice:$pantalla"

/** Lo que enseña el móvil en cada momento, para animar el paso de una pantalla a otra. */
private data class Destino(val clave: String, val pantalla: Pantalla?, val profundidad: Int, val seccion: SeccionMovil?)

/** La pantalla de cada sitio de la barra inferior. */
private val SeccionMovil.pantalla: Pantalla
    get() = when (this) {
        SeccionMovil.CARTERA -> Pantalla.Cartera
        SeccionMovil.MERCADO -> Pantalla.Buscar
        SeccionMovil.SEMANA -> Pantalla.Resumen
        SeccionMovil.PERFIL -> Pantalla.Perfil
    }

/** La sección abierta, o null si se está dentro de otra pantalla (entonces no hay barra, sino «volver»). */
private val List<Pantalla>.seccionMovil: SeccionMovil?
    get() = if (size > 2) null else SeccionMovil.entries.find { it.pantalla == last() }

/** Aquí no hay notificaciones con la app cerrada: se dice antes de crear la alerta, no después. */
private const val DONDE_AVISA = "Aquí verás el aviso al abrir Monera. Con la app cerrada, solo llega a tus móviles Android."

/** Pantallas con sesión abierta; la última de la pila es la que se ve. */
private sealed interface Pantalla {
    data object Cartera : Pantalla
    data object Buscar : Pantalla

    /** Mercado abierto por las que sigues, desde Perfil. */
    data object Siguiendo : Pantalla
    data class Detalle(val cripto: Criptomoneda) : Pantalla
    data object Tema : Pantalla
    /** Último paso de la bienvenida tras crear el perfil, como en Android. */
    data object TemaBienvenida : Pantalla
    data object EditarPerfil : Pantalla
    /** Nueva operación, con la cripto ya elegida si se abre desde su detalle. */
    data class NuevaOperacion(val cripto: Criptomoneda?, val editar: String? = null, val saldo: Boolean = false, val ventaSinCompra: Long? = null) : Pantalla
    data object Earn : Pantalla
    /** Mis operaciones, filtradas por una cripto si se abre desde su detalle. */
    data class Historial(val cripto: Criptomoneda?) : Pantalla
    data class DetalleOperacion(val id: String) : Pantalla
    data object Alertas : Pantalla
    /** Nueva alerta, ya apuntando a una cripto o a un staking si se abre desde su detalle. */
    data class NuevaAlerta(val cripto: Criptomoneda? = null, val staking: String? = null) : Pantalla
    data object NuevoStaking : Pantalla
    data class DetalleStaking(val id: String) : Pantalla
    data object Perfil : Pantalla
    data object Ajustes : Pantalla
    data object Privacidad : Pantalla
    /** Correo y contraseña de la cuenta. */
    data object Cuenta : Pantalla
    /** Amigos; la pestaña 1 es la de novedades. */
    data class Amigos(val pestana: Int = 0) : Pantalla
    data class AmigoPerfil(val uid: String) : Pantalla
    data object Resumen : Pantalla
    /** Contacto; con [staking], para pedir que se añada uno. */
    data class Contacto(val staking: Boolean = false) : Pantalla
    data class YSi(val amigo: String? = null) : Pantalla
}

/** Con sesión: la Cartera y lo que se abre desde ella (buscar, detalle de cada cripto, tema). */
@Composable
private fun PantallaPrincipal(
    uid: String,
    tema: TemaMonera,
    /** Se está eliminando la cuenta: lo que va desapareciendo del servidor no debe cambiar de pantalla ni volver a subirse. */
    eliminando: Boolean,
    onEliminando: (Boolean) -> Unit,
    onCambiarTema: (TemaMonera) -> Unit,
    modoOscuro: Boolean,
    onModoOscuroChange: (Boolean) -> Unit
) {
    var pila by remember(uid) { mutableStateOf(listOf<Pantalla>(Pantalla.Cartera)) }
    // Antes de cerrar un formulario con algo escrito se pregunta, se salga por donde se salga
    val cambios = remember(uid) { CambiosSinGuardar() }
    val abrir: (Pantalla) -> Unit = { if (pila.last() != it) pila = pila + it }
    val cerrar: () -> Unit = { if (pila.size > 1) pila = pila.dropLast(1) }
    val volver: () -> Unit = { cambios.salir(cerrar) }
    // Un sitio del menú lateral empieza un camino nuevo desde la Cartera
    val irA: (Pantalla) -> Unit = { destino ->
        cambios.salir { pila = if (destino == Pantalla.Cartera) listOf(Pantalla.Cartera) else listOf(Pantalla.Cartera, destino) }
    }
    // El botón Atrás del navegador, en la web
    AtrasDelSistema(profundidad = pila.lastIndex, onIrA = { hasta -> cambios.salir { pila = pila.take(hasta + 1) } })
    PreguntaCambiosSinGuardar(cambios)
    val estadosPantallas = rememberSaveableStateHolder()
    val quieto = movimientoReducido()
    val clavesGuardadas = remember(uid) { mutableSetOf<String>() }
    LaunchedEffect(pila) {
        // Lo de las pantallas que ya no están en la pila se olvida (un formulario vuelve a abrirse vacío)
        val vivas = pila.mapIndexed(::claveDePantalla).toSet() + "crear-perfil"
        (clavesGuardadas - vivas).forEach(estadosPantallas::removeState)
        clavesGuardadas.retainAll(vivas)
        clavesGuardadas += vivas
    }
    val datos = rememberDatosMonera(uid)
    val perfil by remember(uid) { perfilDe(uid) }.collectAsState(null)
    // Cómo se entra en la cuenta; se vuelve a leer cuando se abre un enlace del correo
    var acceso by remember(uid) { mutableStateOf(datosAcceso()) }
    // Si el correo o la contraseña se cambiaron desde un enlace, esta sesión ya no vale: Firebase la cierra aquí
    LaunchedEffect(uid) { CuentaFirebase.actualizar()?.let { acceso = it } }
    val scope = rememberCoroutineScope()
    val avisos = remember { SnackbarHostState() }
    val alertas by remember(uid) { alertasDe(uid) }.collectAsState(emptyList())
    // Como Android: las alertas que dependen de tus datos (precio medio, staking, cartera) se recalculan aquí
    // cuando cambian tus operaciones o tu staking, una vez cargados del servidor
    val datosAlertas = remember(datos.operaciones, datos.stakings, datos.monedas, datos.subnets, datos.alphaEnTao) {
        DatosAlertas(datos.operaciones.orEmpty(), datos.stakings, datos.preciosEarn)
    }
    LaunchedEffect(alertas, datosAlertas, datos.operaciones != null, datos.stakingsCargados) {
        if (datos.operaciones != null && datos.stakingsCargados && alertas.isNotEmpty()) {
            datosAlertas.recalcular(alertas).forEach { alerta -> runCatching { recalcularAlerta(uid, alerta) } }
        }
    }
    val mostrarAviso: (Aviso) -> Unit = { aviso -> scope.launch { avisos.mostrarAviso(aviso) } }
    // Amigos vive lo que dura la sesión de esta cuenta: al salir se cierran sus escuchas
    val alcanceAmigos = remember(uid) { CoroutineScope(SupervisorJob() + Dispatchers.Main) }
    DisposableEffect(alcanceAmigos) { onDispose { alcanceAmigos.cancel() } }
    val amigosIphone = remember(uid) { AmigosIphone(uid, alcanceAmigos) }
    val amigos by amigosIphone.amigos.collectAsState()
    val recibidas by amigosIphone.recibidas.collectAsState()
    val configAmigos by amigosIphone.config.collectAsState()
    val configCargada by amigosIphone.configCargada.collectAsState()
    // Lo que compartes sale de la misma valoración que Cartera, con Earn sumado a su cripto (B3), como en Android
    val valoracionCartera = remember(datos.operaciones, datos.stakings, datos.monedas, datos.subnets, datos.alphaEnTao) {
        valorarCartera(datos.operaciones.orEmpty(), datos.stakings, datos.monedas, datos.preciosEarn)
    }
    val estadisticas = remember(valoracionCartera) {
        calcularEstadisticas(datos.operaciones.orEmpty(), posicionesConEarn(valoracionCartera, datos.stakings, datos.preciosEarn))
    }
    // Como Android: se publica lo que ven tus amigos cuando hay perfil, ajustes y operaciones, y precios
    // de mercado sin avisos (sin ellos los porcentajes serían de coste, no de valor)
    val perfilListo = perfil?.perfil != null && !eliminando
    val operacionesCargadas = datos.operaciones != null
    val mercadoListo = datos.monedas.isNotEmpty() && !datos.recarga.avisoVisible && valoracionCartera.earnCompleto
    LaunchedEffect(estadisticas, configAmigos, configCargada, perfilListo, operacionesCargadas, mercadoListo) {
        if (perfilListo && configCargada && operacionesCargadas && (mercadoListo || datos.operaciones.orEmpty().isEmpty())) {
            amigosIphone.publicar(estadisticas)
        }
    }
    // Resúmenes de esta cuenta, guardados en el iPhone; sin IA (Gemini solo está en Android)
    val resumenes = remember { ResumenRepository(almacenResumenes(), { Firebase.auth.currentUser?.uid }) }
    val mensajesContacto by remember(uid) { mensajesContactoDe(uid) }.collectAsState(emptyList())
    val alcanceFormulario = rememberCoroutineScope()

    fun alRestaurar(resultado: ResultadoGuardado, detalle: String) = mostrarAviso(
        if (resultado == ResultadoGuardado.RECHAZADO) Aviso("No se ha podido recuperar", detalle, esError = true) else Aviso("Recuperado", detalle)
    )
    // El saldo inicial va antes: sin él, el staking sacaría de la cartera unidades que no están
    fun guardarNuevoStaking(staking: Staking, saldo: OperacionEntity?) {
        val detalle = "${formatearUnidades(staking.cantidad)} ${staking.simbolo}"
        val reintentar = AccionAviso("Reintentar") { guardarNuevoStaking(staking, saldo) }
        scope.launch {
            val primero = saldo?.let { guardarOperacion(uid, it, datos.operaciones.orEmpty()) }
            mostrarAviso(
                if (primero == ResultadoGuardado.RECHAZADO) Aviso("No se ha podido guardar", detalle, esError = true, accion = reintentar)
                else avisoStaking(guardarStaking(uid, staking), "Staking guardado", detalle, siFalla = reintentar)
            )
        }
    }
    fun crearAlerta(alerta: Alerta) {
        scope.launch {
            mostrarAviso(
                when (guardarAlerta(uid, alerta)) {
                    ResultadoGuardado.SUBIDO -> Aviso("Alerta creada", tituloAlerta(alerta))
                    ResultadoGuardado.EN_EL_MOVIL -> Aviso("Alerta guardada sin conexión", "Se subirá cuando vuelva la red")
                    ResultadoGuardado.RECHAZADO -> Aviso(
                        "No se ha podido guardar la alerta", tituloAlerta(alerta), esError = true,
                        accion = AccionAviso("Reintentar") { crearAlerta(alerta) }
                    )
                }
            )
        }
    }

    // Lo que han avisado las alertas desde la última vez que se miraron: aquí no llegan notificaciones
    var vistoHasta by remember(uid) {
        mutableStateOf(alertasVistas(uid) ?: ahoraMs().also { guardarAlertasVistas(uid, it) })
    }
    val abiertaDesde = remember(uid) { ahoraMs() }
    val sinVer = remember(alertas, vistoHasta) { avisosSinVer(alertas, vistoHasta) }
    val marcarVistas: () -> Unit = {
        // La hora del aviso la pone el servidor: puede ir por delante de la de este dispositivo
        vistoHasta = maxOf(ahoraMs(), sinVer.firstOrNull()?.ultimoAviso ?: 0)
        guardarAlertasVistas(uid, vistoHasta)
    }

    // Cuenta recién creada (o sin perfil): primero el formulario de perfil, como en Android
    val sinPerfil = perfil != null && perfil?.perfil == null && !eliminando
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val escritorio = maxWidth >= ANCHO_ESCRITORIO && maxHeight >= ALTO_ESCRITORIO &&
            !sinPerfil && pila.last() != Pantalla.TemaBienvenida
        // Seguir una cripto, como en Android: va a tu watchlist de Amigos
        val alternarSeguir: ((Criptomoneda) -> Unit)? = if (configCargada) { { c ->
            amigosIphone.cambiarConfig { it.copy(watchlist = if (c.name in it.watchlist) it.watchlist - c.name else it.watchlist + c.name) }
        } } else null
        val exportar: () -> Unit = {
            if (!guardarFichero(nombreFicheroOperaciones(), operacionesEnCsv(datos.operaciones.orEmpty()))) {
                mostrarAviso(Aviso("No se ha podido guardar el fichero", esError = true))
            }
        }
        val cerrarSesion: () -> Unit = { scope.launch { runCatching { Firebase.auth.signOut() } } }
        fun guardarDelPerfil(fallo: String, accion: suspend () -> Unit) {
            scope.launch {
                try {
                    accion()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mostrarAviso(Aviso(fallo, "Revisa tu conexión", esError = true))
                }
            }
        }
        val guardarAvatar: (String, String, String) -> Unit = { dibujo, color, fondo ->
            guardarDelPerfil("No se ha podido guardar el avatar") { cambiarAvatar(uid, dibujo, color, fondo) }
        }
        val guardarFoto: (ByteArray) -> Unit = { jpeg ->
            guardarDelPerfil("No se ha podido guardar la foto") { cambiarFoto(uid, jpeg) }
        }
        // El mismo aviso en el móvil y en el ordenador. El Mercado enseña su propio error
        // Al abrir, lo normal es que los precios nuevos lleguen enseguida: solo se avisa si tardan
        val actualizando = (datos.estado as? MercadoUiState.Exito)?.aviso == ACTUALIZANDO
        var tardan by remember(uid) { mutableStateOf(false) }
        LaunchedEffect(actualizando) { if (actualizando) delay(1_200); tardan = actualizando }
        val avisoPrecios = when (val estado = datos.estado) {
            is MercadoUiState.Error -> estado.mensaje.takeUnless { pila.last() == Pantalla.Buscar || pila.last() == Pantalla.Siguiendo }
            is MercadoUiState.Exito -> estado.aviso?.takeIf { !actualizando || tardan }?.let { "$it · Precios del ${fechaMercado(estado.actualizado)}" }
            else -> null
        }.takeUnless { sinPerfil }
        CompositionLocalProvider(
            LocalRecarga provides datos.recarga.copy(avisoVisible = avisoPrecios != null),
            LocalCambiosSinGuardar provides cambios
        ) {
            // Lo que se ve en cada sitio de la pila; null es el formulario de quien aún no tiene perfil
            val verPantalla: @Composable (Pantalla?) -> Unit = { visible ->
                when (val pantalla = visible) {
                    // Cuenta nueva con correo: hasta abrir el enlace que le ha llegado no se sigue
                    null -> if (acceso?.verificado == false) Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        VerificarCorreoScreen(
                            correo = acceso?.correo.orEmpty(),
                            cuenta = CuentaFirebase,
                            onActualizado = { acceso = it },
                            onSalir = cerrarSesion
                        )
                    } else Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        val formulario = remember(uid) {
                            FormularioPerfil(alcanceFormulario, RepositorioPerfilIphone(uid), null, null)
                        }
                        CrearPerfilScreen(
                            formulario = formulario,
                            onGuardado = { pila = listOf(Pantalla.Cartera, Pantalla.TemaBienvenida) },
                            onSalir = null,
                            onCerrarSesion = cerrarSesion,
                            fotos = { BotonesFotoApp(formulario::preparandoFoto, formulario::usarFoto) }
                        )
                    }
                    Pantalla.EditarPerfil -> Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        val formulario = remember(uid) {
                            FormularioPerfil(
                                alcanceFormulario, RepositorioPerfilIphone(uid), perfil?.perfil,
                                (perfil?.avatar as? Avatar.Foto)?.imagen
                            )
                        }
                        CrearPerfilScreen(
                            formulario = formulario, onGuardado = cerrar, onSalir = volver,
                            fotos = { BotonesFotoApp(formulario::preparandoFoto, formulario::usarFoto) }
                        )
                    }
                    Pantalla.TemaBienvenida -> Box(Modifier.fillMaxSize()) {
                        ElegirTemaScreen(
                            temaActual = tema,
                            bienvenida = true,
                            onElegir = { elegido ->
                                onCambiarTema(elegido)
                                pila = listOf(Pantalla.Cartera)
                            },
                            onVolver = { pila = listOf(Pantalla.Cartera) }
                        )
                    }
                    Pantalla.Cartera -> if (escritorio) CarteraEscritorio(
                        operaciones = datos.operaciones.orEmpty(),
                        estadoMercado = datos.estado,
                        stakings = datos.stakings,
                        preciosEarn = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn },
                        historicos = datos.historicos,
                        onCargarHistoricos = { ids, dias -> datos.cargarHistoricos(ids, dias) },
                        cargaOperaciones = if (datos.operaciones == null) EstadoCarga.CARGANDO else EstadoCarga.LISTA,
                        onCripto = { abrir(Pantalla.Detalle(it)) },
                        onBuscar = { irA(Pantalla.Buscar) },
                        onEarn = { irA(Pantalla.Earn) },
                        onHistorial = { irA(Pantalla.Historial(null)) },
                        onOperacion = { abrir(Pantalla.DetalleOperacion(it)) },
                        onAnadirCompra = { cripto, venta -> abrir(Pantalla.NuevaOperacion(cripto, ventaSinCompra = venta)) },
                        onSaldoInicial = { abrir(Pantalla.NuevaOperacion(null, saldo = true)) },
                        onNuevaOperacion = { abrir(Pantalla.NuevaOperacion(null)) },
                        avisos = {
                            AlertasSinVer(
                                sinVer, abiertaDesde, onVer = { irA(Pantalla.Alertas) }, onCerrar = marcarVistas,
                                modifier = Modifier.padding(start = 36.dp, end = 36.dp, top = 24.dp, bottom = 20.dp).widthIn(max = ANCHO_CONTENIDO)
                            )
                        }
                    ) else Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        PantallaCartera(
                            datos,
                            onCripto = { abrir(Pantalla.Detalle(it)) },
                            onNuevaOperacion = { abrir(Pantalla.NuevaOperacion(null)) },
                            onSaldoInicial = { abrir(Pantalla.NuevaOperacion(null, saldo = true)) },
                            onEarn = { abrir(Pantalla.Earn) },
                            onHistorial = { abrir(Pantalla.Historial(null)) },
                            alertasActivas = alertas.count { it.vigilando },
                            onAlertas = { abrir(Pantalla.Alertas) },
                            onResumen = { irA(Pantalla.Resumen) },
                            onAnadirCompra = { cripto, venta -> abrir(Pantalla.NuevaOperacion(cripto, ventaSinCompra = venta)) },
                            avisos = {
                                AlertasSinVer(
                                    sinVer, abiertaDesde, onVer = { abrir(Pantalla.Alertas) }, onCerrar = marcarVistas,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }
                        )
                    }
                    Pantalla.Buscar, Pantalla.Siguiendo -> {
                        val operaciones = datos.operaciones.orEmpty()
                        // Como Android: las criptos de las que aún tienes unidades
                        val enCartera = remember(operaciones) {
                            operaciones.groupBy { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda)?.name }
                                .filter { (nombre, ops) -> nombre != null && ops.sumOf { if (it.esVenta) -it.totalUnidades else it.totalUnidades } > 0 }
                                .keys.filterNotNull()
                        }
                        if (escritorio && pantalla == Pantalla.Buscar) MercadoEscritorio(
                            estado = datos.estado,
                            onReintentar = datos::reintentar,
                            onCripto = { abrir(Pantalla.Detalle(it)) },
                            siguiendo = configAmigos.watchlist,
                            enCartera = enCartera,
                            onSeguir = alternarSeguir
                        ) else Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                            BuscarCriptoScreen(
                                estado = datos.estado,
                                onReintentar = datos::reintentar,
                                onVolver = volver.takeIf { pantalla == Pantalla.Siguiendo },
                                mostrarSiguiendo = pantalla == Pantalla.Siguiendo,
                                onCriptoClick = { abrir(Pantalla.Detalle(it)) },
                                siguiendo = configAmigos.watchlist,
                                enCartera = enCartera,
                                onSeguir = alternarSeguir
                            )
                        }
                    }
                    is Pantalla.Detalle -> if (escritorio) DetalleCriptoEscritorio(
                        cripto = pantalla.cripto,
                        moneda = datos.monedas.find { it.id == pantalla.cripto.idCoinGecko },
                        operaciones = datos.operaciones.orEmpty(),
                        stakings = datos.stakings,
                        preciosEarn = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn },
                        actualizado = datos.actualizado,
                        historicos = datos.historicos,
                        onCargarHistorico = { id, dias -> datos.cargarHistoricos(listOf(id), dias) },
                        siguiendo = pantalla.cripto.name in configAmigos.watchlist,
                        onSeguir = alternarSeguir?.let { { it(pantalla.cripto) } },
                        onVolver = volver,
                        onOperar = { abrir(Pantalla.NuevaOperacion(pantalla.cripto)) },
                        onHistorial = { abrir(Pantalla.Historial(pantalla.cripto)) },
                        onAvisar = { abrir(Pantalla.NuevaAlerta(cripto = pantalla.cripto)) },
                        onOperacion = { abrir(Pantalla.DetalleOperacion(it)) }
                    ) else Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        DetalleCriptoScreen(
                            cripto = pantalla.cripto,
                            moneda = datos.monedas.find { it.id == pantalla.cripto.idCoinGecko },
                            operaciones = datos.operaciones.orEmpty(),
                            onVolver = volver,
                            onOperar = { abrir(Pantalla.NuevaOperacion(pantalla.cripto)) },
                            onHistorial = { abrir(Pantalla.Historial(pantalla.cripto)) },
                            onAvisar = { abrir(Pantalla.NuevaAlerta(cripto = pantalla.cripto)) },
                            stakings = datos.stakings,
                            preciosEarn = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn },
                            preciosGuardados = (datos.estado as? MercadoUiState.Exito)?.aviso != null,
                            actualizado = datos.actualizado,
                            historicos = datos.historicos,
                            onCargarHistorico = { id, dias -> datos.cargarHistoricos(listOf(id), dias) },
                            siguiendo = pantalla.cripto.name in configAmigos.watchlist,
                            onSeguir = alternarSeguir?.let { { it(pantalla.cripto) } }
                        )
                    }
                    Pantalla.Tema -> Box(Modifier.fillMaxSize()) {
                        ElegirTemaScreen(
                            temaActual = tema,
                            bienvenida = false,
                            onElegir = { elegido ->
                                onCambiarTema(elegido)
                                volver()
                            },
                            onVolver = volver
                        )
                    }
                    is Pantalla.NuevaOperacion -> Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        val operaciones = datos.operaciones.orEmpty()
                        val editar = pantalla.editar?.let { id -> operaciones.find { it.id == id } }
                        FormularioNuevaOperacion(
                            onGuardar = { operacion, alAcabar ->
                                scope.launch { alAcabar(guardarOperacion(uid, operacion, datos.operaciones.orEmpty())) }
                            },
                            criptoInicial = pantalla.cripto,
                            monedas = datos.monedas,
                            onVolver = volver,
                            // Como Android: tras guardar se vuelve a la Cartera
                            onGuardada = { if (editar != null) cerrar() else pila = listOf(Pantalla.Cartera) },
                            onAviso = mostrarAviso,
                            operacionEditar = editar,
                            operaciones = operaciones + ajustesCartera(datos.stakings),
                            empezarPorSaldo = pantalla.saldo,
                            ventaSinCompra = pantalla.ventaSinCompra
                        )
                    }
                    Pantalla.Earn -> if (escritorio) EarnEscritorio(
                        stakings = datos.stakings,
                        precios = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn },
                        valoracion = valoracionCartera,
                        onStaking = { abrir(Pantalla.DetalleStaking(it.id)) },
                        onNuevo = { abrir(Pantalla.NuevoStaking) },
                        onContacto = { abrir(Pantalla.Contacto(staking = true)) },
                        onCripto = { abrir(Pantalla.Detalle(it)) }
                    ) else Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        val preciosEarn = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn }
                        val operaciones = datos.operaciones.orEmpty()
                        EarnScreen(
                            stakings = datos.stakings,
                            precios = preciosEarn,
                            onVolver = volver,
                            onStakingClick = { abrir(Pantalla.DetalleStaking(it.id)) },
                            onNuevoStaking = { abrir(Pantalla.NuevoStaking) },
                            // Contactar con el desarrollador, de momento, solo desde Android
                            onContacto = { abrir(Pantalla.Contacto(staking = true)) },
                            valoracion = remember(operaciones, datos.stakings, datos.monedas, preciosEarn) {
                                valorarCartera(operaciones, datos.stakings, datos.monedas, preciosEarn)
                            },
                            onCriptoClick = { abrir(Pantalla.Detalle(it)) }
                        )
                    }
                    Pantalla.NuevoStaking -> Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        val preciosEarn = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn }
                        val operaciones = datos.operaciones.orEmpty()
                        // Unidades de cada cripto en la cartera, sin lo que ya está en staking (como Android)
                        val unidadesCartera = remember(operaciones, datos.stakings, datos.monedas, preciosEarn) {
                            valorarCartera(operaciones, datos.stakings, datos.monedas, preciosEarn).posiciones
                        }
                        NuevoStakingScreen(
                            precios = preciosEarn,
                            unidadesEnCartera = { cripto -> unidadesCartera.find { it.cripto == cripto }?.unidades ?: 0.0 },
                            onVigilarSubnet = { netuid -> scope.launch { datos.leerAlphas(setOf(netuid)) } },
                            onGuardar = { staking, saldo ->
                                guardarNuevoStaking(staking, saldo)
                                cerrar()
                            },
                            onVolver = volver,
                            onContacto = { abrir(Pantalla.Contacto(staking = true)) },
                            onAviso = mostrarAviso
                        )
                    }
                    is Pantalla.DetalleStaking -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        val preciosEarn = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn }
                        val staking = datos.stakings.find { it.id == pantalla.id }
                        DetalleStakingScreen(
                            staking = staking,
                            precios = preciosEarn,
                            onVolver = volver,
                            onRetirar = { fecha, recibida, devolver ->
                                staking?.let { s ->
                                    scope.launch {
                                        mostrarAviso(avisoStaking(retirarStaking(uid, s, fecha, recibida, devolver), "Staking retirado", s.nombre))
                                    }
                                }
                            },
                            onEliminar = {
                                scope.launch {
                                    val deshacer = staking?.let { s -> AccionAviso("Deshacer") { scope.launch { alRestaurar(guardarStaking(uid, s), s.nombre) } } }
                                    mostrarAviso(avisoStaking(eliminarStaking(uid, pantalla.id), "Staking eliminado", staking?.nombre, deshacer))
                                }
                                volver()
                            },
                            onAviso = mostrarAviso,
                            onAvisar = { abrir(Pantalla.NuevaAlerta(staking = pantalla.id)) }
                        )
                    }
                    Pantalla.Alertas -> {
                        val activar: (String, Boolean) -> Unit = { id, activa ->
                            scope.launch {
                                if (activarAlerta(uid, id, activa) == ResultadoGuardado.RECHAZADO)
                                    mostrarAviso(Aviso("No se ha podido cambiar la alerta", esError = true))
                            }
                        }
                        val eliminar: (Alerta) -> Unit = { alerta ->
                            scope.launch {
                                mostrarAviso(
                                    if (eliminarAlerta(uid, alerta.id) == ResultadoGuardado.RECHAZADO) Aviso("No se ha podido borrar la alerta", esError = true)
                                    else Aviso("Alerta borrada", tituloAlerta(alerta), accion = AccionAviso("Deshacer") {
                                        scope.launch { alRestaurar(guardarAlerta(uid, alerta.paraRestaurar()), tituloAlerta(alerta)) }
                                    })
                                )
                            }
                        }
                        LaunchedEffect(sinVer) { if (sinVer.isNotEmpty()) marcarVistas() }
                        if (escritorio) AlertasEscritorio(
                            alertas = alertas,
                            datos = datosAlertas,
                            onNueva = { abrir(Pantalla.NuevaAlerta()) },
                            onActivar = activar,
                            onEliminar = eliminar
                        ) else Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                            AlertasScreen(
                                alertas = alertas,
                                datos = datosAlertas,
                                onVolver = volver,
                                onNueva = { abrir(Pantalla.NuevaAlerta()) },
                                onActivar = activar,
                                onEliminar = eliminar,
                                estadoAvisos = { NotaAvisos(DONDE_AVISA) }
                            )
                        }
                    }
                    is Pantalla.NuevaAlerta -> Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        val preciosEarn = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn }
                        val operaciones = datos.operaciones.orEmpty()
                        NuevaAlertaScreen(
                            datos = remember(operaciones, datos.stakings, preciosEarn) { DatosAlertas(operaciones, datos.stakings, preciosEarn) },
                            criptoInicial = pantalla.cripto,
                            stakingInicial = pantalla.staking,
                            onCrear = { alerta ->
                                crearAlerta(alerta)
                                // Como Android: se quita el formulario y se enseña «Mis alertas» sin duplicarla
                                pila = pila.dropLast(1).let { if (it.lastOrNull() == Pantalla.Alertas) it else it + Pantalla.Alertas }
                            },
                            onVolver = volver,
                            alertas = alertas,
                            dondeLlega = DONDE_AVISA
                        )
                    }
                    is Pantalla.Historial -> if (escritorio) OperacionesEscritorio(
                        operaciones = datos.operaciones.orEmpty(),
                        stakings = datos.stakings,
                        precioEn = preciosDeEntonces(idsSinPrecio(datos.operaciones.orEmpty()), datos.monedas, datos.actualizado, datos.historicos),
                        carga = if (datos.operaciones == null) EstadoCarga.CARGANDO else EstadoCarga.LISTA,
                        criptoInicial = pantalla.cripto,
                        onOperacion = { abrir(Pantalla.DetalleOperacion(it)) },
                        onNueva = { abrir(Pantalla.NuevaOperacion(pantalla.cripto)) },
                        onExportar = exportar
                    ) else Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        ListaOperaciones(
                            operaciones = datos.operaciones.orEmpty(),
                            stakings = datos.stakings,
                        precioEn = preciosDeEntonces(idsSinPrecio(datos.operaciones.orEmpty()), datos.monedas, datos.actualizado, datos.historicos),
                            onOperacionClick = { abrir(Pantalla.DetalleOperacion(it)) },
                            onNuevaOperacionClick = { abrir(Pantalla.NuevaOperacion(pantalla.cripto)) },
                            onVolver = volver,
                            criptoInicial = pantalla.cripto,
                            carga = if (datos.operaciones == null) EstadoCarga.CARGANDO else EstadoCarga.LISTA,
                            onExportar = exportar
                        )
                    }
                    is Pantalla.DetalleOperacion -> Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        CabeceraPantalla(titulo = "Detalle", onVolver = volver)
                        val operaciones = datos.operaciones
                        DetalleOperacion(
                            operacion = operaciones?.find { it.id == pantalla.id },
                            onVolver = volver,
                            onEditar = { id -> abrir(Pantalla.NuevaOperacion(null, editar = id)) },
                            onEliminar = { op ->
                                scope.launch {
                                    val r = eliminarOperacion(uid, op)
                                    mostrarAviso(
                                        when (r) {
                                            ResultadoGuardado.SUBIDO -> Aviso("Operación eliminada", accion = AccionAviso("Deshacer") {
                                                scope.launch { alRestaurar(guardarOperacion(uid, op, datos.operaciones.orEmpty()), "Operación") }
                                            })
                                            ResultadoGuardado.EN_EL_MOVIL -> Aviso("Eliminada sin conexión", "Se borrará también en tu cuenta cuando vuelva la red")
                                            ResultadoGuardado.RECHAZADO -> Aviso("No se ha podido eliminar", esError = true)
                                        }
                                    )
                                }
                            },
                            error = if (operaciones != null && operaciones.none { it.id == pantalla.id }) "Operación no encontrada" else null
                        )
                    }
                    Pantalla.Perfil -> if (escritorio) PerfilEscritorio(
                        perfil = perfil?.perfil,
                        avatar = perfil?.avatar ?: Avatar.Iniciales,
                        iniciales = perfil?.iniciales.orEmpty(),
                        tema = tema,
                        onTema = onCambiarTema,
                        modoOscuro = modoOscuro,
                        onModoOscuro = onModoOscuroChange,
                        onCambiarAvatar = guardarAvatar,
                        fotos = { preparando, lista -> BotonesFotoApp(preparando, lista) },
                        onCambiarFoto = guardarFoto,
                        onEditarPerfil = { abrir(Pantalla.EditarPerfil) },
                        onCuenta = { abrir(Pantalla.Cuenta) },
                        correoSinConfirmar = acceso?.verificado == false,
                        onPrivacidad = { abrir(Pantalla.Privacidad) },
                        onContacto = { abrir(Pantalla.Contacto()) },
                        onCerrarSesion = cerrarSesion
                    ) else Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        PerfilScreen(
                            perfil = perfil?.perfil,
                            avatar = perfil?.avatar ?: Avatar.Iniciales,
                            iniciales = perfil?.iniciales.orEmpty(),
                            onEditarPerfil = { abrir(Pantalla.EditarPerfil) },
                            operaciones = datos.operaciones.orEmpty(),
                            onOperacionesClick = { abrir(Pantalla.Historial(null)) },
                            onAjustesClick = { abrir(Pantalla.Ajustes) },
                            onCerrarSesion = cerrarSesion,
                            solicitudesPendientes = recibidas.size,
                            privacidadNueva = configCargada && !configAmigos.privacidadVista,
                            onAmigosClick = { abrir(Pantalla.Amigos()) },
                            onPrivacidadClick = { abrir(Pantalla.Privacidad) },
                            onContactoClick = { abrir(Pantalla.Contacto()) },
                            onCambiarAvatar = guardarAvatar,
                            fotos = { preparando, lista -> BotonesFotoApp(preparando, lista) },
                            onCambiarFoto = guardarFoto,
                            stakingsActivos = datos.stakings.count { it.activo },
                            siguiendo = configAmigos.watchlist.size,
                            onEarnClick = { abrir(Pantalla.Earn) },
                            onSiguiendoClick = { abrir(Pantalla.Siguiendo) },
                            numeroAmigos = amigos.size,
                            nombreTema = tema.nombre,
                            onCuentaClick = { abrir(Pantalla.Cuenta) },
                            correoSinConfirmar = acceso?.verificado == false
                        )
                    }
                    Pantalla.Cuenta -> Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        acceso?.let { datosCuenta ->
                            CuentaScreen(datosCuenta, CuentaFirebase, onActualizado = { acceso = it }, onEliminando = onEliminando, onVolver = volver)
                        }
                    }
                    Pantalla.Ajustes -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        AjustesScreen(
                            modoOscuro = modoOscuro,
                            onModoOscuroChange = onModoOscuroChange,
                            tema = tema,
                            onTemaClick = { abrir(Pantalla.Tema) },
                            onVolver = volver
                        )
                    }
                    Pantalla.Privacidad -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        LaunchedEffect(configCargada) {
                            if (configCargada && !configAmigos.privacidadVista) {
                                amigosIphone.cambiarConfig { it.copy(privacidadVista = true) }
                            }
                        }
                        PrivacidadScreen(
                            config = configAmigos,
                            estadisticas = estadisticas,
                            onCambio = amigosIphone::cambiarConfig,
                            onVolver = volver
                        )
                    }
                    is Pantalla.Amigos -> if (escritorio) AmigosEscritorio(
                        amigos = amigos,
                        recibidas = recibidas,
                        onBuscar = amigosIphone::buscar,
                        onEnviar = amigosIphone::enviarSolicitud,
                        onAceptar = amigosIphone::aceptar,
                        onRechazar = amigosIphone::rechazar,
                        onAmigo = { abrir(Pantalla.AmigoPerfil(it)) },
                        onMensaje = { mostrarAviso(Aviso(it, esError = true)) }
                    ) else Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        AmigosScreen(
                            amigos = amigos,
                            recibidas = recibidas,
                            pestanaInicial = pantalla.pestana,
                            onBuscar = amigosIphone::buscar,
                            onEnviar = amigosIphone::enviarSolicitud,
                            onAceptar = amigosIphone::aceptar,
                            onRechazar = amigosIphone::rechazar,
                            onAmigoClick = { abrir(Pantalla.AmigoPerfil(it)) },
                            onVolver = volver,
                            onMensaje = { mostrarAviso(Aviso(it, esError = true)) }
                        )
                    }
                    is Pantalla.AmigoPerfil -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        AmigoPerfilScreen(
                            amigo = amigos.find { it.uid == pantalla.uid },
                            onVolver = volver,
                            onYSi = { abrir(Pantalla.YSi(pantalla.uid)) },
                            onEliminar = {
                                scope.launch {
                                    try {
                                        amigosIphone.eliminarAmigo(pantalla.uid)
                                        volver()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        mostrarAviso(Aviso("No se ha podido eliminar", "Revisa tu conexión", esError = true))
                                    }
                                }
                            }
                        )
                    }
                    Pantalla.Resumen -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        val operaciones = datos.operaciones.orEmpty()
                        // Los precios al empezar la semana que ya se fijaron en este iPhone: «al empezar» no cambia
                        var preciosLunes by remember(uid) { mutableStateOf(resumenes.preciosLunes(uid, semanaDe(ahoraMs()))) }
                        ResumenScreen(
                            // El iPhone aún no tiene la opción de IA en Ajustes
                            iaEnAjustes = false,
                            guardados = remember(uid) { resumenes.guardados(uid) },
                            amigos = amigos,
                            generar = {
                                // La semana en curso (desde el lunes), con lo aportado separado del resultado, como Android
                                val ahora = ahoraMs()
                                val lunes = inicioSemana(semanaDe(ahora))
                                val semana = calcularSemanaCartera(
                                    operaciones, datos.stakings, datos.preciosEarn, datos.monedas, datos.actualizado,
                                    datos.historicos, lunes, minOf(ahora, datos.actualizado),
                                    resumenes.preciosLunes(uid, semanaDe(ahora))
                                )
                                resumenes.guardarPreciosLunes(uid, semanaDe(ahora), semana.preciosInicio)
                                resumenes.deEstaSemana(
                                    uid,
                                    datosSemana(
                                        operaciones, estadisticas, amigos, configAmigos, perfil?.perfil,
                                        ahora = ahora, semana = semana, inicio = lunes
                                    )
                                )
                            },
                            onVerNovedades = { abrir(Pantalla.Amigos(pestana = 1)) },
                            operaciones = operaciones,
                            stakings = datos.stakings,
                            preciosEarn = datos.preciosEarn,
                            monedas = datos.monedas,
                            actualizado = datos.actualizado,
                            historicos = datos.historicos,
                            onCargarHistoricos = { ids, dias -> datos.cargarHistoricos(ids, dias) },
                            preciosLunes = preciosLunes,
                            onPreciosLunes = { nuevos ->
                                val semanaActual = semanaDe(ahoraMs())
                                resumenes.guardarPreciosLunes(uid, semanaActual, nuevos)
                                preciosLunes = resumenes.preciosLunes(uid, semanaActual)
                            },
                            iaActivada = false,
                            onHistorial = { abrir(Pantalla.Historial(null)) },
                            onOperacionClick = { abrir(Pantalla.DetalleOperacion(it)) }
                        )
                    }
                    is Pantalla.Contacto -> Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                        ContactoScreen(
                            mensajes = mensajesContacto,
                            tipoInicial = if (pantalla.staking) TipoMensaje.STAKING else TipoMensaje.SUGERENCIA,
                            onEnviar = { tipo, plataforma, texto -> enviarContacto(uid, tipo, plataforma, texto, perfil?.perfil?.usuario) },
                            onVolver = volver,
                            onAviso = mostrarAviso
                        )
                    }
                    is Pantalla.YSi -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        YSiScreen(
                            amigos = amigos,
                            amigoInicial = pantalla.amigo,
                            operaciones = datos.operaciones.orEmpty(),
                            monedas = datos.monedas,
                            precioEnFecha = datos::precioEnFecha,
                            onVolver = volver
                        )
                    }
                }
            }
            // Cada pantalla de la pila guarda su estado (posición de scroll, pestaña…) mientras sigue en la pila,
            // como hace la navegación de Android: al volver a Perfil no salta arriba
            val claveActual = if (sinPerfil) "crear-perfil" else claveDePantalla(pila.lastIndex, pila.last())
            if (escritorio) {
                // La pantalla en la que estabas sigue a la vista debajo de los diálogos
                val indiceFondo = pila.indexOfLast { !it.esDialogo }
                val fondo = pila[indiceFondo]
                val dialogo = pila.last().takeIf { it.esDialogo }
                // Con una ventana abierta, el lector de pantalla solo lee la ventana
                Row(Modifier.fillMaxSize().then(if (dialogo != null) Modifier.clearAndSetSemantics { } else Modifier)) {
                    MenuLateral(
                        // El detalle de una cripto pertenece al sitio desde el que se abrió
                        actual = pila.take(indiceFondo + 1).lastOrNull { it.seccion != null || it in PANTALLAS_PERFIL }?.seccion,
                        perfilAbierto = fondo in PANTALLAS_PERFIL,
                        onSeccion = { irA(it.pantalla) },
                        onNuevaOperacion = { abrir(Pantalla.NuevaOperacion((fondo as? Pantalla.Detalle)?.cripto)) },
                        avisos = mapOf(Seccion.ALERTAS to alertas.count { it.vigilando }, Seccion.AMIGOS to recibidas.size),
                        avatar = perfil?.avatar ?: Avatar.Iniciales,
                        iniciales = perfil?.iniciales.orEmpty(),
                        nombre = perfil?.perfil?.nombre.orEmpty(),
                        onPerfil = { irA(Pantalla.Perfil) }
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        if (avisoPrecios != null) AvisoMercado(avisoPrecios, datos.recarga.reintentar.takeUnless { actualizando })
                        // Las que no tienen versión de escritorio son textos y opciones: se leen mejor en una columna
                        Box(
                            when {
                                fondo.enColumna -> Modifier.weight(1f).padding(start = 16.dp).widthIn(max = ANCHO_CONTENIDO)
                                fondo is Pantalla.AmigoPerfil -> Modifier.weight(1f).padding(horizontal = 16.dp)
                                else -> Modifier.weight(1f)
                            }
                        ) {
                            CompositionLocalProvider(LocalMarco provides Marco.PAGINA) {
                                estadosPantallas.SaveableStateProvider(claveDePantalla(indiceFondo, fondo)) { verPantalla(fondo) }
                            }
                        }
                    }
                }
                if (dialogo != null) {
                    // Pulsar fuera cierra una ficha, pero no un formulario: se perdería lo escrito
                    DialogoEscritorio(ANCHO_DIALOGO, if (dialogo.esFormulario) ALTO_DIALOGO else ALTO_FICHA, onFuera = if (dialogo.esFormulario) null else volver, onEscape = volver) {
                        CompositionLocalProvider(LocalMarco provides Marco.DIALOGO) {
                            estadosPantallas.SaveableStateProvider(claveActual) { verPantalla(dialogo) }
                        }
                    }
                }
            } else {
                val seccionActual = pila.seccionMovil.takeUnless { sinPerfil }
                // Con el teclado abierto la barra solo quitaría sitio
                val barra = seccionActual != null && WindowInsets.ime.getBottom(LocalDensity.current) == 0
                Column(Modifier.align(Alignment.TopCenter).widthIn(max = ANCHO_CONTENIDO)) {
                    if (avisoPrecios != null) Box(
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    ) {
                        AvisoMercado(avisoPrecios, datos.recarga.reintentar.takeUnless { actualizando })
                    }
                    AnimatedContent(
                        targetState = Destino(claveActual, if (sinPerfil) null else pila.last(), pila.size, seccionActual),
                        contentKey = { it.clave },
                        transitionSpec = {
                            val avanza = targetState.profundidad >= initialState.profundidad
                            when {
                                quieto -> EnterTransition.None togetherWith ExitTransition.None
                                initialState.seccion != null && targetState.seccion != null ->
                                    PasoPantalla.entraSeccion() togetherWith PasoPantalla.saleSeccion()
                                else -> PasoPantalla.entra(avanza) togetherWith PasoPantalla.sale(avanza)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .then(if (avisoPrecios != null) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)) else Modifier)
                            .then(if (barra) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)) else Modifier)
                    ) { destino ->
                        estadosPantallas.SaveableStateProvider(destino.clave) { verPantalla(destino.pantalla) }
                    }
                    if (barra) BarraMonera(
                        actual = seccionActual,
                        onSeccion = { irA(it.pantalla) },
                        onNueva = { abrir(Pantalla.NuevaOperacion(null)) },
                        avisoPerfil = recibidas.isNotEmpty(),
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.background)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    )
                }
            }
        }
        // Los avisos salen arriba, como en Android, para no tapar los botones de abajo; en ordenador, en la esquina
        AvisoHost(
            estado = avisos,
            modifier = Modifier
                .align(if (escritorio) Alignment.BottomEnd else Alignment.TopCenter)
                .safeDrawingPadding()
                .widthIn(max = if (escritorio) 420.dp else 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

private enum class Entrada { INICIAR_SESION, REGISTRO, RECUPERAR }

/** Las mismas pantallas de entrar, crear cuenta y recuperar la contraseña que Android. */
@Composable
private fun PantallaEntrar(nota: String?, alEntrar: () -> Unit) {
    var estado by remember { mutableStateOf(CuentaUiState()) }
    var entrada by rememberSaveable { mutableStateOf(if (enlacePideRegistro()) Entrada.REGISTRO else Entrada.INICIAR_SESION) }
    var correoRecuperar by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val limpiar: () -> Unit = { if (estado.error != null) estado = estado.copy(error = null) }
    val ir: (Entrada) -> Unit = { estado = CuentaUiState(); entrada = it }
    /** Con la sesión abierta, AppMonera pasa sola a la Cartera (o a confirmar el correo y crear el perfil). */
    fun hacer(error: String?, accion: suspend () -> ResultadoCuenta?) {
        if (estado.cargando) return
        if (error != null) {
            estado = CuentaUiState(error = error)
            return
        }
        estado = CuentaUiState(cargando = true)
        alEntrar()
        scope.launch { estado = CuentaUiState(error = (accion() as? ResultadoCuenta.Error)?.mensaje) }
    }
    val conGoogle: () -> Unit = { hacer(null) { CuentaFirebase.entrarConGoogle() } }
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = ANCHO_ACCESO)) {
            // Solo aquí: en un diálogo, el campo del navegador quedaría por debajo
            CompositionLocalProvider(LocalCampoNativo provides campoNativo()) { when (entrada) {
                Entrada.REGISTRO -> RegistroScreen(
                    estado = estado,
                    onRegistrar = { email, contrasena, repetir ->
                        hacer(errorRegistro(email, contrasena, repetir)) { registrar(email, contrasena) }
                    },
                    onIrAInicioSesion = { ir(Entrada.INICIAR_SESION) },
                    onCambioCampo = limpiar,
                    onGoogle = conGoogle
                )
                Entrada.RECUPERAR -> RecuperarContrasenaScreen(correoRecuperar, CuentaFirebase, onVolver = { ir(Entrada.INICIAR_SESION) })
                Entrada.INICIAR_SESION -> IniciarSesionScreen(
                    estado = estado,
                    onIniciarSesion = { email, contrasena ->
                        val falta = if (email.isBlank() || contrasena.isEmpty()) "Escribe tu correo y tu contraseña" else null
                        hacer(falta) { iniciarSesion(email, contrasena) }
                    },
                    onIrARegistro = { ir(Entrada.REGISTRO) },
                    onCambioCampo = limpiar,
                    onGoogle = conGoogle,
                    onOlvidada = { email -> correoRecuperar = email; ir(Entrada.RECUPERAR) },
                    nota = nota
                )
            } }
        }
    }
}

/** La Cartera de Android (InicioScreen, en :ui) con los datos del iPhone. */
@Composable
private fun PantallaCartera(
    datos: DatosMonera,
    onCripto: (Criptomoneda) -> Unit,
    onNuevaOperacion: () -> Unit,
    onSaldoInicial: () -> Unit,
    onEarn: () -> Unit,
    onHistorial: () -> Unit,
    alertasActivas: Int,
    onAlertas: () -> Unit,
    onResumen: () -> Unit,
    onAnadirCompra: (Criptomoneda, Long?) -> Unit,
    avisos: @Composable () -> Unit
) {
    var verPeso by remember { mutableStateOf(verPesoGuardado()) }
    val operaciones = datos.operaciones
    val preciosEarn = remember(datos.monedas, datos.subnets, datos.alphaEnTao) { datos.preciosEarn }
    InicioScreen(
        operaciones = operaciones.orEmpty(),
        estadoMercado = datos.estado,
        onNuevaOperacionClick = onNuevaOperacion,
        onSaldoInicialClick = onSaldoInicial,
        onEarnClick = onEarn,
        onHistorialClick = onHistorial,
        alertasActivas = alertasActivas,
        onAlertasClick = onAlertas,
        onCriptoClick = onCripto,
        stakings = datos.stakings,
        preciosEarn = preciosEarn,
        historicos = datos.historicos,
        onCargarHistoricos = datos::cargarHistoricos,
        verPeso = verPeso,
        onCambiarVerPeso = { verPeso = !verPeso; guardarVerPeso(verPeso) },
        onAnadirCompra = onAnadirCompra,
        avisos = avisos,
        cargaOperaciones = if (operaciones == null) EstadoCarga.CARGANDO else EstadoCarga.LISTA
    )
}

/** La valoración común (B3) sin Earn, con precios por id de CoinGecko; la usan las pruebas. */
internal fun valorar(operaciones: List<OperacionEntity>, precios: Map<String, Double>): ValoracionCartera =
    valorarCartera(
        operaciones = operaciones,
        claveDe = ::claveCartera,
        precioMercado = { clave -> FichaCripto.entries.find { it.name == clave }?.let { precios[it.idCoinGecko] } },
        earn = emptyList()
    )

/** El aviso al acabar de guardar un staking, como en Android, con el caso sin conexión (B1). */
private fun avisoStaking(
    resultado: ResultadoGuardado, titulo: String, detalle: String?, accion: AccionAviso? = null, siFalla: AccionAviso? = null
): Aviso = when (resultado) {
    ResultadoGuardado.SUBIDO -> Aviso(titulo, detalle, accion = accion)
    ResultadoGuardado.EN_EL_MOVIL -> Aviso(titulo, "Sin conexión: se subirá cuando vuelva la red", accion = accion)
    ResultadoGuardado.RECHAZADO -> Aviso("No se ha podido guardar el staking", detalle, esError = true, accion = siFalla)
}
