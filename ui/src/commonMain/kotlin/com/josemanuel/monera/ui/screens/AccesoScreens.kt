package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.LONGITUD_CONTRASENA
import com.josemanuel.monera.ui.components.Autorrelleno
import com.josemanuel.monera.ui.components.DatosCampoNativo
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LocalCampoNativo
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.PilaMonedas
import com.josemanuel.monera.ui.components.pantallaEstrecha
import com.josemanuel.monera.ui.recursos.Res
import com.josemanuel.monera.ui.recursos.logo_google
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.SobreBloque
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.viewmodel.CuentaUiState
import org.jetbrains.compose.resources.painterResource

@Composable
fun IniciarSesionScreen(
    estado: CuentaUiState,
    onIniciarSesion: (email: String, contrasena: String) -> Unit,
    /** null si esta app aún no permite crear cuentas (iOS): no se enseña el enlace. */
    onIrARegistro: (() -> Unit)?,
    onCambioCampo: () -> Unit,
    onGoogle: () -> Unit,
    onOlvidada: (email: String) -> Unit,
    /** Algo que decir al llegar, como que la cuenta se ha eliminado. */
    nota: String? = null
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
        titulo = "Lo que aportas y lo que ganas",
        subtitulo = "",
        estado = estado,
        textoBoton = "Iniciar sesión",
        onBoton = enviar,
        textoCambio = "¿No tienes cuenta?",
        accionCambio = "Regístrate",
        onCambio = onIrARegistro,
        onGoogle = onGoogle,
        nota = nota
    ) {
        CampoAcceso(
            valor = email,
            onCambio = { email = it; onCambioCampo() },
            etiqueta = "Correo electrónico",
            tipoTeclado = KeyboardType.Email,
            esPrimero = true,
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
            Text("¿Olvidaste la contraseña?", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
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
        subtitulo = "",
        estado = estado,
        textoBoton = "Crear cuenta",
        onBoton = enviar,
        textoCambio = "¿Ya tienes cuenta?",
        accionCambio = "Inicia sesión",
        onCambio = onIrAInicioSesion,
        onGoogle = onGoogle,
        pie = { AvisoPrivacidad() }
    ) {
        val siguiente = { foco.moveFocus(FocusDirection.Down); Unit }
        CampoAcceso(
            valor = email,
            onCambio = { email = it; onCambioCampo() },
            etiqueta = "Correo electrónico",
            tipoTeclado = KeyboardType.Email,
            esPrimero = true,
            onSiguiente = siguiente
        )
        CampoAcceso(
            valor = contrasena,
            onCambio = { contrasena = it; onCambioCampo() },
            etiqueta = "Contraseña ($LONGITUD_CONTRASENA)",
            tipoTeclado = KeyboardType.Password,
            esContrasena = true,
            esNueva = true,
            onSiguiente = siguiente
        )
        CampoAcceso(
            valor = repetir,
            onCambio = { repetir = it; onCambioCampo() },
            etiqueta = "Repite la contraseña",
            tipoTeclado = KeyboardType.Password,
            esContrasena = true,
            esNueva = true,
            esUltimo = true,
            onSiguiente = enviar
        )
    }
}

/** Lo que se acepta al crear la cuenta, con o sin Google, y dónde se explica. */
@Composable
private fun AvisoPrivacidad() {
    val enlace = SpanStyle(color = MaterialTheme.colorScheme.onSurface, textDecoration = TextDecoration.Underline)
    Text(
        text = buildAnnotatedString {
            append("Al crear la cuenta aceptas que Monera guarde estos datos. Consulta la ")
            withLink(LinkAnnotation.Url(URL_PRIVACIDAD, TextLinkStyles(enlace))) { append("política de privacidad") }
            append(".")
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
    )
}

private const val URL_PRIVACIDAD = "https://tumonera.web.app/privacidad/"

/** Estructura común de las pantallas de acceso: bloque de color con la pila de monedas, campos, error, botón y enlace. */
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
    pie: (@Composable () -> Unit)? = null,
    campos: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SobreBloque {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Medidas.radioDestacada))
                    .background(paleta.campo)
                    .padding(start = 22.dp, end = 20.dp, top = 20.dp, bottom = 22.dp)
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Monera", style = EstilosMonera.nombre)
                    Spacer(Modifier.height(34.dp))
                    Text(titulo, style = EstilosMonera.tituloGrande.copy(fontSize = 34.sp, lineHeight = 35.sp))
                }
                PilaMonedas(puesto = 4.0, ganado = 2.0, ancho = if (pantallaEstrecha()) 84.dp else 104.dp, monedas = 6)
            }
        }
        if (subtitulo.isNotEmpty()) Text(
            text = subtitulo,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))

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
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = paleta.boton,
                contentColor = paleta.sobreBoton
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            if (estado.cargando) {
                MonedaCargando(tamano = 30.dp)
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
        pie?.invoke()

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
        shape = CircleShape,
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
    mayusculas: Boolean = false,
    /** Contraseña que se está eligiendo ahora: el gestor propone una en vez de rellenar la guardada. */
    esNueva: Boolean = false,
    esPrimero: Boolean = false
) {
    var visible by remember { mutableStateOf(false) }
    val autorrelleno = when {
        esContrasena -> if (esNueva) Autorrelleno.CONTRASENA_NUEVA else Autorrelleno.CONTRASENA_ACTUAL
        tipoTeclado == KeyboardType.Email -> Autorrelleno.CORREO
        else -> null
    }
    val nativo = LocalCampoNativo.current
    if (nativo != null && autorrelleno != null) {
        CampoConMarco(valor, etiqueta, visible, { visible = !visible }.takeIf { esContrasena }) { interaccion ->
            nativo(
                DatosCampoNativo(valor, onCambio, etiqueta, autorrelleno, esContrasena && !visible, esPrimero, onSiguiente, interaccion),
                Modifier.fillMaxWidth().height(24.dp)
            )
        }
        return
    }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        trailingIcon = if (esContrasena) { { OjoContrasena(visible) { visible = !visible } } } else null,
        visualTransformation = if (esContrasena && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = tipoTeclado,
            capitalization = if (mayusculas) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = if (esUltimo) ImeAction.Done else ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onAny = { onSiguiente() }),
        colors = coloresCampoAcceso(),
        modifier = Modifier.fillMaxWidth().semantics {
            when (autorrelleno) {
                Autorrelleno.CORREO -> contentType = ContentType.Username + ContentType.EmailAddress
                Autorrelleno.CONTRASENA_ACTUAL -> contentType = ContentType.Password
                Autorrelleno.CONTRASENA_NUEVA -> contentType = ContentType.NewPassword
                null -> Unit
            }
        }
    )
}

