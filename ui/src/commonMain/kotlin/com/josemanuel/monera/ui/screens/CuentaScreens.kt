package com.josemanuel.monera.ui.screens

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.AccionesCuenta
import com.josemanuel.monera.data.DatosAcceso
import com.josemanuel.monera.data.LONGITUD_CONTRASENA
import com.josemanuel.monera.data.ResultadoCuenta
import com.josemanuel.monera.data.errorCambioCorreo
import com.josemanuel.monera.data.errorCorreo
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.viewmodel.CuentaUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Segundos que hay que esperar para pedir otro correo: Firebase corta si se piden muchos seguidos. */
private const val ESPERA_REENVIO = 45

/** Cada cuánto se mira si ya se ha abierto el enlace del correo. */
private const val CADA_CUANTO_MIRAR_MS = 5_000L

/** «¿Has olvidado tu contraseña?»: se manda un correo con un enlace para elegir otra. */
@Composable
fun RecuperarContrasenaScreen(correoInicial: String, cuenta: AccionesCuenta, onVolver: () -> Unit) {
    var correo by rememberSaveable { mutableStateOf(correoInicial.trim()) }
    var estado by remember { mutableStateOf(CuentaUiState()) }
    var enviadoA by rememberSaveable { mutableStateOf<String?>(null) }
    var espera by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val foco = LocalFocusManager.current
    LaunchedEffect(espera) { if (espera > 0) { delay(1_000); espera-- } }
    val enviar = {
        foco.clearFocus()
        val error = errorCorreo(correo)
        if (error != null) estado = CuentaUiState(error = error)
        else if (!estado.cargando && espera == 0) {
            estado = CuentaUiState(cargando = true)
            scope.launch {
                when (val r = cuenta.enviarCambioContrasena(correo)) {
                    ResultadoCuenta.Correcto -> {
                        estado = CuentaUiState()
                        enviadoA = correo.trim()
                        espera = ESPERA_REENVIO
                    }
                    is ResultadoCuenta.Error -> estado = CuentaUiState(error = r.mensaje)
                }
            }
        }
    }
    PlantillaAcceso(
        titulo = "Recupera tu cuenta",
        subtitulo = "Te enviamos un enlace para elegir una contraseña nueva, $LONGITUD_CONTRASENA",
        estado = estado,
        textoBoton = when {
            espera > 0 -> "Enviar otro en $espera s"
            enviadoA != null -> "Enviar otro correo"
            else -> "Enviar correo"
        },
        onBoton = enviar,
        textoCambio = "¿Ya la tienes?",
        accionCambio = "Inicia sesión",
        onCambio = onVolver,
        nota = enviadoA?.let { "Si hay una cuenta con $it, acaba de recibir un correo. Mira también en spam." },
        botonActivo = espera == 0
    ) {
        CampoAcceso(
            valor = correo,
            onCambio = { correo = it; estado = estado.copy(error = null) },
            etiqueta = "Correo electrónico",
            tipoTeclado = KeyboardType.Email,
            esPrimero = true,
            esUltimo = true,
            onSiguiente = enviar
        )
    }
}

/**
 * Tras registrarse con correo: no se sigue hasta abrir el enlace que llega a esa dirección.
 * Se mira sola cada pocos segundos, así que al volver del correo la app ya continúa.
 */
