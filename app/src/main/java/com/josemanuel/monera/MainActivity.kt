package com.josemanuel.monera

import com.josemanuel.monera.data.idsSinPrecio
import com.josemanuel.monera.data.preciosDeEntonces
import androidx.compose.runtime.saveable.rememberSaveable
import com.josemanuel.monera.ui.screens.CUENTA_ELIMINADA
import androidx.activity.compose.BackHandler
import com.josemanuel.monera.viewmodel.ResultadoGuardado
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.alertas.paraRestaurar
import com.josemanuel.monera.data.alertas.avisosSinVer
import com.josemanuel.monera.ui.screens.dondeLlegaElAviso
import com.josemanuel.monera.ui.screens.EstadoAvisosAndroid
import com.josemanuel.monera.ui.screens.AlertasSinVer
import com.josemanuel.monera.ui.components.PreguntaCambiosSinGuardar
import com.josemanuel.monera.ui.components.LocalCambiosSinGuardar
import com.josemanuel.monera.ui.components.CambiosSinGuardar
import com.josemanuel.monera.ui.components.AccionAviso
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.josemanuel.monera.avisos.EXTRA_ALERTA
import com.josemanuel.monera.avisos.EXTRA_UID
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.EstadoPerfil
import com.josemanuel.monera.data.ResultadoCuenta
import com.josemanuel.monera.data.alertas.DatosAlertas
import com.josemanuel.monera.data.amigos.calcularEstadisticas
import com.josemanuel.monera.data.amigos.semanaDe
import com.josemanuel.monera.data.contacto.TipoMensaje
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.posiciones
import com.josemanuel.monera.data.posicionesConEarn
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.ui.components.Aviso
import com.josemanuel.monera.ui.components.AvisoHost
import com.josemanuel.monera.ui.components.BarraMonera
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.LocalCambiarImportesOcultos
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.PasoPantalla
import com.josemanuel.monera.ui.components.SeccionMovil
import com.josemanuel.monera.ui.components.avatar
import com.josemanuel.monera.ui.components.iniciales
import com.josemanuel.monera.ui.components.mostrarAviso
import com.josemanuel.monera.ui.navigation.Ruta
import com.josemanuel.monera.ui.screens.AjustesScreen
import com.josemanuel.monera.ui.screens.AlertasScreen
import com.josemanuel.monera.ui.screens.AlmacenamientoMercado
import com.josemanuel.monera.ui.screens.AmigoPerfilScreen
import com.josemanuel.monera.ui.screens.AmigosScreen
import com.josemanuel.monera.ui.screens.AvisoMercado
import com.josemanuel.monera.ui.screens.BotonesFotoPerfil
import com.josemanuel.monera.ui.screens.BuscarCriptoScreen
import com.josemanuel.monera.ui.screens.ContactoScreen
import com.josemanuel.monera.ui.screens.CrearPerfilScreen
import com.josemanuel.monera.ui.screens.CuentaScreen
import com.josemanuel.monera.ui.screens.DetalleCriptoScreen
import com.josemanuel.monera.ui.screens.DetalleOperacionScreen
import com.josemanuel.monera.ui.screens.DetalleStakingScreen
import com.josemanuel.monera.ui.screens.EarnScreen
import com.josemanuel.monera.ui.screens.ElegirTemaScreen
import com.josemanuel.monera.ui.screens.FormularioNuevaOperacion
import com.josemanuel.monera.ui.screens.IniciarSesionScreen
import com.josemanuel.monera.ui.screens.InicioScreen
import com.josemanuel.monera.ui.screens.LocalRecarga
import com.josemanuel.monera.ui.screens.NuevaAlertaScreen
import com.josemanuel.monera.ui.screens.NuevoStakingScreen
import com.josemanuel.monera.ui.screens.PantallaPrincipal
import com.josemanuel.monera.ui.screens.PerfilScreen
import com.josemanuel.monera.ui.screens.PermisoAvisos
import com.josemanuel.monera.ui.screens.PrivacidadScreen
import com.josemanuel.monera.ui.screens.RecargaMercado
import com.josemanuel.monera.ui.screens.RecuperarContrasenaScreen
import com.josemanuel.monera.ui.screens.RegistroScreen
import com.josemanuel.monera.ui.screens.ResumenScreen
import com.josemanuel.monera.ui.screens.VerificarCorreoScreen
import com.josemanuel.monera.ui.screens.YSiScreen
import com.josemanuel.monera.ui.screens.calcularSemanaCartera
import com.josemanuel.monera.ui.screens.datosSemana
import com.josemanuel.monera.ui.screens.fechaMercado
import com.josemanuel.monera.ui.screens.formatearUnidades
import com.josemanuel.monera.ui.screens.inicioSemana
import com.josemanuel.monera.ui.screens.tituloAlerta
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.viewmodel.CrearPerfilViewModel
import com.josemanuel.monera.viewmodel.CrearPerfilViewModelFactory
import com.josemanuel.monera.viewmodel.CuentaViewModel
import com.josemanuel.monera.viewmodel.CuentaViewModelFactory
import com.josemanuel.monera.viewmodel.DetalleOperacionViewModel
import com.josemanuel.monera.viewmodel.DetalleOperacionViewModelFactory
import com.josemanuel.monera.viewmodel.EarnViewModel
import com.josemanuel.monera.viewmodel.EarnViewModelFactory
import com.josemanuel.monera.viewmodel.MercadoUiState
import com.josemanuel.monera.viewmodel.MercadoViewModel
import com.josemanuel.monera.viewmodel.MercadoViewModelFactory
import com.josemanuel.monera.viewmodel.OperacionViewModel
import com.josemanuel.monera.viewmodel.OperacionViewModelFactory
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** true cuando se abre la app tocando el aviso de una alerta: se va a «Mis alertas». */
    private val abrirAlertas = mutableStateOf(false)

    /** De qué cuenta es el aviso que se ha tocado (vacío en avisos antiguos). */
    private val uidAviso = mutableStateOf<String?>(null)

    /** La alerta del aviso tocado, para abrirla en «Mis alertas» (C17). */
    private val alertaAviso = mutableStateOf<String?>(null)

    private fun leerAviso(intent: Intent?) {
        if (intent?.hasExtra(EXTRA_ALERTA) != true) return
        uidAviso.value = intent.getStringExtra(EXTRA_UID)
        alertaAviso.value = intent.getStringExtra(EXTRA_ALERTA)
        abrirAlertas.value = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        leerAviso(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) leerAviso(intent)

        val app = application as MoneraApplication
        val factory = OperacionViewModelFactory(app.repositorio)

        setContent {
            val modoOscuro by app.preferencias.modoOscuro.collectAsStateWithLifecycle()
            val tema by app.preferencias.tema.collectAsStateWithLifecycle()

            // Iconos de la barra de estado oscuros en modo claro y claros en modo oscuro
            DisposableEffect(modoOscuro) {
                val estilo = if (modoOscuro) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
                onDispose { }
            }

            val importesOcultos by app.preferencias.importesOcultos.collectAsStateWithLifecycle()

            MoneraTheme(darkTheme = modoOscuro, tema = tema) {
                // El ojo de Cartera oculta los importes en todas las pantallas
                CompositionLocalProvider(
                    LocalImportesOcultos provides importesOcultos,
                    LocalCambiarImportesOcultos provides app.preferencias::cambiarImportesOcultos
                ) {
                    val viewModel: OperacionViewModel = viewModel(factory = factory)
                    MoneraApp(
                        viewModel = viewModel,
                        modoOscuro = modoOscuro,
                        onModoOscuroChange = app.preferencias::cambiarModoOscuro,
                        abrirAlertas = abrirAlertas.value,
                        uidAviso = uidAviso.value,
                        onAlertasAbiertas = { abrirAlertas.value = false },
                        alertaAviso = alertaAviso.value,
                        onAlertaAvisoVista = { alertaAviso.value = null }
                    )
                }
            }
        }
    }
}