@Composable
private fun coloresCampoAcceso() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    cursorColor = MaterialTheme.colorScheme.primary
)

@Composable
private fun OjoContrasena(visible: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            if (visible) IconosMonera.OjoTachado else IconosMonera.Ojo,
            contentDescription = if (visible) "Ocultar la contraseña" else "Mostrar la contraseña",
            modifier = Modifier.size(20.dp)
        )
    }
}

/** El mismo marco y la misma etiqueta que el campo de Compose, con el campo del navegador dentro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoConMarco(
    valor: String,
    etiqueta: String,
    visible: Boolean,
    onVisible: (() -> Unit)?,
    campo: @Composable (MutableInteractionSource) -> Unit
) {
    val interaccion = remember { MutableInteractionSource() }
    val forma = RoundedCornerShape(16.dp)
    val foco = remember { FocusRequester() }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .defaultMinSize(minHeight = OutlinedTextFieldDefaults.MinHeight)
            // El campo del navegador ocupa solo la línea de texto: tocar el resto del marco también entra en él
            .pointerInput(Unit) { detectTapGestures { foco.requestFocus() } }
    ) {
        OutlinedTextFieldDefaults.DecorationBox(
            value = valor,
            innerTextField = { Box(Modifier.focusRequester(foco)) { campo(interaccion) } },
            enabled = true,
            singleLine = true,
            visualTransformation = VisualTransformation.None,
            interactionSource = interaccion,
            // La etiqueta ya la dice el campo
            label = { Text(etiqueta, Modifier.clearAndSetSemantics {}) },
            trailingIcon = onVisible?.let { { OjoContrasena(visible, it) } },
            colors = coloresCampoAcceso(),
            container = {
                OutlinedTextFieldDefaults.Container(enabled = true, isError = false, interactionSource = interaccion, colors = coloresCampoAcceso(), shape = forma)
            }
        )
    }
}

const val CUENTA_ELIMINADA = "Tu cuenta y tus datos se han eliminado"