@Composable
fun VerificarCorreoScreen(
    correo: String,
    cuenta: AccionesCuenta,
    onActualizado: (DatosAcceso) -> Unit,
    onSalir: () -> Unit
) {
    var estado by remember { mutableStateOf(CuentaUiState()) }
    var nota by remember { mutableStateOf<String?>(null) }
    var espera by remember { mutableIntStateOf(ESPERA_REENVIO) }
    val scope = rememberCoroutineScope()
    val actualizado by rememberUpdatedState(onActualizado)
    LaunchedEffect(espera) { if (espera > 0) { delay(1_000); espera-- } }
    LaunchedEffect(cuenta) {
        while (true) {
            delay(CADA_CUANTO_MIRAR_MS)
            cuenta.actualizar()?.let { if (it.verificado) actualizado(it) }
        }
    }
    PlantillaAcceso(
        titulo = "Confirma tu correo",
        subtitulo = "Abre el enlace que hemos enviado a $correo y vuelve aquí. Si no lo ves, mira en spam.",
        estado = estado,
        textoBoton = "Ya lo he confirmado",
        onBoton = {
            estado = CuentaUiState(cargando = true)
            nota = null
            scope.launch {
                val datos = cuenta.actualizar()
                estado = when {
                    datos == null -> CuentaUiState(error = "No se ha podido comprobar. Revisa tu conexión")
                    datos.verificado -> { actualizado(datos); CuentaUiState() }
                    else -> CuentaUiState(error = "Todavía no está confirmado. Abre el enlace del correo")
                }
            }
        },
        textoCambio = "¿No es tu correo?",
        accionCambio = "Usar otro",
        onCambio = onSalir,
        nota = nota
    ) {
        TextButton(
            enabled = espera == 0 && !estado.cargando,
            onClick = {
                scope.launch {
                    estado = CuentaUiState(cargando = true)
                    when (val r = cuenta.enviarVerificacion()) {
                        ResultadoCuenta.Correcto -> {
                            estado = CuentaUiState()
                            nota = "Te hemos enviado otro correo"
                            espera = ESPERA_REENVIO
                        }
                        is ResultadoCuenta.Error -> estado = CuentaUiState(error = r.mensaje)
                    }
                }
            },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(if (espera > 0) "Reenviar el correo en $espera s" else "Reenviar el correo", fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Correo y contraseña de la cuenta: cómo se entra, cambiar el correo y pedir una contraseña nueva. */
@Composable
fun CuentaScreen(
    datos: DatosAcceso,
    cuenta: AccionesCuenta,
    onActualizado: (DatosAcceso) -> Unit,
    /** true mientras se elimina la cuenta: la app no debe reaccionar a los datos que van desapareciendo. */
    onEliminando: (Boolean) -> Unit,
    onVolver: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val foco = LocalFocusManager.current
    var eliminar by remember { mutableStateOf(false) }
    val actualizado by rememberUpdatedState(onActualizado)
    // Por si se ha confirmado un correo desde que se abrió la app
    LaunchedEffect(cuenta) { cuenta.actualizar()?.let(actualizado) }

    var ocupado by remember { mutableStateOf(false) }
    var mensajeCorreo by remember { mutableStateOf<Mensaje?>(null) }
    var mensajeContrasena by remember { mutableStateOf<Mensaje?>(null) }
    var mensajeVerificar by remember { mutableStateOf<Mensaje?>(null) }
    var nuevo by rememberSaveable { mutableStateOf("") }
    // La contraseña no se guarda con el estado de la pantalla
    var contrasena by remember { mutableStateOf("") }
    val suave = MaterialTheme.colorScheme.onSurfaceVariant

    /** Una acción cada vez; [exito] es lo que se dice si sale bien, y cancelar no dice nada. */
    fun hacer(poner: (Mensaje?) -> Unit, exito: String, alSalirBien: () -> Unit = {}, accion: suspend () -> ResultadoCuenta?) {
        if (ocupado) return
        foco.clearFocus()
        ocupado = true
        poner(null)
        scope.launch {
            try {
                when (val r = accion()) {
                    null -> Unit
                    ResultadoCuenta.Correcto -> { alSalirBien(); poner(Mensaje(exito, false)) }
                    is ResultadoCuenta.Error -> poner(Mensaje(r.mensaje, true))
                }
            } finally {
                ocupado = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Correo y contraseña", onVolver = onVolver)
        val margen = margenPantalla()
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = margen, end = margen, bottom = 24.dp)
        ) {
            Panel {
                FilaPar("Correo", datos.correo)
                Divisor()
                FilaPar("Estado", if (datos.verificado) "Confirmado" else "Sin confirmar")
                Divisor()
                FilaPar("Entras con", listOfNotNull("Google".takeIf { datos.conGoogle }, "contraseña".takeIf { datos.conContrasena }).joinToString(" o "))
            }
            if (!datos.verificado) {
                Text("Confirma tu correo para poder recuperar la cuenta si olvidas la contraseña.", style = MaterialTheme.typography.bodyMedium, color = suave)
                BotonPrincipal(
                    "Enviar correo de confirmación",
                    { hacer({ mensajeVerificar = it }, "Enviado a ${datos.correo}. Abre el enlace del correo; mira también en spam.") { cuenta.enviarVerificacion() } },
                    icono = null, activo = !ocupado, modifier = Modifier.fillMaxWidth()
                )
                TextoMensaje(mensajeVerificar)
            }

            TituloBloque(if (datos.conContrasena) "Cambiar la contraseña" else "Crear una contraseña", arriba = 6.dp)
            Text(
                if (datos.conContrasena) "Te enviamos un enlace a ${datos.correo} para elegir otra, $LONGITUD_CONTRASENA. Después tendrás que volver a entrar."
                else "Entras con Google. Si también quieres entrar con contraseña, te enviamos un enlace a ${datos.correo} para crearla. Después tendrás que volver a entrar.",
                style = MaterialTheme.typography.bodyMedium, color = suave
            )
            BotonPrincipal(
                "Enviar enlace",
                {
                    hacer({ mensajeContrasena = it }, "Enviado a ${datos.correo}. Mira también en spam.") {
                        // Si el correo ha cambiado desde otro sitio, el que hay aquí ya no tiene cuenta y Firebase no avisa
                        val ahora = cuenta.actualizar()
                        when {
                            ahora == null -> ResultadoCuenta.Error("No se ha podido comprobar tu cuenta. Revisa tu conexión y, si has cambiado el correo, vuelve a entrar con el nuevo")
                            ahora.correo != datos.correo -> {
                                actualizado(ahora)
                                ResultadoCuenta.Error("Tu correo ahora es ${ahora.correo}. Vuelve a pulsar para enviar el enlace ahí")
                            }
                            else -> cuenta.enviarCambioContrasena(ahora.correo)
                        }
                    }
                },
                icono = null, secundario = true, activo = !ocupado, modifier = Modifier.fillMaxWidth()
            )
            TextoMensaje(mensajeContrasena)

            TituloBloque("Cambiar el correo", arriba = 6.dp)
            Text(
                "Enviamos un enlace al correo nuevo, y hasta que lo abras sigue valiendo el actual. " +
                    "Cuando cambie, tendrás que volver a entrar con el nuevo.",
                style = MaterialTheme.typography.bodyMedium, color = suave
            )
            val cambiar = {
                val conContrasena = contrasena.takeIf { datos.conContrasena }
                val destino = nuevo.trim()
                val error = errorCambioCorreo(datos.correo, nuevo, conContrasena)
                if (error != null) mensajeCorreo = Mensaje(error, true)
                else hacer(
                    { mensajeCorreo = it }, "Enviado a $destino. Abre el enlace para terminar el cambio; mira también en spam.",
                    alSalirBien = { nuevo = ""; contrasena = "" }
                ) { cuenta.cambiarCorreo(destino, conContrasena) }
            }
            CampoAcceso(
                valor = nuevo, onCambio = { nuevo = it; mensajeCorreo = null }, etiqueta = "Correo nuevo",
                tipoTeclado = KeyboardType.Email, esUltimo = !datos.conContrasena,
                onSiguiente = { if (datos.conContrasena) foco.moveFocus(FocusDirection.Down) else cambiar() }
            )
            if (datos.conContrasena) CampoAcceso(
                valor = contrasena, onCambio = { contrasena = it; mensajeCorreo = null }, etiqueta = "Tu contraseña actual",
                tipoTeclado = KeyboardType.Password, esContrasena = true, esUltimo = true, onSiguiente = cambiar
            )
            if (datos.conContrasena) BotonPrincipal(
                "Cambiar correo", cambiar, icono = null, activo = !ocupado, modifier = Modifier.fillMaxWidth()
            ) else BotonGoogle(cambiar, activo = !ocupado, texto = "Confirmar con Google")
            TextoMensaje(mensajeCorreo)

            TituloBloque("Eliminar la cuenta", arriba = 6.dp)
            Text(
                "Borra tu perfil y todo lo que has guardado en Monera. Si quieres conservar tus operaciones, expórtalas antes desde Mis operaciones.",
                style = MaterialTheme.typography.bodyMedium, color = suave
            )
            BotonPrincipal(
                "Eliminar mi cuenta", { eliminar = true }, icono = null, secundario = true, activo = !ocupado, modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (eliminar) EliminarCuenta(datos, cuenta, onEliminando, onCerrar = { eliminar = false })
}

/** La última pregunta, con la contraseña o con Google: un móvil desbloqueado en otras manos no basta para borrar la cuenta. */
@Composable
private fun EliminarCuenta(datos: DatosAcceso, cuenta: AccionesCuenta, onEliminando: (Boolean) -> Unit, onCerrar: () -> Unit) {
    val scope = rememberCoroutineScope()
    var contrasena by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Mensaje?>(null) }
    val confirmar = {
        if (datos.conContrasena && contrasena.isEmpty()) error = Mensaje("Escribe tu contraseña", true)
        else if (!ocupado) {
            ocupado = true
            error = null
            onEliminando(true)
            scope.launch {
                when (val r = cuenta.eliminarCuenta(contrasena.takeIf { datos.conContrasena })) {
                    // La sesión ya está cerrada y la app pasa sola a la pantalla de entrar
                    ResultadoCuenta.Correcto -> Unit
                    else -> {
                        onEliminando(false)
                        ocupado = false
                        error = (r as? ResultadoCuenta.Error)?.let { Mensaje(it.mensaje, true) }
                    }
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = { if (!ocupado) onCerrar() },
        title = { Text("¿Eliminar tu cuenta?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Se borrarán tus operaciones, staking, alertas, amigos, mensajes, foto y perfil. No se puede recuperar.")
                if (datos.conContrasena) CampoAcceso(
                    valor = contrasena, onCambio = { contrasena = it; error = null }, etiqueta = "Tu contraseña",
                    tipoTeclado = KeyboardType.Password, esContrasena = true, esUltimo = true, onSiguiente = confirmar
                ) else Text("Confírmalo con la cuenta de Google con la que entras.")
                TextoMensaje(error)
            }
        },
        confirmButton = {
            TextButton(onClick = confirmar, enabled = !ocupado, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Text(if (ocupado) "Eliminando…" else "Eliminar para siempre")
            }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !ocupado) { Text("Cancelar") } }
    )
}

private data class Mensaje(val texto: String, val esError: Boolean)

@Composable
private fun TextoMensaje(mensaje: Mensaje?) {
    if (mensaje != null) Text(
        mensaje.texto,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (mensaje.esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
    )
}
