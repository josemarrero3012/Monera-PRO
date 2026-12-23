package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.josemanuel.monera.data.LONGITUD_MINIMA_CONTRASENA
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.recursos.logo_google
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.recursos.Res
import com.josemanuel.monera.ui.recursos.logo_monera
import org.jetbrains.compose.resources.painterResource
import com.josemanuel.monera.viewmodel.CuentaUiState

@Composable
fun IniciarSesionScreen(
    estado: CuentaUiState,
    onIniciarSesion: (email: String, contrasena: String) -> Unit,
    /** null si esta app aún no permite crear cuentas (iOS): no se enseña el enlace. */
    onIrARegistro: (() -> Unit)?,
    onCambioCampo: () -> Unit,
    onGoogle: () -> Unit,
    onOlvidada: (email: String) -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    val foco = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    val enviar = {
        foco.clearFocus()
        teclado?.hide()
        onIniciarSesion(email, contrasena)
    }

    PlantillaAcceso(
        titulo = "Bienvenido a Monera",
        subtitulo = "Inicia sesión para ver tu cartera",
        estado = estado,
        textoBoton = "Iniciar sesión",
        onBoton = enviar,
        textoCambio = "¿No tienes cuenta?",
        accionCambio = "Regístrate",
        onCambio = onIrARegistro,
        onGoogle = onGoogle
    ) {
        CampoAcceso(
            valor = email,
            onCambio = { email = it; onCambioCampo() },
            etiqueta = "Correo electrónico",
            tipoTeclado = KeyboardType.Email,
            onSiguiente = { foco.moveFocus(FocusDirection.Down) }
        )
        CampoAcceso(
            valor = contrasena,
            onCambio = { contrasena = it; onCambioCampo() },
            etiqueta = "Contraseña",
            tipoTeclado = KeyboardType.Password,
            esContrasena = true,
            esUltimo = true,
            onSiguiente = enviar
        )
        TextButton(
            onClick = { onOlvidada(email) },
            enabled = !estado.cargando,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("¿Has olvidado tu contraseña?", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun RegistroScreen(
    estado: CuentaUiState,
    onRegistrar: (email: String, contrasena: String, repetir: String) -> Unit,
    onIrAInicioSesion: () -> Unit,
    onCambioCampo: () -> Unit,
    onGoogle: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    var repetir by rememberSaveable { mutableStateOf("") }
    val foco = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    val enviar = {
        foco.clearFocus()
        teclado?.hide()
        onRegistrar(email, contrasena, repetir)
    }

    PlantillaAcceso(
        titulo = "Crea tu cuenta",
        subtitulo = "Empieza a llevar tu diario de criptomonedas",
        estado = estado,
        textoBoton = "Crear cuenta",
        onBoton = enviar,
        textoCambio = "¿Ya tienes cuenta?",
        accionCambio = "Inicia sesión",
        onCambio = onIrAInicioSesion,
        onGoogle = onGoogle
    ) {
        val siguiente = { foco.moveFocus(FocusDirection.Down); Unit }
        CampoAcceso(
            valor = email,
            onCambio = { email = it; onCambioCampo() },
            etiqueta = "Correo electrónico",
            tipoTeclado = KeyboardType.Email,
            onSiguiente = siguiente
        )
        CampoAcceso(
            valor = contrasena,
            onCambio = { contrasena = it; onCambioCampo() },
            etiqueta = "Contraseña (mínimo $LONGITUD_MINIMA_CONTRASENA caracteres)",
            tipoTeclado = KeyboardType.Password,
            esContrasena = true,
            onSiguiente = siguiente
        )
        CampoAcceso(
            valor = repetir,
            onCambio = { repetir = it; onCambioCampo() },
            etiqueta = "Repite la contraseña",
            tipoTeclado = KeyboardType.Password,
            esContrasena = true,
            esUltimo = true,
            onSiguiente = enviar
        )
    }
}

/** Mismo color que el fondo del icono de la app (ic_launcher_background). */
private val FondoIcono = Color.White

/** Estructura común de las dos pantallas: logo, títulos, campos, error, botón negro y enlace naranja. */
@Composable
internal fun PlantillaAcceso(
    titulo: String,
    subtitulo: String,
    estado: CuentaUiState,
    textoBoton: String,
    onBoton: () -> Unit,
    textoCambio: String,
    accionCambio: String,
    onCambio: (() -> Unit)?,
    onGoogle: (() -> Unit)? = null,
    /** Una buena noticia («Correo enviado»), en el sitio del error. */
    nota: String? = null,
    botonActivo: Boolean = true,
    campos: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        // Logo de la app: la capa delantera del icono sobre su fondo blanco, recortado en círculo
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(FondoIcono)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        ) {
            Image(
                painter = painterResource(Res.drawable.logo_monera),
                contentDescription = "Logo de Monera",
                modifier = Modifier.requiredSize(132.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitulo,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = campos
        )

        estado.error?.let { error ->
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        if (nota != null && estado.error == null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = nota,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onBoton,
            enabled = !estado.cargando && botonActivo,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            if (estado.cargando) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = textoBoton,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (onGoogle != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
            ) {
                HorizontalDivider(Modifier.weight(1f))
                Text("o", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.weight(1f))
            }
            BotonGoogle(onGoogle, activo = !estado.cargando)
        }

        if (onCambio != null) Row(modifier = Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = textoCambio,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onCambio, enabled = !estado.cargando) {
                Text(
                    text = accionCambio,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** El botón de Google, con su logo de colores sobre blanco como piden sus normas de marca. */
@Composable
internal fun BotonGoogle(onClick: () -> Unit, activo: Boolean, texto: String = "Continuar con Google") {
    Button(
        onClick = onClick,
        enabled = activo,
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1F1F1F)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().height(56.dp)
    ) {
        Image(painterResource(Res.drawable.logo_google), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun CampoAcceso(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    tipoTeclado: KeyboardType,
    onSiguiente: () -> Unit,
    esContrasena: Boolean = false,
    esUltimo: Boolean = false,
    mayusculas: Boolean = false
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        trailingIcon = if (esContrasena) { {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) IconosMonera.OjoTachado else IconosMonera.Ojo,
                    contentDescription = if (visible) "Ocultar la contraseña" else "Mostrar la contraseña",
                    modifier = Modifier.size(20.dp)
                )
            }
        } } else null,
        visualTransformation = if (esContrasena && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = tipoTeclado,
            capitalization = if (mayusculas) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = if (esUltimo) ImeAction.Done else ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onAny = { onSiguiente() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
