package com.josemanuel.monera.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.FichaCripto
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.claveCartera
import com.josemanuel.monera.data.valorarCartera
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val VerdeMonera = Color(0xFF1B7F5C)

/** Punto de entrada de la interfaz común: si no hay sesión, entrar; si la hay, la Cartera. */
@Composable
fun AppMonera() {
    val oscuro = isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (oscuro) darkColorScheme(primary = Color(0xFF5FD3A6)) else lightColorScheme(primary = VerdeMonera)
    ) {
        Surface(Modifier.fillMaxSize()) {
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
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Monera", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Entra con tu cuenta de Monera", style = MaterialTheme.typography.bodyMedium)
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
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                entrando = true
                error = null
                scope.launch {
                    runCatching { Firebase.auth.signInWithEmailAndPassword(email.trim(), contrasena) }
                        .onFailure { error = "No se ha podido entrar. Revisa el correo y la contraseña." }
                    entrando = false
                }
            },
            enabled = !entrando && email.isNotBlank() && contrasena.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (entrando) "Entrando…" else "Entrar") }
    }
}

@Composable
private fun PantallaCartera(uid: String) {
    val operaciones by remember(uid) { operacionesDe(uid) }.collectAsState(null)
    val mercado = remember { Mercado() }
    var precios by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var sinRed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Precios de las criptos que tienes, cada minuto mientras la pantalla está abierta
    val ids = operaciones.orEmpty().mapNotNull { FichaCripto.desdeNombreGuardado(it.nombreCriptomoneda)?.idCoinGecko }.toSet()
    LaunchedEffect(ids) {
        while (true) {
            runCatching { mercado.preciosEur(ids) }
                .onSuccess { precios = it; sinRed = false }
                .onFailure { sinRed = true }
            delay(60_000)
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Cartera", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { scope.launch { runCatching { Firebase.auth.signOut() } } }) { Text("Salir") }
        }
        val lista = operaciones
        if (lista == null) {
            Box(Modifier.fillMaxSize()) { CircularProgressIndicator(Modifier.align(Alignment.Center)) }
            return@Column
        }
        val valoracion = valorar(lista, precios)
        TarjetaPatrimonio(valoracion, sinRed)
        Spacer(Modifier.height(16.dp))
        Text("Mis activos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        if (valoracion.disponibles.isEmpty()) {
            Text("Aún no tienes criptomonedas. De momento, las operaciones se registran desde la app de Android.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(valoracion.disponibles, key = { it.clave }) { p ->
                    val ficha = FichaCripto.entries.find { it.name == p.clave }
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(ficha?.nombre ?: p.clave, fontWeight = FontWeight.SemiBold)
                                Text("${formatearUnidades(p.unidades)} ${ficha?.simbolo.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatearEuros(p.valor) + if (p.precioDeMercado) "" else " *", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaPatrimonio(valoracion: ValoracionCartera, sinRed: Boolean) {
    val parcial = valoracion.estado == EstadoValoracion.PARCIAL
    Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(18.dp)) {
            Text(if (parcial) "Valor estimado" else "Patrimonio total", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(formatearEuros(valoracion.total), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            val nota = when {
                sinRed -> "Sin conexión con el mercado · precios de la última operación"
                parcial -> "Faltan cotizaciones · los marcados con * usan el precio de tu última operación"
                else -> "Sin Earn por ahora: el staking llegará a iOS en la siguiente versión"
            }
            Text(nota, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** La misma valoración que Android (B3), de momento sin Earn. */
internal fun valorar(operaciones: List<OperacionEntity>, precios: Map<String, Double>): ValoracionCartera =
    valorarCartera(
        operaciones = operaciones,
        claveDe = ::claveCartera,
        precioMercado = { clave -> FichaCripto.entries.find { it.name == clave }?.let { precios[it.idCoinGecko] } },
        earn = emptyList()
    )
