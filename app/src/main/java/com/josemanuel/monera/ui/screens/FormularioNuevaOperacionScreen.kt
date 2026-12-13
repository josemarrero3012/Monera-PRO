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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.ui.components.Aviso
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.viewmodel.OperacionViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Tipos de operación que se pueden registrar en el formulario. */
enum class TipoOperacion(val etiqueta: String) {
    COMPRA("Comprar"),
    VENTA("Vender"),
    SALDO_INICIAL("Saldo inicial")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioNuevaOperacion(
    viewModel: OperacionViewModel,
    criptoInicial: Criptomoneda?,
    monedas: List<MonedaMercado>,
    onVolver: () -> Unit,
    onGuardada: () -> Unit,
    onAviso: (Aviso) -> Unit = {},
    /** Operación que se edita: el formulario sale relleno con sus datos y la guarda con el mismo id. */
    operacionEditar: OperacionEntity? = null
) {
    val editando = operacionEditar
    val criptoEditada = editando?.let { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }
    var criptoSeleccionada by rememberSaveable {
        mutableStateOf(criptoEditada ?: criptoInicial ?: Criptomoneda.entries.first())
    }
    var tipo by rememberSaveable {
        mutableStateOf(
            when {
                editando == null -> TipoOperacion.COMPRA
                editando.esSaldoInicial -> TipoOperacion.SALDO_INICIAL
                editando.esVenta -> TipoOperacion.VENTA
                else -> TipoOperacion.COMPRA
            }
        )
    }
    val esOperacion = editando != null && !editando.esSaldoInicial
    var importeEuros by rememberSaveable {
        mutableStateOf(if (esOperacion) formatearUnidadesEditable(editando!!.importeEuros) else "")
    }
    var precioUnidad by rememberSaveable {
        mutableStateOf(if (esOperacion) formatearUnidadesEditable(editando!!.precioUnidad) else "")
    }
    // Al editar se respeta el precio guardado: no se sustituye por el de mercado
    var precioEditado by rememberSaveable { mutableStateOf(editando != null) }
    // Campos del saldo inicial: unidades que ya se tienen y precio medio (opcional)
    var cantidadSaldo by rememberSaveable {
        mutableStateOf(if (editando?.esSaldoInicial == true) formatearUnidadesEditable(editando.totalUnidades) else "")
    }
    var precioMedio by rememberSaveable {
        mutableStateOf(
            if (editando?.esSaldoInicial == true && editando.precioMedioConocido) formatearUnidadesEditable(editando.precioUnidad) else ""
        )
    }
    var fecha by rememberSaveable { mutableStateOf(editando?.takeUnless { it.sinFecha() }?.fecha) }
    var mostrarCalendario by rememberSaveable { mutableStateOf(false) }

    val esVenta = tipo == TipoOperacion.VENTA
    val esSaldo = tipo == TipoOperacion.SALDO_INICIAL
    val precioMercado = monedas.find { it.id == criptoSeleccionada.idCoinGecko }?.precioActual

    // Rellena el precio con el de mercado mientras el usuario no lo haya cambiado a mano
    LaunchedEffect(criptoSeleccionada, precioMercado) {
        if (!precioEditado) {
            precioUnidad = precioMercado?.let { formatearDecimalEditable(it) } ?: ""
        }
    }

    val importeNumero = leerNumero(importeEuros)
    val precioNumero = leerNumero(precioUnidad)
    val cantidadSaldoNumero = leerNumero(cantidadSaldo)
    val precioMedioNumero = leerNumero(precioMedio)
    val formularioValido = if (esSaldo) {
        cantidadSaldoNumero != null && cantidadSaldoNumero > 0
    } else {
        importeEuros.isNotBlank() && precioUnidad.isNotBlank()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = if (editando != null) "Editar operación" else "Nueva operación", onVolver = onVolver)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SelectorTipo(tipo = tipo, onCambio = { tipo = it })

            SelectorCripto(
                seleccionada = criptoSeleccionada,
                precioMercado = precioMercado,
                onSeleccion = { criptoSeleccionada = it }
            )

            // Importe (o cantidad, en el saldo inicial) grande y centrado
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = when (tipo) {
                        TipoOperacion.COMPRA -> "¿Cuánto inviertes?"
                        TipoOperacion.VENTA -> "¿Cuánto vendes?"
                        TipoOperacion.SALDO_INICIAL -> "¿Cuántos ${criptoSeleccionada.simbolo} tienes ya?"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (esSaldo) {
                    CampoImporte(
                        valor = cantidadSaldo,
                        onValorChange = { cantidadSaldo = it },
                        sufijo = criptoSeleccionada.simbolo
                    )
                } else {
                    CampoImporte(valor = importeEuros, onValorChange = { importeEuros = it })
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (esSaldo) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Text(
                            text = when {
                                cantidadSaldoNumero == null -> "Escribe cuántos tienes"
                                precioMercado == null -> "Precio de hoy no disponible"
                                else -> "≈ ${formatearEuros(cantidadSaldoNumero * precioMercado)} al precio de hoy"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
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
            }

            // Precio por unidad (o precio medio) y fecha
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (esSaldo) "Precio medio" else "Precio por unidad",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            if (esSaldo) {
                                Spacer(modifier = Modifier.width(8.dp))
                                EtiquetaOpcional()
                            }
                        }
                        val valorPrecio = if (esSaldo) precioMedio else precioUnidad
                        BasicTextField(
                            value = valorPrecio,
                            onValueChange = {
                                if (esSaldo) {
                                    precioMedio = it
                                } else {
                                    precioUnidad = it
                                    precioEditado = true
                                }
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
                                    if (valorPrecio.isEmpty()) {
                                        Text(
                                            text = if (esSaldo) "Sin indicar" else "0,00",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    campo()
                                }
                            },
                            modifier = Modifier.widthIn(min = 60.dp, max = 120.dp)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "Fecha", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (esSaldo) {
                                Spacer(modifier = Modifier.width(8.dp))
                                EtiquetaOpcional()
                            }
                        }
                        Text(
                            text = fecha?.let { formatearFecha(it) } ?: if (esSaldo) "Sin fecha" else "Hoy",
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

            if (esSaldo) {
                Text(
                    text = if (precioMedioNumero == null) {
                        "¿No recuerdas a qué precio compraste? Déjalo vacío: tomaremos el de hoy" +
                            (precioMercado?.let { " (${formatearPrecio(it)})" } ?: "") +
                            " como punto de partida y tus ganancias contarán desde hoy. " +
                            "Este saldo no resta dinero de ningún sitio."
                    } else {
                        "Coste total: ${formatearEuros((cantidadSaldoNumero ?: 0.0) * precioMedioNumero)}. " +
                            "Tus ganancias y pérdidas se calcularán a partir de este precio medio. " +
                            "Este saldo no resta dinero de ningún sitio."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        Button(
            onClick = {
                if (esSaldo) {
                    val unidades = cantidadSaldoNumero
                    if (unidades == null || unidades <= 0.0 || (precioMedio.isNotBlank() && (precioMedioNumero == null || precioMedioNumero <= 0.0))) {
                        onAviso(Aviso("No se ha podido guardar", "Revisa la cantidad y el precio medio", esError = true))
                    } else {
                        viewModel.insertarSaldoInicial(
                            nombreCriptomoneda = criptoSeleccionada.name,
                            unidades = unidades,
                            precioMedio = precioMedioNumero,
                            precioMercado = precioMercado,
                            fecha = fecha,
                            id = editando?.id ?: 0
                        )
                        onAviso(
                            Aviso(if (editando != null) "Cambios guardados" else "Saldo inicial guardado", "${formatearUnidades(unidades)} ${criptoSeleccionada.simbolo}")
                        )
                        onGuardada()
                    }
                } else if (importeNumero == null || precioNumero == null || precioNumero <= 0.0) {
                    onAviso(Aviso("No se ha podido guardar", "Revisa el importe y el precio", esError = true))
                } else {
                    if (editando != null) {
                        viewModel.actualizarOperacion(
                            id = editando.id,
                            nombreCriptomoneda = criptoSeleccionada.name,
                            importeEuros = importeNumero,
                            precioUnidad = precioNumero,
                            fecha = fecha ?: System.currentTimeMillis(),
                            esVenta = esVenta
                        )
                    } else {
                        viewModel.insertarOperacion(
                            nombreCriptomoneda = criptoSeleccionada.name,
                            importeEuros = importeNumero,
                            precioUnidad = precioNumero,
                            fecha = fecha ?: System.currentTimeMillis(),
                            esVenta = esVenta
                        )
                    }
                    onAviso(
                        Aviso(
                            if (editando != null) "Cambios guardados" else "Operación guardada",
                            "${if (esVenta) "Venta" else "Compra"} de " +
                                "${formatearUnidades(importeNumero / precioNumero)} ${criptoSeleccionada.simbolo} · " +
                                formatearEuros(importeNumero)
                        )
                    )
                    onGuardada()
                }
            },
            enabled = formularioValido,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = coloresMonera.botonNaranja,
                contentColor = coloresMonera.sobreBotonNaranja
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .height(60.dp)
        ) {
            Text(
                text = if (editando != null) "Guardar cambios" else when (tipo) {
                    TipoOperacion.COMPRA -> "Comprar ${criptoSeleccionada.simbolo}"
                    TipoOperacion.VENTA -> "Vender ${criptoSeleccionada.simbolo}"
                    TipoOperacion.SALDO_INICIAL -> "Añadir saldo inicial"
                },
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
                // En el saldo inicial la fecha es opcional: se puede quitar
                if (esSaldo && fecha != null) {
                    TextButton(onClick = {
                        fecha = null
                        mostrarCalendario = false
                    }) { Text("Sin fecha") }
                } else {
                    TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
                }
            }
        ) {
            DatePicker(state = estadoCalendario)
        }
    }
}

/** Etiqueta pequeña que marca un campo como opcional. */
@Composable
internal fun EtiquetaOpcional() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = "Opcional",
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

/** Interruptor Comprar / Vender / Saldo inicial. El tipo elegido se marca con el naranja de la app. */
@Composable
private fun SelectorTipo(tipo: TipoOperacion, onCambio: (TipoOperacion) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp)
    ) {
        TipoOperacion.entries.forEach { opcion ->
            val seleccionado = tipo == opcion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (seleccionado) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onCambio(opcion) }
            ) {
                Text(
                    text = opcion.etiqueta,
                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                    color = if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** Fila con la cripto elegida; al pulsarla sube una hoja inferior con buscador y la lista de criptomonedas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectorCripto(
    seleccionada: Criptomoneda,
    precioMercado: Double?,
    onSeleccion: (Criptomoneda) -> Unit
) {
    var hojaAbierta by rememberSaveable { mutableStateOf(false) }

    Surface(
        onClick = { hojaAbierta = true },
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

    if (hojaAbierta) {
        val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val alcance = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { hojaAbierta = false },
            sheetState = estadoHoja,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            HojaSeleccionCripto(
                seleccionada = seleccionada,
                onSeleccion = { cripto ->
                    onSeleccion(cripto)
                    alcance.launch { estadoHoja.hide() }.invokeOnCompletion { hojaAbierta = false }
                }
            )
        }
    }
}

/** Contenido de la hoja: título, buscador por nombre o símbolo y la lista filtrada. */
@Composable
internal fun HojaSeleccionCripto(
    seleccionada: Criptomoneda,
    onSeleccion: (Criptomoneda) -> Unit
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    val consulta = busqueda.trim()
    val filtradas = Criptomoneda.entries.filter {
        consulta.isEmpty() ||
            it.nombre.contains(consulta, ignoreCase = true) ||
            it.simbolo.contains(consulta, ignoreCase = true)
    }

    // Altura fija (máxima de la hoja): al filtrar, la hoja no se encoge y los resultados quedan arriba.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
    ) {
        Text(
            text = "Elige criptomoneda",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 14.dp)
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            ) {
                if (busqueda.isEmpty()) {
                    Text(
                        text = "Buscar por nombre o símbolo",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filtradas.isEmpty()) {
            Text(
                text = "No hay criptomonedas que coincidan con «$consulta»",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filtradas, key = { it.name }) { cripto ->
                    FilaCriptoHoja(
                        cripto = cripto,
                        elegida = cripto == seleccionada,
                        onClick = { onSeleccion(cripto) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaCriptoHoja(cripto: Criptomoneda, elegida: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (elegida) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        LogoCripto(cripto = cripto, tamano = 36.dp)
        Text(
            text = cripto.nombre,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (elegida) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        )
        Text(
            text = cripto.simbolo,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(modifier = Modifier.padding(start = 10.dp).size(20.dp)) {
            if (elegida) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Seleccionada",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Importe en euros (o, con sufijo, una cantidad de cripto) en tamaño grande. */
@Composable
private fun CampoImporte(valor: String, onValorChange: (String) -> Unit, sufijo: String? = null) {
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
        if (sufijo == null) {
            Text(
                text = " €",
                style = estilo.copy(
                    color = if (valor.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                )
            )
        } else {
            Text(
                text = " $sufijo",
                style = estilo.copy(fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}

/**
 * El calendario devuelve la medianoche UTC del día elegido. Se pasa a la medianoche local de ese día;
 * si es hoy se devuelve null para guardar la hora actual, como hacía el formulario original.
 */
internal fun fechaLocalDesdeCalendario(utc: Long): Long? {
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

/** Lee un número escrito por el usuario: admite coma decimal y puntos de miles ("2.000,5"). */
internal fun leerNumero(texto: String): Double? {
    val limpio = texto.trim().replace(" ", "")
    if (limpio.isEmpty()) return null
    val normalizado = if (limpio.contains(',')) {
        limpio.replace(".", "").replace(',', '.')
    } else if (limpio.count { it == '.' } > 1 || Regex("""^\d{1,3}(\.\d{3})+$""").matches(limpio)) {
        limpio.replace(".", "")
    } else {
        limpio
    }
    return normalizado.toDoubleOrNull()
}

/** Cantidad de cripto con coma decimal, sin separador de miles y sin ceros sobrantes, para poder editarla. */
private fun formatearUnidadesEditable(valor: Double): String =
    java.math.BigDecimal(valor.toString()).stripTrailingZeros().toPlainString().replace('.', ',')

/** Número con coma decimal y sin separador de miles, para poder editarlo. */
internal fun formatearDecimalEditable(valor: Double): String {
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
