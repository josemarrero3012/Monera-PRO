package com.josemanuel.monera.ui.components

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Los colores de cualquier campo; con [borde] se marca un error o que está bien. */
@Composable
fun coloresCampo(borde: Color? = null): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = colorPanel(),
    unfocusedContainerColor = colorPanel(),
    errorContainerColor = colorPanel(),
    focusedBorderColor = borde ?: MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = borde ?: MaterialTheme.colorScheme.outline,
    focusedLabelColor = borde ?: MaterialTheme.colorScheme.primary,
    cursorColor = MaterialTheme.colorScheme.primary
)

/** El campo de texto de la app: el nombre dentro, que sube al escribir, y debajo lo que haga falta saber. */
@Composable
fun CampoMonera(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    marcador: String? = null,
    prefijo: String? = null,
    sufijo: String? = null,
    pista: String? = null,
    colorPista: Color = Color.Unspecified,
    borde: Color? = null,
    error: Boolean = false,
    lineas: Int = 1,
    inicio: (@Composable () -> Unit)? = null,
    final: (@Composable () -> Unit)? = null,
    transformacion: VisualTransformation = VisualTransformation.None,
    teclado: KeyboardOptions = KeyboardOptions.Default,
    acciones: KeyboardActions = KeyboardActions.Default
) = OutlinedTextField(
    value = valor,
    onValueChange = onCambio,
    label = { Text(etiqueta) },
    placeholder = marcador?.let { { Text(it) } },
    prefix = prefijo?.let { { Text(it) } },
    suffix = sufijo?.let { { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
    supportingText = pista?.let { { Text(it, color = if (colorPista == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else colorPista) } },
    leadingIcon = inicio,
    trailingIcon = final,
    isError = error,
    singleLine = lineas == 1,
    minLines = lineas,
    visualTransformation = transformacion,
    keyboardOptions = teclado,
    keyboardActions = acciones,
    shape = RoundedCornerShape(Medidas.radioPieza),
    colors = coloresCampo(borde),
    modifier = modifier.fillMaxWidth()
)

/** Campo de búsqueda; con [enfocar] se puede escribir nada más abrir la página. */
@Composable
fun CampoBuscar(texto: String, onTexto: (String) -> Unit, marcador: String, modifier: Modifier = Modifier, enfocar: Boolean = false) {
    val foco = remember { FocusRequester() }
    if (enfocar) LaunchedEffect(Unit) { foco.requestFocus() }
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val forma = RoundedCornerShape(Medidas.radioPieza)
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .clip(forma)
            .background(colorPanel())
            .border(1.dp, if (enfocado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, forma)
            .heightIn(min = if (LocalMarco.current == Marco.MOVIL) 48.dp else 40.dp)
            .padding(start = 13.dp, end = 4.dp)
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = suave, modifier = Modifier.size(20.dp))
        BasicTextField(
            value = texto,
            onValueChange = onTexto,
            singleLine = true,
            interactionSource = interaccion,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { campo ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (texto.isEmpty()) Text(marcador, style = MaterialTheme.typography.bodyLarge, color = suave, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {})
                    campo()
                }
            },
            modifier = Modifier.weight(1f).focusRequester(foco).semantics { contentDescription = marcador }
        )
        if (texto.isNotEmpty()) {
            IconButton(onClick = { onTexto("") }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Borrar búsqueda", modifier = Modifier.size(18.dp))
            }
        }
    }
}
