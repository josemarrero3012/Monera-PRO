package com.josemanuel.monera.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.draw.clip
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.screens.ElegirTemaScreen
import com.josemanuel.monera.ui.theme.TemaMonera
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.FichaCripto
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.claveCartera
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.ui.components.AvisoSuave
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.screens.InicioScreen
import com.josemanuel.monera.ui.screens.LocalRecarga
import com.josemanuel.monera.ui.screens.RecargaMercado
import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.MercadoUiState
import com.josemanuel.monera.viewmodel.claveHistorico
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Punto de entrada de la app de iPhone: si no hay sesión, entrar; si la hay, la Cartera. Mismo tema que Android. */
@Composable
fun AppMonera() {
    var tema by remember { mutableStateOf(TemaMonera.desdeId(temaGuardado())) }
    MoneraTheme(darkTheme = isSystemInDarkTheme(), tema = tema) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val auth = remember { Firebase.auth }
            val usuario by auth.authStateChanged.collectAsState(auth.currentUser)
            val uid = usuario?.uid
            if (uid == null) {
                PantallaEntrar()
            } else {
                PantallaPrincipal(uid, tema, onCambiarTema = { elegido ->
                    tema = elegido
                    guardarTema(elegido.name)
                })
            }
        }
    }
}

/** Con sesión: la Cartera y, desde el avatar, el tema y salir. */
@Composable
private fun PantallaPrincipal(uid: String, tema: TemaMonera, onCambiarTema: (TemaMonera) -> Unit) {
    var eligiendoTema by remember { mutableStateOf(false) }
    val perfil by remember(uid) { perfilDe(uid) }.collectAsState(null)
    val scope = rememberCoroutineScope()
    if (eligiendoTema) {
        Box(Modifier.fillMaxSize().background(tema.fondo).safeDrawingPadding()) {
            ElegirTemaScreen(
                temaActual = tema,
                bienvenida = false,
                onElegir = { elegido ->
                    onCambiarTema(elegido)
                    eligiendoTema = false
                },
                onVolver = { eligiendoTema = false }
            )
        }
    } else {
        PantallaCartera(uid) {
            MenuPerfil(
                perfil = perfil,
                onTema = { eligiendoTema = true },
                onSalir = { scope.launch { runCatching { Firebase.auth.signOut() } } }
            )
        }
    }
}

/** Avatar de la esquina, como en Android; en el iPhone abre un menú con el tema y salir. */
@Composable
private fun MenuPerfil(perfil: PerfilCabecera?, onTema: () -> Unit, onSalir: () -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        CirculoAvatar(
            avatar = perfil?.avatar ?: Avatar.Iniciales,
            iniciales = perfil?.iniciales.orEmpty(),
            tamano = Medidas.avatarCabecera,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClickLabel = "Perfil y ajustes") { abierto = true }
        )
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(text = { Text("Cambiar tema") }, onClick = {
                abierto = false
                onTema()
            })
            DropdownMenuItem(text = { Text("Salir") }, onClick = {
                abierto = false
                onSalir()
            })
        }
    }
}

@Composable
private fun PantallaEntrar() {
    var email by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var entrando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = margenPantalla()),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Monera", style = EstilosMonera.cifra, color = MaterialTheme.colorScheme.primary)
        Text("Entra con tu cuenta de Monera", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it }, label = { Text("Correo") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = contrasena, onValueChange = { contrasena = it }, label = { Text("Contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth()
        )
        error?.let {
            Spacer(Modifier.height(10.dp))
            AvisoSuave(it, error = true)
        }
        Spacer(Modifier.height(20.dp))
        BotonPrincipal(
            texto = if (entrando) "Entrando…" else "Entrar",
            onClick = {
                entrando = true
                error = null
                scope.launch {
                    runCatching { Firebase.auth.signInWithEmailAndPassword(email.trim(), contrasena) }
                        .onFailure { error = "No se ha podido entrar. Revisa el correo y la contraseña." }
                    entrando = false
                }
            },
            icono = null,
            activo = !entrando && email.isNotBlank() && contrasena.isNotEmpty()
        )
    }
}

