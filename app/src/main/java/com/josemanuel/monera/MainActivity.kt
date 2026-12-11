package com.josemanuel.monera

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.navigation.Ruta
import com.josemanuel.monera.ui.screens.AjustesScreen
import com.josemanuel.monera.ui.screens.BuscarCriptoScreen
import com.josemanuel.monera.ui.screens.DetalleCriptoScreen
import com.josemanuel.monera.ui.screens.DetalleOperacionScreen
import com.josemanuel.monera.ui.screens.FormularioNuevaOperacion
import com.josemanuel.monera.ui.screens.InicioScreen
import com.josemanuel.monera.ui.screens.PantallaPrincipal
import com.josemanuel.monera.ui.screens.PerfilScreen
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.viewmodel.DetalleOperacionViewModel
import com.josemanuel.monera.viewmodel.DetalleOperacionViewModelFactory
import com.josemanuel.monera.viewmodel.MercadoUiState
import com.josemanuel.monera.viewmodel.MercadoViewModel
import com.josemanuel.monera.viewmodel.MercadoViewModelFactory
import com.josemanuel.monera.viewmodel.OperacionViewModel
import com.josemanuel.monera.viewmodel.OperacionViewModelFactory
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as MoneraApplication
        val factory = OperacionViewModelFactory(app.repositorio)

        setContent {
            val modoOscuro by app.preferencias.modoOscuro.collectAsStateWithLifecycle()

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

            MoneraTheme(darkTheme = modoOscuro) {
                val viewModel: OperacionViewModel = viewModel(factory = factory)
                MoneraApp(
                    viewModel = viewModel,
                    modoOscuro = modoOscuro,
                    onModoOscuroChange = app.preferencias::cambiarModoOscuro
                )
            }
        }
    }
}

@Composable
fun MoneraApp(
    viewModel: OperacionViewModel,
    modoOscuro: Boolean,
    onModoOscuroChange: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as MoneraApplication

    // Los precios se comparten entre inicio, buscador, detalle y formulario
    val mercadoViewModel: MercadoViewModel =
        viewModel(factory = MercadoViewModelFactory(app.mercadoRepositorio))
    val estadoMercado by mercadoViewModel.uiState.collectAsStateWithLifecycle()
    val monedas = (estadoMercado as? MercadoUiState.Exito)?.monedas.orEmpty()

    val listaOperaciones by viewModel.listaOperaciones.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val mostrarMensaje: (String) -> Unit = { texto ->
        scope.launch { snackbarHostState.showSnackbar(texto) }
    }
    val volver: () -> Unit = { navController.popBackStack() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            NavHost(
                navController = navController,
                startDestination = Ruta.InicioScreen.path,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            ) {

                composable(Ruta.InicioScreen.path) {
                    InicioScreen(
                        operaciones = listaOperaciones,
                        estadoMercado = estadoMercado,
                        onPerfilClick = { navController.navigate(Ruta.PerfilScreen.path) },
                        onBuscarClick = { navController.navigate(Ruta.BuscarCriptoScreen.path) },
                        onNuevaOperacionClick = {
                            navController.navigate(Ruta.FormularioNuevaOperacionScreen.crearRuta())
                        },
                        onCriptoClick = { cripto ->
                            navController.navigate(Ruta.DetalleCriptoScreen.crearRuta(cripto.name))
                        }
                    )
                }

                composable(Ruta.BuscarCriptoScreen.path) {
                    BuscarCriptoScreen(
                        estado = estadoMercado,
                        onReintentar = mercadoViewModel::cargarMonedas,
                        onVolver = volver,
                        onCriptoClick = { cripto ->
                            navController.navigate(Ruta.DetalleCriptoScreen.crearRuta(cripto.name))
                        }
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
                        }
                    )
                }

                composable(
                    route = Ruta.FormularioNuevaOperacionScreen.path,
                    arguments = listOf(navArgument("cripto") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    })
                ) { backStackEntry ->
                    val criptoInicial = backStackEntry.arguments?.getString("cripto")
                        ?.let { Criptomoneda.desdeNombreGuardado(it) }

                    FormularioNuevaOperacion(
                        viewModel = viewModel,
                        criptoInicial = criptoInicial,
                        monedas = monedas,
                        onVolver = volver,
                        onGuardada = {
                            navController.popBackStack(Ruta.InicioScreen.path, inclusive = false)
                        },
                        onMensaje = mostrarMensaje
                    )
                }

                composable(Ruta.PerfilScreen.path) {
                    Column {
                        BarraSuperior(titulo = "Mi perfil", onVolver = volver)
                        PerfilScreen(
                            operaciones = listaOperaciones,
                            onOperacionesClick = { navController.navigate(Ruta.ListaOperacionesScreen.path) },
                            onAjustesClick = { navController.navigate(Ruta.AjustesScreen.path) }
                        )
                    }
                }

                composable(Ruta.AjustesScreen.path) {
                    AjustesScreen(
                        modoOscuro = modoOscuro,
                        onModoOscuroChange = onModoOscuroChange,
                        onVolver = volver
                    )
                }

                composable(Ruta.ListaOperacionesScreen.path) {
                    Column {
                        BarraSuperior(titulo = "Mis operaciones", onVolver = volver)
                        PantallaPrincipal(
                            viewModel = viewModel,
                            onOperacionClick = { id ->
                                navController.navigate(Ruta.DetalleScreen.crearRuta(id))
                            },
                            onNuevaOperacionClick = {
                                navController.navigate(Ruta.FormularioNuevaOperacionScreen.crearRuta())
                            }
                        )
                    }
                }

                composable(
                    route = Ruta.DetalleScreen.path,
                    arguments = listOf(navArgument("operacionId") { type = NavType.IntType })
                ) { backStackEntry ->
                    val id = backStackEntry.arguments?.getInt("operacionId") ?: 0
                    val detalleViewModel: DetalleOperacionViewModel =
                        viewModel(factory = DetalleOperacionViewModelFactory(app.repositorio))

                    Column {
                        BarraSuperior(titulo = "Detalle", onVolver = volver)
                        DetalleOperacionScreen(
                            operacionId = id,
                            viewModel = detalleViewModel,
                            onVolver = volver,
                            onEditar = { }
                        )
                    }
                }
            }
        }
    }
}
