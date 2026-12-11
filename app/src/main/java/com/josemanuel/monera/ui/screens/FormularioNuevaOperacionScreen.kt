package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.viewmodel.OperacionViewModel
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioNuevaOperacion(
    viewModel: OperacionViewModel,
    criptoInicial: Criptomoneda?,
    monedas: List<MonedaMercado>,
    onVolver: () -> Unit,
    onGuardada: () -> Unit,
    onMensaje: (String) -> Unit = {}
) {
    var criptoSeleccionada by rememberSaveable { mutableStateOf(criptoInicial ?: Criptomoneda.entries.first()) }
    var esVenta by rememberSaveable { mutableStateOf(false) }
    var importeEuros by rememberSaveable { mutableStateOf("") }
    var precioUnidad by rememberSaveable { mutableStateOf("") }
    var precioEditado by rememberSaveable { mutableStateOf(false) }
    var fecha by rememberSaveable { mutableStateOf<Long?>(null) }
    var mostrarCalendario by rememberSaveable { mutableStateOf(false) }

    val precioMercado = monedas.find { it.id == criptoSeleccionada.idCoinGecko }?.precioActual

    // Rellena el precio con el de mercado mientras el usuario no lo haya cambiado a mano
    LaunchedEffect(criptoSeleccionada, precioMercado) {
        if (!precioEditado) {
            precioUnidad = precioMercado?.let { formatearDecimalEditable(it) } ?: ""
        }
    }

    val importeNumero = importeEuros.replace(',', '.').toDoubleOrNull()
    val precioNumero = precioUnidad.replace(',', '.').toDoubleOrNull()
    val formularioValido = importeEuros.isNotBlank() && precioUnidad.isNotBlank()

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Nueva operación", onVolver = onVolver)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SelectorTipo(esVenta = esVenta, onCambio = { esVenta = it })

            SelectorCripto(
                seleccionada = criptoSeleccionada,
                precioMercado = precioMercado,
                onSeleccion = { criptoSeleccionada = it }
            )

            // Importe grande y centrado
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = if (esVenta) "¿Cuánto vendes?" else "¿Cuánto inviertes?",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                CampoImporte(valor = importeEuros, onValorChange = { importeEuros = it })
                Spacer(modifier = Modifier.height(8.dp))
                val unidades = if (importeNumero != null && precioNumero != null && precioNumero > 0) {
                    importeNumero / precioNumero
                } else {
                    0.0
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (esVenta) coloresMonera.fondoVenta else coloresMonera.fondoCompra,
                    contentColor = if (esVenta) coloresMonera.venta else coloresMonera.compra
                ) {
                    Text(
                        text = "${if (esVenta) "Vendes" else "Recibes"} ${formatearUnidades(unidades)} ${criptoSeleccionada.simbolo}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Precio por unidad y fecha
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 16.dp)
                    ) {
                        Text(
                            text = "Precio por unidad",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        BasicTextField(
                            value = precioUnidad,
                            onValueChange = {
                                precioUnidad = it
                                precioEditado = true
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                textAlign = TextAlign.End
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { campo ->
                                Box(contentAlignment = Alignment.CenterEnd) {
                                    if (precioUnidad.isEmpty()) {
                                        Text("0,00", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    campo()
                                }
                            },
                            modifier = Modifier.widthIn(min = 60.dp, max = 160.dp)
                        )
                        Text(text = " €", fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mostrarCalendario = true }
                            .padding(vertical = 16.dp)
                    ) {
                        Text(
                            text = "Fecha",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = fecha?.let { formatearFecha(it) } ?: "Hoy",
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                val importe = importeEuros.replace(',', '.').toDoubleOrNull()
                val precio = precioUnidad.replace(',', '.').toDoubleOrNull()

                if (importe == null || precio == null || precio <= 0.0) {
                    onMensaje("Revisa el importe y el precio")
                } else {
                    viewModel.insertarOperacion(
                        nombreCriptomoneda = criptoSeleccionada.name,
                        importeEuros = importe,
                        precioUnidad = precio,
                        fecha = fecha ?: System.currentTimeMillis(),
                        esVenta = esVenta
                    )
                    onMensaje("Operación guardada")
                    onGuardada()
                }
            },
            enabled = formularioValido,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .height(60.dp)
        ) {
            Text(
                text = "${if (esVenta) "Vender" else "Comprar"} ${criptoSeleccionada.simbolo}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (mostrarCalendario) {
        val estadoCalendario = rememberDatePickerState(
            initialSelectedDateMillis = fecha ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    fecha = estadoCalendario.selectedDateMillis?.let { fechaLocalDesdeCalendario(it) }
                    mostrarCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = estadoCalendario)
        }
    }
}

/** Interruptor Comprar / Vender. */
@Composable
private fun SelectorTipo(esVenta: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp)
    ) {
        listOf(false to "Comprar", true to "Vender").forEach { (venta, texto) ->
            val seleccionado = esVenta == venta
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (seleccionado) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onCambio(venta) }
            ) {
                Text(
                    text = texto,
                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                    color = if (seleccionado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Fila con la cripto elegida; al pulsarla se despliega la lista de criptomonedas. */
@Composable
private fun SelectorCripto(
    seleccionada: Criptomoneda,
    precioMercado: Double?,
    onSeleccion: (Criptomoneda) -> Unit
) {
    var menuAbierto by rememberSaveable { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { menuAbierto = true },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                LogoCripto(cripto = seleccionada, tamano = 44.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 14.dp)
                ) {
                    Text(
                        text = "${seleccionada.nombre} · ${seleccionada.simbolo}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = precioMercado?.let { "Precio actual: ${formatearPrecio(it)}" } ?: "Precio actual no disponible",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Cambiar criptomoneda")
            }
        }

        DropdownMenu(
            expanded = menuAbierto,
            onDismissRequest = { menuAbierto = false }
        ) {
            Criptomoneda.entries.forEach { cripto ->
                DropdownMenuItem(
                    leadingIcon = { LogoCripto(cripto) },
                    text = { Text(cripto.nombre) },
                    trailingIcon = { Text(cripto.simbolo, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = {
                        onSeleccion(cripto)
                        menuAbierto = false
                    }
                )
            }
        }
    }
}

/** Importe en euros en tamaño grande. */
@Composable
private fun CampoImporte(valor: String, onValorChange: (String) -> Unit) {
    val estilo = TextStyle(
        fontSize = 52.sp,
        lineHeight = 58.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1).sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = valor,
            onValueChange = onValorChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = estilo,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { campo ->
                Box(contentAlignment = Alignment.Center) {
                    if (valor.isEmpty()) {
                        Text("0", style = estilo.copy(color = MaterialTheme.colorScheme.outline))
                    }
                    campo()
                }
            },
            // El ancho se ajusta al número escrito para que el símbolo € quede pegado a él
            modifier = Modifier
                .width(IntrinsicSize.Min)
                .widthIn(max = 260.dp)
        )
        Text(
            text = " €",
            style = estilo.copy(
                color = if (valor.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

/**
 * El calendario devuelve la medianoche UTC del día elegido. Se pasa a la medianoche local de ese día;
 * si es hoy se devuelve null para guardar la hora actual, como hacía el formulario original.
 */
private fun fechaLocalDesdeCalendario(utc: Long): Long? {
    val dia = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utc }
    val local = Calendar.getInstance().apply {
        clear()
        set(dia.get(Calendar.YEAR), dia.get(Calendar.MONTH), dia.get(Calendar.DAY_OF_MONTH))
    }
    val hoy = Calendar.getInstance()
    val esHoy = local.get(Calendar.YEAR) == hoy.get(Calendar.YEAR) &&
        local.get(Calendar.DAY_OF_YEAR) == hoy.get(Calendar.DAY_OF_YEAR)
    return if (esHoy) null else local.timeInMillis
}

/** Número con coma decimal y sin separador de miles, para poder editarlo. */
private fun formatearDecimalEditable(valor: Double): String {
    val decimales = when {
        valor >= 1 -> 2
        valor >= 0.01 -> 4
        else -> 8
    }
    return String.format(Locale.forLanguageTag("es-ES"), "%.${decimales}f", valor)
}

@Composable
fun LogoCripto(cripto: Criptomoneda, tamano: Dp = 32.dp) {
    Image(
        painter = painterResource(id = cripto.icono),
        contentDescription = cripto.nombre,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(Color.White)
    )
}
