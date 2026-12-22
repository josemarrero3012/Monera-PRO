package com.josemanuel.monera.ui.screens

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.ColorAvatar
import com.josemanuel.monera.ui.components.DibujoAvatar
import com.josemanuel.monera.ui.components.FondoAvatar
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.ui.components.margenPantalla
import androidx.compose.foundation.layout.offset
import com.josemanuel.monera.viewmodel.CrearPerfilUiState
import com.josemanuel.monera.viewmodel.EstadoUsuario
import com.josemanuel.monera.viewmodel.FormularioPerfil
import com.josemanuel.monera.viewmodel.Experiencia
import com.josemanuel.monera.viewmodel.Moneda
import com.josemanuel.monera.viewmodel.Objetivo

/**
 * Formulario de perfil en tres pasos: 1) nombre, apellidos y usuario, 2) avatar, 3) preferencias opcionales.
 * Se muestra justo después de crear la cuenta y, en modo edición, desde Perfil.
 * [fotos] son los botones para hacer o elegir una foto (cada app pone los suyos; null = solo dibujos).
 * El botón atrás del sistema lo gestiona cada app (en Android, CrearPerfilAndroid.kt).
 */
@Composable
fun CrearPerfilScreen(
    formulario: FormularioPerfil,
    onGuardado: () -> Unit,
    onSalir: (() -> Unit)?,
    fotos: (@Composable () -> Unit)? = null
) {
    val viewModel = formulario
    val estado by formulario.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = margenPantalla())
            .padding(top = 8.dp, bottom = 24.dp)
    ) {
        CabeceraPasos(
            paso = estado.paso,
            onVolver = when {
                estado.paso > 1 -> ({ viewModel.irAPaso(estado.paso - 1) })
                else -> onSalir
            }
        )
        val desplazamiento = rememberScrollState()
        // Cada paso empieza arriba, con su título a la vista, aunque el anterior se hubiera desplazado
        LaunchedEffect(estado.paso) { desplazamiento.scrollTo(0) }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(desplazamiento)
            ) {
                when (estado.paso) {
                    1 -> PasoNombre(estado, viewModel)
                    2 -> PasoAvatar(estado, viewModel, fotos)
                    else -> PasoPreferencias(estado, viewModel)
                }
                // Aire entre lo último de la lista y el botón de abajo
                Spacer(modifier = Modifier.height(20.dp))
            }
            // Si queda contenido por debajo (los fondos del paso 2 en un móvil pequeño), una línea en el borde lo
            // indica, como en las listas de iOS; un degradado aclaraba los colores que se eligen justo ahí
            if (desplazamiento.canScrollForward) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                )
            }
        }
        // Separación fija entre la lista que se desplaza y el botón, para que lo último no quede pegado a él
        Spacer(modifier = Modifier.height(12.dp))

        if (estado.error != null) {
            Text(
                text = estado.error.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        val ultimoPaso = estado.paso == 3
        BotonPaso(
            texto = when {
                !ultimoPaso -> "Continuar"
                estado.esEdicion -> "Guardar cambios"
                else -> "Terminar"
            },
            cargando = estado.guardando,
            onClick = {
                if (ultimoPaso) viewModel.guardar(onGuardado = onGuardado)
                else viewModel.irAPaso(estado.paso + 1)
            }
        )
        if (ultimoPaso && !estado.esEdicion) {
            TextButton(
                onClick = { viewModel.guardar(omitirPreferencias = true, onGuardado = onGuardado) },
                enabled = !estado.guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "Omitir por ahora",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Composable
private fun CabeceraPasos(paso: Int, onVolver: (() -> Unit)?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        if (onVolver != null) {
            // La flecha queda donde en las demás pantallas (CabeceraPantalla)
            IconButton(onClick = onVolver, modifier = Modifier.offset(x = (-9).dp).size(40.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            repeat(3) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (i < paso) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }
        Text(
            text = "$paso de 3",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun Titulo(titulo: String, subtitulo: String, etiqueta: String? = null) {
    Spacer(modifier = Modifier.height(20.dp))
    if (etiqueta != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
    Text(text = titulo, style = MaterialTheme.typography.headlineMedium)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = subtitulo,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// ---------- Paso 1: quién eres ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.PasoNombre(estado: CrearPerfilUiState, viewModel: FormularioPerfil) {
    val foco = LocalFocusManager.current
    Titulo(
        titulo = "¿Cómo te llamas?",
        subtitulo = "Tu nombre aparece en tu perfil. El usuario es único y sirve para que otros te encuentren."
    )
    Spacer(modifier = Modifier.height(28.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CampoPerfil(
            valor = estado.nombre,
            onCambio = viewModel::cambiarNombre,
            etiqueta = "Nombre",
            mayusculas = true,
            onSiguiente = { foco.moveFocus(FocusDirection.Down) }
        )
        CampoPerfil(
            valor = estado.apellidos,
            onCambio = viewModel::cambiarApellidos,
            etiqueta = "Apellidos",
            mayusculas = true,
            onSiguiente = { foco.moveFocus(FocusDirection.Down) }
        )

        val (colorEstado, mensaje) = when (val u = estado.estadoUsuario) {
            EstadoUsuario.Vacio -> null to "Solo letras, números y guion bajo"
            is EstadoUsuario.Invalido -> MaterialTheme.colorScheme.error to u.mensaje
            EstadoUsuario.Comprobando -> null to "Comprobando…"
            EstadoUsuario.Disponible -> colorDisponible() to "Disponible"
            is EstadoUsuario.Cogido -> MaterialTheme.colorScheme.error to
                if (u.sugerencias.isEmpty()) "@${estado.usuario} ya está cogido"
                else "@${estado.usuario} ya está cogido. Prueba con uno de estos:"
            EstadoUsuario.SinConexion -> MaterialTheme.colorScheme.error to "No se ha podido comprobar. Revisa tu conexión"
        }
        OutlinedTextField(
            value = estado.usuario,
            onValueChange = viewModel::cambiarUsuario,
            label = { Text("Nombre de usuario") },
            prefix = { Text("@") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            isError = colorEstado == MaterialTheme.colorScheme.error,
            supportingText = { Text(mensaje, color = colorEstado ?: MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                when (estado.estadoUsuario) {
                    EstadoUsuario.Comprobando -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    EstadoUsuario.Disponible -> Icon(Icons.Default.Check, contentDescription = null, tint = colorDisponible())
                    is EstadoUsuario.Cogido, is EstadoUsuario.Invalido ->
                        Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    else -> Unit
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
            colors = coloresCampo(borde = colorEstado),
            modifier = Modifier.fillMaxWidth()
        )
        val sugerencias = (estado.estadoUsuario as? EstadoUsuario.Cogido)?.sugerencias.orEmpty()
        if (sugerencias.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sugerencias.forEach { sugerencia ->
                    OutlinedButton(
                        onClick = { viewModel.cambiarUsuario(sugerencia) },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) { Text("@$sugerencia") }
                }
            }
        }
    }
}

@Composable
private fun colorDisponible(): Color = com.josemanuel.monera.ui.theme.coloresMonera.ganancia

@Composable
private fun CampoPerfil(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    mayusculas: Boolean,
    onSiguiente: () -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = if (mayusculas) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onNext = { onSiguiente() }),
        colors = coloresCampo(borde = null),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun coloresCampo(borde: Color?) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = borde ?: MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = borde ?: MaterialTheme.colorScheme.outline,
    focusedLabelColor = borde ?: MaterialTheme.colorScheme.primary,
    cursorColor = MaterialTheme.colorScheme.primary
)

// ---------- Paso 2: avatar ----------

@Composable
private fun ColumnScope.PasoAvatar(estado: CrearPerfilUiState, viewModel: FormularioPerfil, fotos: (@Composable () -> Unit)?) {
    val esquema = MaterialTheme.colorScheme

    Titulo(
        titulo = "Elige tu avatar",
        subtitulo = if (fotos != null) "Escoge un dibujo y sus colores, o usa una foto tuya." else "Escoge un dibujo y sus colores."
    )
    Spacer(modifier = Modifier.height(20.dp))

    // Vista previa: grande y en los tamaños pequeños de Inicio y Amigos
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(esquema.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            CirculoAvatar(
                avatar = estado.avatar,
                iniciales = estado.iniciales,
                tamano = 96.dp,
                modifier = Modifier
                    .border(3.dp, esquema.primary, CircleShape)
                    .padding(6.dp)
            )
            if (estado.procesandoFoto) CircularProgressIndicator(modifier = Modifier.size(40.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = descripcionAvatar(estado.avatar),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(40.dp, 32.dp, 24.dp).forEach { tamano ->
                    CirculoAvatar(avatar = estado.avatar, iniciales = estado.iniciales, tamano = tamano)
                }
            }
            Text(
                text = "Así se verá en Inicio y en Amigos",
                style = MaterialTheme.typography.bodySmall,
                color = esquema.onSurfaceVariant
            )
        }
    }

    if (fotos != null) {
        Spacer(modifier = Modifier.height(14.dp))
        fotos()
    }

    val usaDibujo = estado.avatar is Avatar.Dibujo

    Subtitulo("Dibujo")
    DibujoAvatar.entries.chunked(6).forEach { fila ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            fila.forEach { dibujo ->
                OpcionCircular(
                    descripcion = dibujo.etiqueta,
                    elegida = usaDibujo && estado.dibujo == dibujo,
                    onClick = { viewModel.elegirDibujo(dibujo) },
                    modifier = Modifier.weight(1f)
                ) {
                    CirculoAvatar(
                        avatar = Avatar.Dibujo(dibujo, estado.colorAvatar, estado.fondoAvatar),
                        iniciales = "",
                        tamano = 48.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    Subtitulo("Color")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        ColorAvatar.entries.forEach { color ->
            Muestra(
                etiqueta = color.etiqueta,
                color = color.color,
                elegida = usaDibujo && estado.colorAvatar == color,
                onClick = { viewModel.elegirColorAvatar(color) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Subtitulo("Fondo")
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        FondoAvatar.entries.forEach { fondo ->
            Muestra(
                etiqueta = fondo.etiqueta,
                color = fondo.color,
                elegida = usaDibujo && estado.fondoAvatar == fondo,
                onClick = { viewModel.elegirFondoAvatar(fondo) },
                modifier = Modifier.weight(1f),
                borde = true
            )
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Claros a la izquierda, oscuros a la derecha. En los fondos claros el dibujo lleva un contorno oscuro.",
        style = MaterialTheme.typography.bodySmall,
        color = esquema.onSurfaceVariant
    )
}

/** Texto bajo la vista previa: qué dibujo y qué colores, o si es una foto. */
private fun descripcionAvatar(avatar: Avatar): String = when (avatar) {
    is Avatar.Dibujo ->
        "${avatar.dibujo.etiqueta} · ${avatar.color.etiqueta.lowercase()} sobre ${avatar.fondo.etiqueta.lowercase()}"
    is Avatar.Foto -> "Tu foto"
    is Avatar.Predefinido -> avatar.avatar.etiqueta
    Avatar.Iniciales -> "Tus iniciales"
}

/** Círculo seleccionable con un anillo del color principal cuando está elegido. */
@Composable
private fun OpcionCircular(
    descripcion: String,
    elegida: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .then(if (elegida) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
            .semantics {
                contentDescription = descripcion
                selected = elegida
            }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(4.dp)
    ) {
        contenido()
    }
}

/** Muestra de color con su nombre debajo. */
@Composable
private fun Muestra(
    etiqueta: String,
    color: Color,
    elegida: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borde: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .semantics(mergeDescendants = true) { selected = elegida }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .then(if (elegida) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                .padding(4.dp)
                .clip(CircleShape)
                .background(color)
                .then(if (borde) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape) else Modifier)
        )
        // En un móvil pequeño («Carbón», «Grafito»…) la letra se reduce hasta caber, en vez de cortarse
        BasicText(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = MaterialTheme.typography.labelSmall.fontSize)
        )
    }
}

/** Botón para hacer o elegir una foto de perfil (los usa cada app en el hueco «fotos»). */
@Composable
fun BotonFoto(texto: String, icono: Painter, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        modifier = modifier.height(44.dp)
    ) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(texto, maxLines = 1)
    }
}

// ---------- Paso 3: preferencias (opcional) ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.PasoPreferencias(estado: CrearPerfilUiState, viewModel: FormularioPerfil) {
    Titulo(
        etiqueta = "Opcional",
        titulo = "Cuéntanos un poco más",
        subtitulo = "Con esto la IA de Monera adapta sus explicaciones a ti."
    )

    Subtitulo("Moneda principal")
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        Moneda.entries.forEach { moneda ->
            val elegida = estado.moneda == moneda
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (elegida) MaterialTheme.colorScheme.background else Color.Transparent)
                    .semantics { selected = elegida }
                    .clickable(role = Role.RadioButton) { viewModel.elegirMoneda(moneda) }
            ) {
                Text(
                    text = moneda.etiqueta,
                    fontWeight = FontWeight.SemiBold,
                    color = if (elegida) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Subtitulo("Experiencia invirtiendo")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Experiencia.entries.forEachIndexed { i, nivel ->
            val elegido = estado.experiencia == nivel
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .weight(1f)
                    .height(88.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (elegido) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(
                        if (elegido) 2.dp else 1.dp,
                        if (elegido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(16.dp)
                    )
                    .semantics { selected = elegido }
                    .clickable(role = Role.RadioButton) { viewModel.elegirExperiencia(nivel) }
            ) {
                Barras(nivel = i, color = MaterialTheme.colorScheme.primary, apagado = MaterialTheme.colorScheme.outlineVariant)
                Text(nivel.etiqueta, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    Subtitulo("¿Para qué usarás Monera?")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Objetivo.entries.forEach { objetivo ->
            val elegido = estado.objetivo == objetivo
            val fondo = if (elegido) MaterialTheme.colorScheme.inverseSurface else Color.Transparent
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(fondo)
                    .border(1.dp, if (elegido) fondo else MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                    .semantics { selected = elegido }
                    .clickable(role = Role.RadioButton) { viewModel.elegirObjetivo(objetivo) }
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = objetivo.etiqueta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (elegido) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun Subtitulo(texto: String) {
    Spacer(modifier = Modifier.height(22.dp))
    Text(texto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    Spacer(modifier = Modifier.height(8.dp))
}

/** Tres barras de altura creciente; se encienden tantas como el nivel. */
@Composable
private fun Barras(nivel: Int, color: Color, apagado: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        listOf(7, 12, 18).forEachIndexed { i, alto ->
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(alto.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (i <= nivel) color else apagado)
            )
        }
    }
}

// ---------- Botón negro común ----------

@Composable
private fun BotonPaso(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        // Mismo botón principal que el resto de la app (BotonPrincipal)
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = coloresMonera.botonNaranja,
            contentColor = coloresMonera.sobreBotonNaranja,
            disabledContainerColor = coloresMonera.botonNaranja,
            disabledContentColor = coloresMonera.sobreBotonNaranja
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(Medidas.alturaBoton)
    ) {
        if (cargando) {
            CircularProgressIndicator(
                color = coloresMonera.sobreBotonNaranja,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(text = texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