@Composable
fun MoneraApp(
    viewModel: OperacionViewModel,
    modoOscuro: Boolean,
    onModoOscuroChange: (Boolean) -> Unit,
    abrirAlertas: Boolean = false,
    uidAviso: String? = null,
    onAlertasAbiertas: () -> Unit = {},
    alertaAviso: String? = null,
    onAlertaAvisoVista: () -> Unit = {}
) {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as MoneraApplication

    // Los precios se comparten entre inicio, buscador, detalle y formulario
    val mercadoViewModel: MercadoViewModel =
        viewModel(factory = MercadoViewModelFactory(app.mercadoRepositorio))
    val estadoMercado by mercadoViewModel.uiState.collectAsStateWithLifecycle()
    val monedas = (estadoMercado as? MercadoUiState.Exito)?.monedas.orEmpty()
    val historicos by mercadoViewModel.historicos.collectAsStateWithLifecycle()
    val avisoMercado = (estadoMercado as? MercadoUiState.Exito)?.aviso
    val actualizadoMercado = (estadoMercado as? MercadoUiState.Exito)?.actualizado ?: System.currentTimeMillis()
    val verPeso by app.preferencias.verPeso.collectAsStateWithLifecycle()

    val listaOperaciones by viewModel.listaOperaciones.collectAsStateWithLifecycle()
    val operacionesCargadas by viewModel.operacionesCargadas.collectAsStateWithLifecycle()
    val cargaOperaciones by viewModel.carga.collectAsStateWithLifecycle()
    val cambiosRechazados by viewModel.rechazados.collectAsStateWithLifecycle()

    // Cuenta del usuario: sin sesión abierta la app empieza en la pantalla de inicio de sesión
    val cuentaViewModel: CuentaViewModel = viewModel(factory = CuentaViewModelFactory(app.cuentas))
    val estadoCuenta by cuentaViewModel.uiState.collectAsStateWithLifecycle()
    val usuarioActual by cuentaViewModel.usuarioActual.collectAsStateWithLifecycle()
    val estadoPerfil by app.perfiles.estado.collectAsStateWithLifecycle()
    // La hoja de cuentas de Google se abre sobre esta actividad
    val pantallaActual = LocalContext.current
    val accionesCuenta = remember(pantallaActual) { app.cuentas.acciones(pantallaActual) }
    // Cómo se entra en la cuenta; se vuelve a leer cuando se abre un enlace del correo
    var acceso by remember(usuarioActual?.uid) { mutableStateOf(app.cuentas.datosAcceso()) }
    // Redactar el resumen con IA: lo elige cada cuenta y está desactivado mientras no lo active
    var resumenConIA by remember(usuarioActual?.uid) {
        mutableStateOf(usuarioActual?.uid?.let(app.resumenes::usaIA) ?: false)
    }
    val destinoInicial = remember {
        if (cuentaViewModel.haySesion()) Ruta.InicioScreen.path else Ruta.IniciarSesionScreen.path
    }

    // Amigos: lo que compartes se recalcula y se publica cuando cambian tus operaciones, los precios o tus ajustes
    val amigosRepo = app.amigos
    val configAmigos by amigosRepo.config.collectAsStateWithLifecycle()
    val configCargada by amigosRepo.configCargada.collectAsStateWithLifecycle()
    val amigos by amigosRepo.amigos.collectAsStateWithLifecycle()
    val solicitudesRecibidas by amigosRepo.recibidas.collectAsStateWithLifecycle()
    // Earn: posiciones en staking y precios de las subnets de Bittensor
    val earnViewModel: EarnViewModel = viewModel(factory = EarnViewModelFactory(app.subnets))
    val avisoEarn by earnViewModel.aviso.collectAsStateWithLifecycle()
    val ciclo = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var permitirMovil by remember { mutableStateOf(app.redMercado.permitirMovil) }
    var intento by remember { mutableStateOf(0) }
    var revision by remember { mutableStateOf(0) }
    val reintentar: () -> Unit = { intento++ }
    LaunchedEffect(ciclo, permitirMovil, intento) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            app.redMercado.cambios().collectLatest {
                revision++
                coroutineScope {
                    launch { mercadoViewModel.actualizarMientrasVisible() }
                    launch { earnViewModel.actualizarMientrasVisible() }
                }
            }
        }
    }
    val stakings by app.staking.stakings.collectAsStateWithLifecycle()
    val subnets by earnViewModel.subnets.collectAsStateWithLifecycle()
    val alphaEnTao by earnViewModel.alphaEnTao.collectAsStateWithLifecycle()
    val preciosEarn = remember(monedas, subnets, alphaEnTao) { PreciosEarn(monedas, subnets, alphaEnTao) }
    // La valoración única (B3), la misma que calcula Cartera
    val valoracion = remember(listaOperaciones, stakings, monedas, preciosEarn) { valorarCartera(listaOperaciones, stakings, monedas, preciosEarn) }
    // Lo que compartes sale de la misma valoración que Cartera, con Earn sumado a su cripto (B3)
    val posiciones = remember(valoracion, stakings, preciosEarn) { posicionesConEarn(valoracion, stakings, preciosEarn) }
    val estadisticas = remember(listaOperaciones, posiciones) { calcularEstadisticas(listaOperaciones, posiciones) }
    // Mientras se elimina la cuenta, lo que va desapareciendo no cambia de pantalla ni se vuelve a subir
    var eliminando by rememberSaveable { mutableStateOf(false) }
    val perfilListo = estadoPerfil is EstadoPerfil.Listo && !eliminando
    LaunchedEffect(estadisticas, configAmigos, configCargada, perfilListo, operacionesCargadas, monedas.isNotEmpty(), avisoMercado, valoracion.earnCompleto) {
        // Sin precios de mercado los porcentajes serían de coste, no de valor: se espera a tenerlos.
        // Tampoco se publica hasta tener las operaciones de la cuenta, para no subir una cartera vacía al arrancar
        if (perfilListo && configCargada && operacionesCargadas && ((monedas.isNotEmpty() && avisoMercado == null && valoracion.earnCompleto) || listaOperaciones.isEmpty())) {
            amigosRepo.publicar(estadisticas)
        }
    }
    LaunchedEffect(stakings) {
        earnViewModel.vigilarSubnets(stakings.filter { it.tipo == TipoStaking.SUBNET && it.activo }.mapNotNull { it.netuid })
    }
    val mensajesContacto by app.contacto.mensajes.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val mostrarAviso: (Aviso) -> Unit = { aviso ->
        scope.launch { snackbarHostState.mostrarAviso(aviso) }
    }
    val mostrarError: (String) -> Unit = { texto -> mostrarAviso(Aviso(texto, esError = true)) }
    // Antes de cerrar un formulario con algo escrito se pregunta, con la flecha o con el botón Atrás
    val cambios = remember { CambiosSinGuardar() }
    val cerrar: () -> Unit = { navController.popBackStack() }
    val volver: () -> Unit = { cambios.salir(cerrar) }
    fun restaurar(op: OperacionEntity) = viewModel.guardar(op) { resultado ->
        mostrarAviso(
            if (resultado == ResultadoGuardado.RECHAZADO) Aviso("No se ha podido recuperar la operación", esError = true)
            else Aviso("Operación recuperada")
        )
    }

    // Si Firestore rechaza un staking, se avisa (si no, aparecería un momento y desaparecería)
    LaunchedEffect(Unit) {
        app.staking.errores.collect { texto -> mostrarError(texto) }
    }

    // Alertas: el backend las revisa cada 5 min. Las que dependen de tus datos (precio medio, staking, cartera)
    // se recalculan aquí cuando cambian tus operaciones o tu staking, una vez cargados
    val alertas by app.alertas.alertas.collectAsStateWithLifecycle()
    val stakingsCargados by app.staking.cargados.collectAsStateWithLifecycle()
    val datosAlertas = remember(listaOperaciones, stakings, preciosEarn) { DatosAlertas(listaOperaciones, stakings, preciosEarn) }
    LaunchedEffect(alertas, datosAlertas, operacionesCargadas, stakingsCargados) {
        if (operacionesCargadas && stakingsCargados && alertas.isNotEmpty()) {
            datosAlertas.recalcular(alertas).forEach(app.alertas::recalcular)
        }
    }
    // Lo que han avisado desde la última vez que se miraron, para quien tiene las notificaciones apagadas o no las vio
    val cuentaAlertas = usuarioActual?.uid
    var vistoHasta by remember(cuentaAlertas) { mutableStateOf(cuentaAlertas?.let(app.preferencias::alertasVistas) ?: 0L) }
    val abiertaDesde = remember(cuentaAlertas) { System.currentTimeMillis() }
    val sinVer = remember(alertas, vistoHasta) { avisosSinVer(alertas, vistoHasta) }
    val marcarVistas: () -> Unit = {
        // La hora del aviso la pone el servidor: puede ir por delante de la de este móvil
        vistoHasta = maxOf(System.currentTimeMillis(), sinVer.firstOrNull()?.ultimoAviso ?: 0)
        cuentaAlertas?.let { app.preferencias.guardarAlertasVistas(it, vistoHasta) }
    }
    LaunchedEffect(Unit) {
        app.alertas.errores.collect { texto -> mostrarError(texto) }
    }
    LaunchedEffect(abrirAlertas, usuarioActual) {
        if (abrirAlertas && usuarioActual != null) {
            // Un aviso de otra cuenta (llegado antes de cerrar sesión) no abre las alertas de esta
            if (uidAviso.isNullOrEmpty() || uidAviso == usuarioActual?.uid) {
                navController.navigate(Ruta.AlertasScreen.path) { launchSingleTop = true }
            } else {
                onAlertaAvisoVista()
            }
            onAlertasAbiertas()
        }
    }

    // Al cambiar la contraseña o el correo desde el enlace, Firebase cierra las sesiones abiertas: se vuelve a entrar
    LaunchedEffect(usuarioActual) {
        val rutaActual = navController.currentDestination?.route
        val rutasSinSesion = listOf(Ruta.IniciarSesionScreen.path, Ruta.RegistroScreen.path, Ruta.RecuperarContrasenaScreen.path)
        if (usuarioActual == null && rutaActual != null && rutaActual !in rutasSinSesion) {
            navController.navigate(Ruta.IniciarSesionScreen.path) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    LaunchedEffect(usuarioActual?.uid) { if (usuarioActual != null) eliminando = false }

    // Una cuenta sin perfil (recién creada, o de antes de existir el formulario) va directa a crearlo
    LaunchedEffect(estadoPerfil, usuarioActual) {
        val rutaActual = navController.currentDestination?.route
        if (usuarioActual != null && estadoPerfil == EstadoPerfil.SinPerfil && !eliminando &&
            rutaActual != null && rutaActual != Ruta.CrearPerfilScreen.path
        ) {
            navController.navigate(Ruta.CrearPerfilScreen.path) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    val cerrarSesion: () -> Unit = {
        scope.launch {
            app.dispositivos.olvidar()
            cuentaViewModel.cerrarSesion()
            app.cuentas.olvidarGoogle(app)
            // Los avisos de esta cuenta que sigan en la barra no se quedan para la siguiente
            androidx.core.app.NotificationManagerCompat.from(app).cancelAll()
            // La última foto hecha con la cámara para el avatar no debe quedar para la siguiente cuenta
            java.io.File(app.cacheDir, "fotos").deleteRecursively()
        }
        navController.navigate(Ruta.IniciarSesionScreen.path) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        PreguntaCambiosSinGuardar(cambios)
        val navegacion: @Composable () -> Unit = {
            NavHost(
                navController = navController,
                startDestination = destinoInicial,
                enterTransition = { if (entreSecciones()) PasoPantalla.entraSeccion() else PasoPantalla.entra(avanza = true) },
                exitTransition = { if (entreSecciones()) PasoPantalla.saleSeccion() else PasoPantalla.sale(avanza = true) },
                popEnterTransition = { if (entreSecciones()) PasoPantalla.entraSeccion() else PasoPantalla.entra(avanza = false) },
                popExitTransition = { if (entreSecciones()) PasoPantalla.saleSeccion() else PasoPantalla.sale(avanza = false) },
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            ) {

                composable(Ruta.IniciarSesionScreen.path) {
                    IniciarSesionScreen(
                        estado = estadoCuenta,
                        nota = CUENTA_ELIMINADA.takeIf { eliminando },
                        onIniciarSesion = { email, contrasena ->
                            cuentaViewModel.iniciarSesion(email, contrasena) {
                                navController.irAInicioBorrandoHistorial()
                            }
                        },
                        onIrARegistro = {
                            cuentaViewModel.limpiarError()
                            navController.navigate(Ruta.RegistroScreen.path) {
                                popUpTo(Ruta.IniciarSesionScreen.path)
                                launchSingleTop = true
                            }
                        },
                        onCambioCampo = cuentaViewModel::limpiarError,
                        onGoogle = { cuentaViewModel.entrarConGoogle(accionesCuenta) { navController.irAInicioBorrandoHistorial() } },
                        onOlvidada = { correo ->
                            cuentaViewModel.limpiarError()
                            navController.navigate(Ruta.RecuperarContrasenaScreen.crearRuta(correo)) { launchSingleTop = true }
                        }
                    )
                }

                composable(
                    route = Ruta.RecuperarContrasenaScreen.path,
                    arguments = listOf(navArgument("correo") { type = NavType.StringType; defaultValue = "" })
                ) { backStackEntry ->
                    RecuperarContrasenaScreen(
                        correoInicial = backStackEntry.arguments?.getString("correo").orEmpty(),
                        cuenta = accionesCuenta,
                        onVolver = volver
                    )
                }

                composable(Ruta.CuentaScreen.path) {
                    acceso?.let { datosCuenta ->
                        CuentaScreen(datosCuenta, accionesCuenta, onActualizado = { acceso = it }, onEliminando = { eliminando = it }, onVolver = volver)
                    }
                }

                composable(Ruta.RegistroScreen.path) {
                    RegistroScreen(
                        estado = estadoCuenta,
                        onRegistrar = { email, contrasena, repetir ->
                            cuentaViewModel.registrar(email, contrasena, repetir) {
                                navController.navigate(Ruta.CrearPerfilScreen.path) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                }
                            }
                        },
                        onIrAInicioSesion = {
                            cuentaViewModel.limpiarError()
                            if (!navController.popBackStack(Ruta.IniciarSesionScreen.path, inclusive = false)) {
                                navController.navigate(Ruta.IniciarSesionScreen.path)
                            }
                        },
                        onCambioCampo = cuentaViewModel::limpiarError,
                        onGoogle = { cuentaViewModel.entrarConGoogle(accionesCuenta) { navController.irAInicioBorrandoHistorial() } }
                    )
                }

                composable(Ruta.CrearPerfilScreen.path) {
                    // Cuenta nueva con correo: hasta abrir el enlace que le ha llegado no se sigue
                    if (acceso?.verificado == false) {
                        VerificarCorreoScreen(
                            correo = acceso?.correo.orEmpty(),
                            cuenta = accionesCuenta,
                            onActualizado = { acceso = it },
                            onSalir = cerrarSesion
                        )
                        return@composable
                    }
                    val perfilViewModel: CrearPerfilViewModel =
                        viewModel(factory = CrearPerfilViewModelFactory(app, app.perfiles, null, null))
                    CrearPerfilScreen(
                        viewModel = perfilViewModel,
                        onGuardado = {
                            // Último paso de la bienvenida: elegir el tema de la app
                            navController.navigate(Ruta.ElegirTemaScreen.crearRuta(bienvenida = true)) {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                        },
                        onSalir = null,
                        onCerrarSesion = cerrarSesion
                    )
                }

                composable(
                    route = Ruta.ElegirTemaScreen.path,
                    arguments = listOf(navArgument("bienvenida") { type = NavType.BoolType; defaultValue = false })
                ) { backStackEntry ->
                    val bienvenida = backStackEntry.arguments?.getBoolean("bienvenida") == true
                    val temaActual by app.preferencias.tema.collectAsStateWithLifecycle()
                    // El perfil ya está creado: Atrás salta este paso en vez de cerrar la app
                    BackHandler(enabled = bienvenida) { navController.irAInicioBorrandoHistorial() }
                    ElegirTemaScreen(
                        temaActual = temaActual,
                        bienvenida = bienvenida,
                        onElegir = { elegido ->
                            app.preferencias.cambiarTema(elegido)
                            if (bienvenida) navController.irAInicioBorrandoHistorial()
                            else {
                                mostrarAviso(Aviso("Tema cambiado", "Ahora usas «${elegido.nombre}»"))
                                volver()
                            }
                        },
                        onVolver = volver
                    )
                }

                composable(Ruta.EditarPerfilScreen.path) {
                    val listo = estadoPerfil as? EstadoPerfil.Listo
                    val perfilViewModel: CrearPerfilViewModel = viewModel(
                        factory = CrearPerfilViewModelFactory(app, app.perfiles, listo?.perfil, listo?.foto)
                    )
                    CrearPerfilScreen(
                        viewModel = perfilViewModel,
                        onGuardado = cerrar,
                        onSalir = volver
                    )
                }

                composable(Ruta.InicioScreen.path) {
                    InicioScreen(
                        operaciones = listaOperaciones,
                        estadoMercado = estadoMercado,
                        onNuevaOperacionClick = {
                            navController.navigate(Ruta.FormularioNuevaOperacionScreen.crearRuta())
                        },
                        onSaldoInicialClick = { navController.navigate(Ruta.FormularioNuevaOperacionScreen.rutaSaldo()) },
                        onCriptoClick = { cripto ->
                            navController.navigate(Ruta.DetalleCriptoScreen.crearRuta(cripto.name))
                        },
                        stakings = stakings,
                        preciosEarn = preciosEarn,
                        onEarnClick = { navController.navigate(Ruta.EarnScreen.path) },
                        onHistorialClick = { navController.navigate(Ruta.ListaOperacionesScreen.crearRuta()) },
                        historicos = historicos,
                        onCargarHistoricos = mercadoViewModel::cargarHistoricos,
                        verPeso = verPeso,
                        onCambiarVerPeso = app.preferencias::cambiarVerPeso,
                        alertasActivas = alertas.count { it.vigilando },
                        onAlertasClick = { navController.navigate(Ruta.AlertasScreen.path) },
                        cargaOperaciones = cargaOperaciones,
                        cambiosRechazados = cambiosRechazados.size,
                        onAnadirCompra = { cripto, venta -> navController.navigate(Ruta.FormularioNuevaOperacionScreen.rutaCompra(cripto.name, venta)) },
                        avisos = {
                            AlertasSinVer(
                                sinVer, abiertaDesde, onCerrar = marcarVistas,
                                onVer = { navController.navigate(Ruta.AlertasScreen.path) { launchSingleTop = true } },
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                    )
                }

                composable(Ruta.EarnScreen.path) {
                    EarnScreen(
                        stakings = stakings,
                        precios = preciosEarn,
                        onVolver = volver,
                        onStakingClick = { navController.navigate(Ruta.DetalleStakingScreen.crearRuta(it.id)) },
                        onNuevoStaking = { navController.navigate(Ruta.NuevoStakingScreen.path) },
                        onContacto = { navController.navigate(Ruta.ContactoScreen.crearRuta(staking = true)) },
                        valoracion = valoracion,
                        onCriptoClick = { navController.navigate(Ruta.DetalleCriptoScreen.crearRuta(it.name)) }
                    )
                }

                composable(Ruta.NuevoStakingScreen.path) {
                    // Unidades de cada cripto en la cartera (sin lo que ya está en staking)
                    val unidadesCartera = valoracion.posiciones
                    NuevoStakingScreen(
                        precios = preciosEarn,
                        unidadesEnCartera = { cripto -> unidadesCartera.find { it.cripto == cripto }?.unidades ?: 0.0 },
                        onVigilarSubnet = { earnViewModel.vigilarSubnets(listOf(it)) },
                        onGuardar = { staking, saldo ->
                            // El saldo inicial va antes: sin él, el staking sacaría de la cartera unidades que no están
                            saldo?.let { viewModel.guardar(it) }
                            app.staking.guardar(staking)
                            mostrarAviso(Aviso("Staking guardado", "${formatearUnidades(staking.cantidad)} ${staking.simbolo}"))
                            cerrar()
                        },
                        onVolver = volver,
                        onContacto = { navController.navigate(Ruta.ContactoScreen.crearRuta(staking = true)) },
                        onAviso = mostrarAviso
                    )
                }

                composable(
                    route = Ruta.DetalleStakingScreen.path,
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("id").orEmpty()
                    val staking = stakings.find { it.id == id }
                    DetalleStakingScreen(
                        staking = staking,
                        precios = preciosEarn,
                        onVolver = volver,
                        onRetirar = { fecha, recibida, devolver ->
                            app.staking.marcarRetirado(id, fecha, recibida, devolver)
                            mostrarAviso(Aviso("Staking retirado", staking?.nombre))
                        },
                        onEliminar = {
                            app.staking.eliminar(id)
                            mostrarAviso(Aviso("Staking eliminado", staking?.nombre, accion = staking?.let { s ->
                                AccionAviso("Deshacer") { app.staking.guardar(s) }
                            }))
                            volver()
                        },
                        onAviso = mostrarAviso,
                        onAvisar = { navController.navigate(Ruta.NuevaAlertaScreen.crearRuta(staking = id)) }
                    )
                }

                composable(
                    route = Ruta.ContactoScreen.path,
                    arguments = listOf(navArgument("staking") { type = NavType.BoolType; defaultValue = false })
                ) { backStackEntry ->
                    ContactoScreen(
                        mensajes = mensajesContacto,
                        tipoInicial = if (backStackEntry.arguments?.getBoolean("staking") == true) TipoMensaje.STAKING else TipoMensaje.SUGERENCIA,
                        onEnviar = { tipo, plataforma, texto ->
                            app.contacto.enviar(tipo, plataforma, texto, (estadoPerfil as? EstadoPerfil.Listo)?.perfil?.usuario)
                        },
                        onVolver = volver,
                        onAviso = mostrarAviso
                    )
                }

                composable(
                    route = Ruta.BuscarCriptoScreen.path + "?siguiendo={siguiendo}",
                    arguments = listOf(navArgument("siguiendo") { type = NavType.BoolType; defaultValue = false })
                ) { entrada ->
                    val desdePerfil = entrada.arguments?.getBoolean("siguiendo") == true
                    BuscarCriptoScreen(
                        estado = estadoMercado,
                        onReintentar = reintentar,
                        // Como sección de la barra inferior no hay adónde volver
                        onVolver = volver.takeIf { desdePerfil },
                        onCriptoClick = { cripto ->
                            navController.navigate(Ruta.DetalleCriptoScreen.crearRuta(cripto.name))
                        },
                        siguiendo = configAmigos.watchlist,
                        mostrarSiguiendo = desdePerfil,
                        enCartera = posiciones.filter { it.unidades > 0 }.mapNotNull { it.cripto?.name },
                        onSeguir = if (configCargada) { { cripto ->
                            amigosRepo.cambiarConfig { c ->
                                c.copy(watchlist = if (cripto.name in c.watchlist) c.watchlist - cripto.name else c.watchlist + cripto.name)
                            }
                        } } else null
                    )
                }

                composable(
                    route = Ruta.DetalleCriptoScreen.path,
                    arguments = listOf(navArgument("cripto") { type = NavType.StringType })
                ) { backStackEntry ->
                    val cripto = Criptomoneda.desdeNombreGuardado(
                        backStackEntry.arguments?.getString("cripto").orEmpty()
                    ) ?: Criptomoneda.BITCOIN

                    DetalleCriptoScreen(
                        cripto = cripto,
                        moneda = monedas.find { it.id == cripto.idCoinGecko },
                        operaciones = listaOperaciones,
                        onVolver = volver,
                        onOperar = {
                            navController.navigate(Ruta.FormularioNuevaOperacionScreen.crearRuta(cripto.name))
                        },
                        siguiendo = cripto.name in configAmigos.watchlist,
                        onSeguir = if (configCargada) { {
                            amigosRepo.cambiarConfig { c ->
                                c.copy(watchlist = if (cripto.name in c.watchlist) c.watchlist - cripto.name else c.watchlist + cripto.name)
                            }
                        } } else null,
                        stakings = stakings,
                        preciosEarn = preciosEarn,
                        preciosGuardados = avisoMercado != null,
                        actualizado = actualizadoMercado,
                        historicos = historicos,
                        onCargarHistorico = { id, dias -> mercadoViewModel.cargarHistoricos(listOf(id), dias) },
                        onHistorial = { navController.navigate(Ruta.ListaOperacionesScreen.crearRuta(cripto.name)) },
                        onAvisar = { navController.navigate(Ruta.NuevaAlertaScreen.crearRuta(cripto = cripto.name)) }
                    )
                }

                composable(
                    route = Ruta.FormularioNuevaOperacionScreen.path,
                    arguments = listOf(
                        navArgument("cripto") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("editar") { type = NavType.StringType; defaultValue = "" },
                        navArgument("saldo") { type = NavType.BoolType; defaultValue = false },
                        navArgument("venta") { type = NavType.LongType; defaultValue = 0L }
                    )
                ) { backStackEntry ->
                    val criptoInicial = backStackEntry.arguments?.getString("cripto")
                        ?.let { Criptomoneda.desdeNombreGuardado(it) }
                    val idEditar = backStackEntry.arguments?.getString("editar").orEmpty()
                    val operacionEditar = listaOperaciones.find { it.id == idEditar }

                    // Al editar se espera a tener la operación, para que el formulario salga relleno
                    if (idEditar.isEmpty() || operacionEditar != null) {
                        FormularioNuevaOperacion(
                            onGuardar = { operacion, alAcabar -> viewModel.guardar(operacion, alAcabar) },
                            criptoInicial = criptoInicial,
                            monedas = monedas,
                            onVolver = volver,
                            onGuardada = {
                                if (operacionEditar != null) cerrar()
                                else navController.popBackStack(Ruta.InicioScreen.path, inclusive = false)
                            },
                            onAviso = mostrarAviso,
                            operacionEditar = operacionEditar,
                            operaciones = listaOperaciones + ajustesCartera(stakings),
                            rechazadasEnOperaciones = true,
                            empezarPorSaldo = backStackEntry.arguments?.getBoolean("saldo") == true,
                            ventaSinCompra = backStackEntry.arguments?.getLong("venta")?.takeIf { it > 0 }
                        )
                    }
                }

                composable(Ruta.PerfilScreen.path) {
                    val temaActual by app.preferencias.tema.collectAsStateWithLifecycle()
                    PerfilScreen(
                        perfil = (estadoPerfil as? EstadoPerfil.Listo)?.perfil,
                        avatar = estadoPerfil.avatar(),
                        iniciales = estadoPerfil.iniciales(),
                        onEditarPerfil = { navController.navigate(Ruta.EditarPerfilScreen.path) },
                        operaciones = listaOperaciones,
                        onOperacionesClick = { navController.navigate(Ruta.ListaOperacionesScreen.crearRuta()) },
                        onAjustesClick = { navController.navigate(Ruta.AjustesScreen.path) },
                        onCerrarSesion = cerrarSesion,
                        solicitudesPendientes = solicitudesRecibidas.size,
                        privacidadNueva = configCargada && !configAmigos.privacidadVista,
                        onAmigosClick = { navController.navigate(Ruta.AmigosScreen.crearRuta()) },
                        onPrivacidadClick = { navController.navigate(Ruta.PrivacidadScreen.path) },
                        onContactoClick = { navController.navigate(Ruta.ContactoScreen.crearRuta()) },
                        onCambiarAvatar = { dibujo, color, fondo ->
                            scope.launch {
                                val resultado = app.perfiles.cambiarAvatar(dibujo, color, fondo)
                                if (resultado is ResultadoCuenta.Error) mostrarError(resultado.mensaje)
                            }
                        },
                        fotos = { preparando, lista -> BotonesFotoPerfil(preparando, lista) },
                        onCambiarFoto = { jpeg ->
                            scope.launch {
                                val resultado = app.perfiles.cambiarFoto(jpeg)
                                if (resultado is ResultadoCuenta.Error) mostrarError(resultado.mensaje)
                            }
                        },
                        stakingsActivos = stakings.count { it.activo },
                        siguiendo = configAmigos.watchlist.size,
                        onEarnClick = { navController.navigate(Ruta.EarnScreen.path) },
                        onSiguiendoClick = { navController.navigate(Ruta.BuscarCriptoScreen.path + "?siguiendo=true") },
                        numeroAmigos = amigos.size,
                        nombreTema = temaActual.nombre,
                        onCuentaClick = { navController.navigate(Ruta.CuentaScreen.path) },
                        correoSinConfirmar = acceso?.verificado == false
                    )
                }

                composable(
                    route = Ruta.AmigosScreen.path,
                    arguments = listOf(navArgument("pestana") { type = NavType.IntType; defaultValue = 0 })
                ) { backStackEntry ->
                    AmigosScreen(
                        amigos = amigos,
                        recibidas = solicitudesRecibidas,
                        pestanaInicial = backStackEntry.arguments?.getInt("pestana") ?: 0,
                        onBuscar = amigosRepo::buscar,
                        onEnviar = amigosRepo::enviarSolicitud,
                        onAceptar = amigosRepo::aceptar,
                        onRechazar = amigosRepo::rechazar,
                        onAmigoClick = { uid -> navController.navigate(Ruta.AmigoPerfilScreen.crearRuta(uid)) },
                        onVolver = volver,
                        onMensaje = mostrarError
                    )
                }

                composable(
                    route = Ruta.AmigoPerfilScreen.path,
                    arguments = listOf(navArgument("uid") { type = NavType.StringType })
                ) { backStackEntry ->
                    val uid = backStackEntry.arguments?.getString("uid").orEmpty()
                    AmigoPerfilScreen(
                        amigo = amigos.find { it.uid == uid },
                        onVolver = volver,
                        onYSi = { navController.navigate(Ruta.YSiScreen.crearRuta(uid)) },
                        onEliminar = {
                            scope.launch {
                                runCatching { amigosRepo.eliminarAmigo(uid) }
                                    .onSuccess { volver() }
                                    .onFailure { mostrarError("No se ha podido eliminar. Revisa tu conexión") }
                            }
                        }
                    )
                }

                composable(Ruta.AlertasScreen.path) {
                    LaunchedEffect(sinVer) { if (sinVer.isNotEmpty()) marcarVistas() }
                    AlertasScreen(
                        alertas = alertas,
                        datos = datosAlertas,
                        onVolver = volver,
                        onNueva = { navController.navigate(Ruta.NuevaAlertaScreen.crearRuta()) },
                        onActivar = app.alertas::activar,
                        onEliminar = { alerta ->
                            app.alertas.eliminar(alerta.id)
                            mostrarAviso(Aviso("Alerta borrada", tituloAlerta(alerta), accion = AccionAviso("Deshacer") {
                                app.alertas.guardar(alerta.paraRestaurar())
                            }))
                        },
                        permisoAvisos = { PermisoAvisos() },
                        estadoAvisos = { EstadoAvisosAndroid() },
                        alertaInicial = alertaAviso,
                        onAlertaInicialVista = onAlertaAvisoVista
                    )
                }

                composable(
                    route = Ruta.NuevaAlertaScreen.path,
                    arguments = listOf(
                        navArgument("cripto") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("staking") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { backStackEntry ->
                    NuevaAlertaScreen(
                        datos = datosAlertas,
                        criptoInicial = backStackEntry.arguments?.getString("cripto")?.let { Criptomoneda.desdeNombreGuardado(it) },
                        stakingInicial = backStackEntry.arguments?.getString("staking"),
                        onCrear = { alerta ->
                            app.alertas.guardar(alerta)
                            mostrarAviso(Aviso("Alerta creada", tituloAlerta(alerta)))
                            // Se quita el formulario y se enseña «Mis alertas» (si se venía de ella, no se duplica)
                            navController.popBackStack()
                            navController.navigate(Ruta.AlertasScreen.path) { launchSingleTop = true }
                        },
                        onVolver = volver,
                        alertas = alertas,
                        dondeLlega = dondeLlegaElAviso()
                    )
                }

                composable(Ruta.PrivacidadScreen.path) {
                    LaunchedEffect(configCargada) {
                        if (configCargada && !configAmigos.privacidadVista) {
                            amigosRepo.cambiarConfig { it.copy(privacidadVista = true) }
                        }
                    }
                    PrivacidadScreen(
                        config = configAmigos,
                        estadisticas = estadisticas,
                        onCambio = amigosRepo::cambiarConfig,
                        onVolver = volver
                    )
                }

                composable(
                    route = Ruta.YSiScreen.path,
                    arguments = listOf(navArgument("amigo") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    })
                ) { backStackEntry ->
                    YSiScreen(
                        amigos = amigos,
                        amigoInicial = backStackEntry.arguments?.getString("amigo"),
                        operaciones = listaOperaciones,
                        monedas = monedas,
                        precioEnFecha = app.mercadoRepositorio::precioEnFecha,
                        onVolver = volver
                    )
                }

                composable(Ruta.ResumenScreen.path) {
                    // Los precios al empezar la semana que ya se fijaron en este móvil: «al empezar» no cambia
                    var preciosLunes by remember(usuarioActual?.uid) {
                        mutableStateOf(usuarioActual?.uid?.let { app.resumenes.preciosLunes(it, semanaDe(System.currentTimeMillis())) }.orEmpty())
                    }
                    ResumenScreen(
                        guardados = remember(usuarioActual?.uid) { usuarioActual?.uid?.let(app.resumenes::guardados).orEmpty() },
                        amigos = amigos,
                        generar = generar@{
                            val uid = usuarioActual?.uid ?: return@generar null
                            // La semana en curso (desde el lunes), con lo aportado separado del resultado
                            val ahora = System.currentTimeMillis()
                            val lunes = inicioSemana(semanaDe(ahora))
                            val fijos = app.resumenes.preciosLunes(uid, semanaDe(ahora))
                            val semana = calcularSemanaCartera(listaOperaciones, stakings, preciosEarn, monedas, actualizadoMercado, historicos, lunes, minOf(ahora, actualizadoMercado), fijos)
                            app.resumenes.guardarPreciosLunes(uid, semanaDe(ahora), semana.preciosInicio)
                            app.resumenes.deEstaSemana(
                                uid,
                                datosSemana(
                                    listaOperaciones, estadisticas, amigos, configAmigos, (estadoPerfil as? EstadoPerfil.Listo)?.perfil,
                                    ahora = ahora, semana = semana, inicio = lunes
                                )
                            )
                        },
                        onVerNovedades = { navController.navigate(Ruta.AmigosScreen.crearRuta(novedades = true)) },
                        operaciones = listaOperaciones,
                        stakings = stakings,
                        preciosEarn = preciosEarn,
                        monedas = monedas,
                        actualizado = actualizadoMercado,
                        historicos = historicos,
                        onCargarHistoricos = mercadoViewModel::cargarHistoricos,
                        preciosLunes = preciosLunes,
                        onPreciosLunes = { nuevos ->
                            usuarioActual?.uid?.let { uid ->
                                val semanaActual = semanaDe(System.currentTimeMillis())
                                app.resumenes.guardarPreciosLunes(uid, semanaActual, nuevos)
                                preciosLunes = app.resumenes.preciosLunes(uid, semanaActual)
                            }
                        },
                        iaActivada = resumenConIA,
                        onHistorial = { navController.navigate(Ruta.ListaOperacionesScreen.crearRuta()) },
                        onOperacionClick = { id -> navController.navigate(Ruta.DetalleScreen.crearRuta(id)) }
                    )
                }

                composable(Ruta.AjustesScreen.path) {
                    val temaActual by app.preferencias.tema.collectAsStateWithLifecycle()
                    AjustesScreen(
                        modoOscuro = modoOscuro,
                        onModoOscuroChange = onModoOscuroChange,
                        tema = temaActual,
                        onTemaClick = { navController.navigate(Ruta.ElegirTemaScreen.crearRuta()) },
                        onVolver = volver,
                        resumenConIA = usuarioActual?.let { resumenConIA },
                        onResumenConIA = { activar ->
                            usuarioActual?.uid?.let { uid ->
                                app.resumenes.cambiarUsoIA(uid, activar)
                                resumenConIA = app.resumenes.usaIA(uid)
                            }
                        },
                        extra = {
                            AlmacenamientoMercado(
                                cache = app.cacheMercado,
                                permitirMovil = permitirMovil,
                                onMovil = {
                                    app.redMercado.permitirMovil = it
                                    permitirMovil = it
                                }
                            )
                        }
                    )
                }

                composable(
                    route = Ruta.ListaOperacionesScreen.path,
                    arguments = listOf(navArgument("cripto") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { backStackEntry ->
                    val criptoFiltro = backStackEntry.arguments?.getString("cripto")?.let { Criptomoneda.desdeNombreGuardado(it) }
                    PantallaPrincipal(
                        onAviso = mostrarAviso,
                        stakings = stakings,
                        precioEn = remember(listaOperaciones, monedas, actualizadoMercado, historicos) {
                            preciosDeEntonces(idsSinPrecio(listaOperaciones), monedas, actualizadoMercado, historicos)
                        },
                        viewModel = viewModel,
                        onOperacionClick = { id ->
                            navController.navigate(Ruta.DetalleScreen.crearRuta(id))
                        },
                        onNuevaOperacionClick = {
                            navController.navigate(Ruta.FormularioNuevaOperacionScreen.crearRuta(criptoFiltro?.name))
                        },
                        onVolver = volver,
                        criptoInicial = criptoFiltro
                    )
                }

                composable(
                    route = Ruta.DetalleScreen.path,
                    arguments = listOf(navArgument("operacionId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("operacionId").orEmpty()
                    val detalleViewModel: DetalleOperacionViewModel =
                        viewModel(factory = DetalleOperacionViewModelFactory(app.repositorio))

                    Column {
                        BarraSuperior(titulo = "Detalle", onVolver = volver)
                        DetalleOperacionScreen(
                            operacionId = id,
                            viewModel = detalleViewModel,
                            onVolver = volver,
                            onEditar = { idOperacion ->
                                navController.navigate(Ruta.FormularioNuevaOperacionScreen.rutaEditar(idOperacion))
                            },
                            onEliminada = { op ->
                                mostrarAviso(Aviso("Operación eliminada", accion = AccionAviso("Deshacer") { restaurar(op) }))
                            }
                        )
                    }
                }
            }
            // Después del NavHost, para ir por delante de su «Atrás»
            BackHandler(enabled = cambios.hay) { cambios.salir(cerrar) }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                val entrada by navController.currentBackStackEntryAsState()
                val buscador = entrada?.destination?.route?.substringBefore('?') == Ruta.BuscarCriptoScreen.path
                val error = (estadoMercado as? MercadoUiState.Error)?.mensaje
                val aviso = when {
                    !perfilListo -> null
                    error != null -> if (buscador) null else error
                    avisoMercado != null -> "$avisoMercado · Precios del ${fechaMercado(actualizadoMercado)}"
                    estadoMercado is MercadoUiState.Exito && avisoEarn != null &&
                        stakings.any { it.activo && it.tipo == TipoStaking.SUBNET } -> "Subnets · $avisoEarn"
                    else -> null
                }
                if (aviso != null) {
                    val actualizando = (avisoMercado ?: avisoEarn.takeIf { error == null }) == "Actualizando"
                    AvisoMercado(aviso, if (actualizando) null else reintentar)
                }
                Box(Modifier.weight(1f)) {
                    CompositionLocalProvider(LocalRecarga provides RecargaMercado(revision, aviso != null, reintentar), LocalCambiosSinGuardar provides cambios) {
                        navegacion()
                    }
                }
                val seccion = entrada?.seccionMovil
                // Con el teclado abierto la barra solo quitaría sitio
                if (seccion != null && WindowInsets.ime.getBottom(LocalDensity.current) == 0) BarraMonera(
                    actual = seccion,
                    onSeccion = navController::irASeccion,
                    onNueva = { navController.navigate(Ruta.FormularioNuevaOperacionScreen.crearRuta()) },
                    avisoPerfil = solicitudesRecibidas.isNotEmpty()
                )
            }
            // Los avisos salen arriba para no tapar nunca los botones flotantes de abajo
            AvisoHost(
                estado = snackbarHostState,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

/** Abre la pantalla principal y borra el historial, para que "atrás" no vuelva al inicio de sesión. */
private fun NavHostController.irAInicioBorrandoHistorial() {
    navigate(Ruta.InicioScreen.path) {
        popUpTo(graph.id) { inclusive = true }
    }
}

/** La sección de la barra inferior que se está viendo, o null si se está dentro de otra pantalla. */
private val NavBackStackEntry.seccionMovil: SeccionMovil?
    get() = when (destination.route) {
        Ruta.InicioScreen.path -> SeccionMovil.CARTERA
        // «Siguiendo», desde Perfil, es la misma pantalla pero con «volver»
        Ruta.BuscarCriptoScreen.path + "?siguiendo={siguiendo}" ->
            SeccionMovil.MERCADO.takeIf { arguments?.getBoolean("siguiendo") != true }
        Ruta.ResumenScreen.path -> SeccionMovil.SEMANA
        Ruta.PerfilScreen.path -> SeccionMovil.PERFIL
        else -> null
    }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.entreSecciones(): Boolean =
    initialState.seccionMovil != null && targetState.seccionMovil != null

/** Cambia de sección. La Cartera queda siempre debajo («atrás» vuelve a ella) y cada sección recuerda dónde estaba. */
private fun NavHostController.irASeccion(seccion: SeccionMovil) {
    if (currentBackStackEntry?.seccionMovil == seccion) return
    val ruta = when (seccion) {
        SeccionMovil.CARTERA -> {
            popBackStack(Ruta.InicioScreen.path, inclusive = false, saveState = true)
            return
        }
        SeccionMovil.MERCADO -> Ruta.BuscarCriptoScreen.path
        SeccionMovil.SEMANA -> Ruta.ResumenScreen.path
        SeccionMovil.PERFIL -> Ruta.PerfilScreen.path
    }
    navigate(ruta) {
        popUpTo(Ruta.InicioScreen.path) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
