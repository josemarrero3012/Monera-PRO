package com.josemanuel.monera.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.FichaCripto
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PosicionValorada
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.claveCartera
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.ui.components.AvisoSuave
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.FilaActivo
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearUnidades
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.MoneraTheme
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Punto de entrada de la app de iPhone: si no hay sesión, entrar; si la hay, la Cartera. Mismo tema que Android. */
@Composable
fun AppMonera() {
    MoneraTheme(darkTheme = isSystemInDarkTheme()) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val auth = remember { Firebase.auth }
            val usuario by auth.authStateChanged.collectAsState(auth.currentUser)
            val uid = usuario?.uid
            if (uid == null) PantallaEntrar() else PantallaCartera(uid)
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

@Composable
private fun PantallaCartera(uid: String) {
    val operaciones by remember(uid) { operacionesDe(uid) }.collectAsState(null)
    val mercado = remember { Mercado() }
    var cotizaciones by remember { mutableStateOf<Map<String, Cotizacion>>(emptyMap()) }
    var sinRed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Precios de las criptos que tienes, cada minuto mientras la pantalla está abierta
    val ids = operaciones.orEmpty().mapNotNull { FichaCripto.desdeNombreGuardado(it.nombreCriptomoneda)?.idCoinGecko }.toSet()
    LaunchedEffect(ids) {
        while (true) {
            runCatching { mercado.cotizacionesEur(ids) }
                .onSuccess { cotizaciones = it; sinRed = false }
                .onFailure { sinRed = true }
            delay(60_000)
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        CabeceraPantalla(titulo = "Cartera", onVolver = null, grande = true) {
            TextButton(onClick = { scope.launch { runCatching { Firebase.auth.signOut() } } }) { Text("Salir") }
        }
        val lista = operaciones
        if (lista == null) {
            Box(Modifier.fillMaxSize()) { CircularProgressIndicator(Modifier.align(Alignment.Center)) }
            return@Column
        }
        val valoracion = valorar(lista, cotizaciones.mapValues { it.value.precio })
        LazyColumn(Modifier.padding(horizontal = margenPantalla())) {
            item { TarjetaPatrimonio(valoracion, sinRed) }
            item { TituloBloque("Mis activos") }
            if (valoracion.disponibles.isEmpty()) {
                item {
                    AvisoSuave("Aún no tienes criptomonedas. De momento, las operaciones se registran desde la app de Android.")
                }
            }
            items(valoracion.disponibles, key = { it.clave }) { posicion ->
                FilaPosicion(posicion, cotizaciones)
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TarjetaPatrimonio(valoracion: ValoracionCartera, sinRed: Boolean) {
    val parcial = valoracion.estado == EstadoValoracion.PARCIAL
    TarjetaDestacada {
        Text(if (parcial) "Valor estimado" else "Patrimonio total", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.primary)
        Text(formatearEuros(valoracion.total), style = EstilosMonera.cifra, maxLines = 1, modifier = Modifier.padding(top = 3.dp, bottom = 2.dp))
        val nota = when {
            sinRed -> "Sin conexión con el mercado · precios de la última operación"
            parcial -> "Faltan cotizaciones · los marcados con * usan el precio de tu última operación"
            else -> "Sin Earn por ahora: el staking llegará pronto al iPhone"
        }
        Text(nota, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FilaPosicion(posicion: PosicionValorada, cotizaciones: Map<String, Cotizacion>) {
    val ficha = FichaCripto.entries.find { it.name == posicion.clave }
    val cambio = ficha?.let { cotizaciones[it.idCoinGecko]?.cambio24h }
    FilaActivo(
        logo = { LogoActivo(ficha, 36.dp) },
        titulo = ficha?.nombre ?: posicion.clave,
        subtitulo = "${formatearUnidades(posicion.unidades)} ${ficha?.simbolo.orEmpty()}",
        valor = formatearEuros(posicion.valor) + if (posicion.precioDeMercado) "" else " *",
        detalle = cambio?.let { porcentajeConSigno(it) },
        colorDetalle = if (cambio != null) colorCambio(cambio) else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** La misma valoración que Android (B3), de momento sin Earn. */
internal fun valorar(operaciones: List<OperacionEntity>, precios: Map<String, Double>): ValoracionCartera =
    valorarCartera(
        operaciones = operaciones,
        claveDe = ::claveCartera,
        precioMercado = { clave -> FichaCripto.entries.find { it.name == clave }?.let { precios[it.idCoinGecko] } },
        earn = emptyList()
    )
