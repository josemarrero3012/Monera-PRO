package com.josemanuel.monera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.ui.screens.LogoCripto
import com.josemanuel.monera.ui.theme.coloresMonera
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Logo de un staking: el de la cripto o, en una subnet, el de TAO con el número de la subnet. */
@Composable
fun LogoStaking(staking: Staking, tamano: Dp = 40.dp) {
    if (staking.tipo == TipoStaking.SUBNET) {
        LogoSubnet(netuid = staking.netuid, tamano = tamano)
    } else {
        val cripto = staking.criptomoneda
        if (cripto != null) LogoCripto(cripto = cripto, tamano = tamano)
        else Box(modifier = Modifier.size(tamano).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape))
    }
}

/** Logo de TAO con una pequeña insignia naranja con el número de la subnet. */
@Composable
fun LogoSubnet(netuid: Int?, tamano: Dp = 40.dp) {
    Box(modifier = Modifier.size(tamano)) {
        LogoCripto(cripto = Criptomoneda.BITTENSOR, tamano = tamano)
        if (netuid != null) {
            Text(
                text = netuid.toString(),
                fontSize = (tamano.value * 0.24f).coerceAtLeast(8f).sp,
                lineHeight = (tamano.value * 0.28f).coerceAtLeast(9f).sp,
                fontWeight = FontWeight.Bold,
                color = coloresMonera.sobreBotonNaranja,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 3.dp)
                    .border(2.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(coloresMonera.botonNaranja)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

/** Campo de texto de Earn y Contacto: etiqueta encima y, si hace falta, la unidad a la derecha. */
@Composable
fun CampoEtiquetado(
    etiqueta: String,
    valor: String,
    onValorChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    sufijo: String? = null,
    marcador: String? = null,
    pista: String? = null,
    numerico: Boolean = false,
    lineas: Int = 1
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = valor,
            onValueChange = onValorChange,
            singleLine = lineas == 1,
            minLines = lineas,
            placeholder = marcador?.let { { Text(it) } },
            trailingIcon = sufijo?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            },
            keyboardOptions = if (numerico) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (pista != null) {
            Text(
                text = pista,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Campo de fecha: muestra el día elegido y abre el calendario al pulsarlo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoFecha(etiqueta: String, fecha: Long, onFecha: (Long) -> Unit, hoyConNombre: Boolean = false) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .clickable(onClickLabel = "Cambiar fecha") { abierto = true }
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = if (hoyConNombre && esHoy(fecha)) "Hoy, ${formatearDia(fecha)}" else formatearDia(fecha),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Default.DateRange,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
    if (abierto) {
        val estado = rememberDatePickerState(initialSelectedDateMillis = aMedianocheUtc(fecha))
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { onFecha(desdeMedianocheUtc(it)) }
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } }
        ) {
            DatePicker(state = estado)
        }
    }
}

/** Casilla con texto, marcada con el naranja de la app. */
@Composable
fun CasillaTexto(texto: String, marcada: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Checkbox) { onCambio(!marcada) }
            .padding(vertical = 2.dp)
    ) {
        Checkbox(
            checked = marcada,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = coloresMonera.botonNaranja,
                checkmarkColor = coloresMonera.sobreBotonNaranja
            ),
            modifier = Modifier.padding(end = 12.dp).size(24.dp)
        )
        Text(text = texto, style = MaterialTheme.typography.bodyMedium)
    }
}

private val localeEs = Locale.forLanguageTag("es-ES")

/** Día en formato corto: «20 sep 2026». */
fun formatearDia(fecha: Long): String =
    SimpleDateFormat("d MMM yyyy", localeEs).format(Date(fecha)).replace(".", "")

/** Días enteros entre dos instantes. */
fun diasEntre(desde: Long, hasta: Long): Long = ((hasta - desde) / 86_400_000L).coerceAtLeast(0)

fun esHoy(fecha: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = fecha }
    val b = Calendar.getInstance()
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

/** El calendario trabaja con la medianoche UTC del día; se convierte desde y hacia la hora local. */
private fun aMedianocheUtc(local: Long): Long {
    val l = Calendar.getInstance().apply { timeInMillis = local }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/** Día elegido en el calendario: si es hoy, la hora actual; si no, las 12:00 de ese día en hora local. */
private fun desdeMedianocheUtc(utc: Long): Long {
    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utc }
    val local = Calendar.getInstance().apply {
        clear()
        set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH), 12, 0)
    }
    return if (esHoy(local.timeInMillis)) System.currentTimeMillis() else local.timeInMillis
}