/**
 * La Cartera de Android (InicioScreen, en :ui) con los datos del iPhone: operaciones y Earn de Firestore,
 * precios de CoinGecko cada minuto, subnets cada 3 minutos e históricos bajo demanda.
 */
@Composable
private fun PantallaCartera(uid: String, iconoPerfil: @Composable () -> Unit) {
    val operaciones by remember(uid) { operacionesDe(uid) }.collectAsState(null)
    val stakings by remember(uid) { stakingsDe(uid) }.collectAsState(emptyList())
    val mercado = remember { Mercado() }
    var estado by remember { mutableStateOf<MercadoUiState>(MercadoUiState.Cargando) }
    var subnets by remember { mutableStateOf(emptyList<SubnetMercado>()) }
    var alphaEnTao by remember { mutableStateOf(emptyMap<Int, Double>()) }
    var historicos by remember { mutableStateOf(emptyMap<String, EstadoHistorico>()) }
    var revision by remember { mutableIntStateOf(0) }

    LaunchedEffect(revision) {
        while (true) {
            try {
                estado = MercadoUiState.Exito(mercado.monedas(), ahoraMs())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                estado = (estado as? MercadoUiState.Exito)?.copy(aviso = "Sin conexión con el mercado")
                    ?: MercadoUiState.Error("No se han podido cargar los precios")
            }
            delay(60_000)
        }
    }
    LaunchedEffect(revision) {
        while (true) {
            runCatching { mercado.subnets() }.onSuccess { if (it.isNotEmpty()) subnets = it }
            delay(if (subnets.isEmpty()) 30_000L else 180_000L)
        }
    }
    // Subnets en staking que CoinGecko no cotiza: su precio en TAO se lee del nodo de Bittensor
    val sinCotizar = stakings.filter { it.tipo == TipoStaking.SUBNET }.mapNotNull { it.netuid }.toSet() -
        subnets.map { it.netuid }.toSet()
    LaunchedEffect(sinCotizar, revision) {
        sinCotizar.forEach { netuid -> mercado.alphaEnTao(netuid)?.let { alphaEnTao = alphaEnTao + (netuid to it) } }
    }

    val monedas = (estado as? MercadoUiState.Exito)?.monedas.orEmpty()
    val preciosEarn = remember(monedas, subnets, alphaEnTao) { PreciosEarn(monedas, subnets, alphaEnTao) }
    val recarga = RecargaMercado(
        revision = revision,
        avisoVisible = estado is MercadoUiState.Error || (estado as? MercadoUiState.Exito)?.aviso != null,
        reintentar = { revision++ }
    )

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        CompositionLocalProvider(LocalRecarga provides recarga) {
            InicioScreen(
                operaciones = operaciones.orEmpty(),
                estadoMercado = estado,
                iconoPerfil = iconoPerfil,
                onBuscarClick = {},
                onNuevaOperacionClick = {},
                onCriptoClick = {},
                stakings = stakings,
                preciosEarn = preciosEarn,
                historicos = historicos,
                onCargarHistoricos = { ids, dias ->
                    val claves = ids.associateWith { claveHistorico(it, dias) }
                    historicos = historicos + claves.values
                        .filter { historicos[it] !is EstadoHistorico.Listo }.associateWith { EstadoHistorico.Cargando }
                    for ((id, clave) in claves) {
                        val nuevo = try {
                            EstadoHistorico.Listo(mercado.grafica(id, dias))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            EstadoHistorico.Error
                        }
                        historicos = historicos + (clave to nuevo)
                    }
                },
                cargaOperaciones = if (operaciones == null) EstadoCarga.CARGANDO else EstadoCarga.LISTA
            )
        }
    }
}

/** La valoración común (B3) sin Earn, con precios por id de CoinGecko; la usan las pruebas. */
internal fun valorar(operaciones: List<OperacionEntity>, precios: Map<String, Double>): ValoracionCartera =
    valorarCartera(
        operaciones = operaciones,
        claveDe = ::claveCartera,
        precioMercado = { clave -> FichaCripto.entries.find { it.name == clave }?.let { precios[it.idCoinGecko] } },
        earn = emptyList()
    )
