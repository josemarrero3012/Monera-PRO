package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.viewmodel.OperacionViewModel
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FiltroOperaciones(val etiqueta: String) {
    TODAS("Todas"),
    COMPRAS("Compras"),
    VENTAS("Ventas")
}

@Composable
fun PantallaPrincipal(
    viewModel: OperacionViewModel,
    onOperacionClick: (Int) -> Unit,
    onNuevaOperacionClick: () -> Unit
) {

    val operaciones by viewModel.listaOperaciones.collectAsStateWithLifecycle()

    var filtro by remember { mutableStateOf(FiltroOperaciones.TODAS) }

    if (operaciones.isEmpty()) {
        EstadoVacio(onNuevaOperacionClick = onNuevaOperacionClick)
    } else {
        val filtradas = when (filtro) {
            FiltroOperaciones.TODAS -> operaciones
            FiltroOperaciones.COMPRAS -> operaciones.filter { !it.esVenta && !it.esSaldoInicial }
            FiltroOperaciones.VENTAS -> operaciones.filter { it.esVenta }
        }
        val porMes = filtradas
            .sortedByDescending { it.fecha }
            .groupBy { if (it.sinFecha()) "Sin fecha" else formatearMes(it.fecha) }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                TarjetaResumen(operaciones = operaciones)
            }

            item {
                FiltrosOperaciones(
                    operaciones = operaciones,
                    filtro = filtro,
                    onFiltroChange = { filtro = it }
                )
            }

            if (filtradas.isEmpty()) {
                item {
                    Text(
                        text = "No hay operaciones con este filtro.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            porMes.forEach { (mes, opsDelMes) ->
                item(key = "mes_$mes") {
                    CabeceraMes(mes = mes)
                }
                items(opsDelMes, key = { it.id }) { operacion ->
                    TarjetaOperacion(operacion = operacion, onClick = { onOperacionClick(operacion.id) })
                }
            }
        }
    }
}

@Composable
fun TarjetaResumen(operaciones: List<OperacionEntity>) {

    val totalInvertido = operaciones.filter { !it.esVenta }.sumOf { it.importeEuros }
    val totalRecuperado = operaciones.filter { it.esVenta }.sumOf { it.importeEuros }
    val netoInvertido = totalInvertido - totalRecuperado

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Total invertido",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = "${operaciones.size} operaciones",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = formatearEuros(totalInvertido),
                style = MaterialTheme.typography.displaySmall
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DatoResumen(
                    titulo = "Recuperado (ventas)",
                    valor = formatearEuros(totalRecuperado),
                    colorValor = coloresMonera.venta,
                    modifier = Modifier.weight(1f)
                )
                DatoResumen(
                    titulo = "Neto invertido",
                    valor = formatearEuros(netoInvertido),
                    colorValor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            if (totalInvertido > 0) {
                Spacer(modifier = Modifier.height(16.dp))
                BarraReparto(operaciones = operaciones)
            }
        }
    }
}

@Composable
fun BarraReparto(operaciones: List<OperacionEntity>) {
    val repartos = operaciones
        .filter { !it.esVenta && it.importeEuros > 0 }
        .groupBy { it.nombreCriptomoneda.uppercase() }
        .mapValues { (_, compras) -> compras.sumOf { it.importeEuros } }
        .toList()
        .sortedByDescending { it.second }
    val total = repartos.sumOf { it.second }

    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            repartos.forEach { (nombre, importe) ->
                Box(
                    modifier = Modifier
                        .weight((importe / total).toFloat())
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(buscarCripto(nombre)?.color ?: Color.Gray)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            repartos.take(3).forEach { (nombre, importe) ->
                val cripto = buscarCripto(nombre)
                val porcentaje = (importe / total * 100).toInt()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(cripto?.color ?: Color.Gray, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${cripto?.simbolo ?: nombre} $porcentaje %",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DatoResumen(titulo: String, valor: String, colorValor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colorValor
        )
    }
}

@Composable
fun FiltrosOperaciones(
    operaciones: List<OperacionEntity>,
    filtro: FiltroOperaciones,
    onFiltroChange: (FiltroOperaciones) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FiltroOperaciones.entries.forEach { opcion ->
            val numero = when (opcion) {
                FiltroOperaciones.TODAS -> null
                FiltroOperaciones.COMPRAS -> operaciones.count { !it.esVenta && !it.esSaldoInicial }
                FiltroOperaciones.VENTAS -> operaciones.count { it.esVenta }
            }
            val seleccionado = filtro == opcion

            FilterChip(
                selected = seleccionado,
                onClick = { onFiltroChange(opcion) },
                label = { Text(if (numero == null) opcion.etiqueta else "${opcion.etiqueta} · $numero") },
                leadingIcon = if (seleccionado) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(18.dp)
            )
        }
    }
}

@Composable
fun CabeceraMes(mes: String) {
    Text(
        text = mes.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp)
    )
}

@Composable
fun EstadoVacio(onNuevaOperacionClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(112.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                contentDescription = null,
                modifier = Modifier.size(52.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Empieza tu cartera",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Registra tu primera compra o venta de criptomonedas y aquí verás tu resumen y tu historial.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = onNuevaOperacionClick, modifier = Modifier.height(48.dp)) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(text = "Añadir operación")
        }
    }
}

@Composable
fun TarjetaOperacion(operacion: OperacionEntity, onClick: () -> Unit = {}) {

    val criptomoneda = buscarCripto(operacion.nombreCriptomoneda)
    val nombre = criptomoneda?.nombre ?: operacion.nombreCriptomoneda
    val simbolo = criptomoneda?.simbolo ?: ""

    val signoEuros = if (operacion.esVenta) "+" else "−"
    val signoUnidades = if (operacion.esVenta) "−" else "+"
    val colorImporte = if (operacion.esVenta) coloresMonera.ganancia else coloresMonera.perdida
    val unidadesTexto = "$signoUnidades${formatearUnidades(operacion.totalUnidades)} $simbolo"

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (criptomoneda != null) {
                LogoCripto(cripto = criptomoneda, tamano = 44.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Gray),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "?", color = Color.White)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtiquetaTipo(esVenta = operacion.esVenta, esSaldoInicial = operacion.esSaldoInicial)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (operacion.sinFecha()) "Sin fecha" else formatearFechaCorta(operacion.fecha),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                // El saldo inicial no mueve dinero: se muestran las unidades y su precio medio
                Text(
                    text = if (operacion.esSaldoInicial) unidadesTexto else signoEuros + formatearEuros(operacion.importeEuros),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (operacion.esSaldoInicial) MaterialTheme.colorScheme.onSurface else colorImporte
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (operacion.esSaldoInicial) textoPrecioSaldo(operacion) else unidadesTexto,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EtiquetaTipo(esVenta: Boolean, esSaldoInicial: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = when {
            esSaldoInicial -> MaterialTheme.colorScheme.primaryContainer
            esVenta -> coloresMonera.fondoVenta
            else -> coloresMonera.fondoCompra
        },
        contentColor = when {
            esSaldoInicial -> MaterialTheme.colorScheme.onPrimaryContainer
            esVenta -> coloresMonera.venta
            else -> coloresMonera.compra
        }
    ) {
        Text(
            text = when {
                esSaldoInicial -> "Saldo inicial"
                esVenta -> "Venta"
                else -> "Compra"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** Precio medio de un saldo inicial, o el de mercado que se tomó al registrarlo si el usuario no lo indicó. */
fun textoPrecioSaldo(operacion: OperacionEntity): String = when {
    operacion.precioUnidad <= 0.0 -> "sin precio medio"
    operacion.precioMedioConocido -> "media ${formatearEuros(operacion.precioUnidad)}"
    else -> "a ${formatearEuros(operacion.precioUnidad)} al registrar"
}

fun buscarCripto(nombreGuardado: String): Criptomoneda? =
    Criptomoneda.desdeNombreGuardado(nombreGuardado)

fun formatearEuros(importe: Double): String =
    String.format(Locale.forLanguageTag("es-ES"), "%,.2f €", importe)

fun formatearUnidades(cantidad: Double): String {
    val simbolos = DecimalFormatSymbols(Locale.forLanguageTag("es-ES"))
    return DecimalFormat("#,##0.######", simbolos).format(cantidad)
}

fun formatearFecha(fecha: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    return formato.format(Date(fecha))
}

fun formatearFechaCorta(fecha: Long): String {
    val formato = SimpleDateFormat("dd MMM", Locale.forLanguageTag("es-ES"))
    return formato.format(Date(fecha))
}

fun formatearMes(fecha: Long): String {
    val formato = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-ES"))
    return formato.format(Date(fecha))
}

@Preview(showBackground = true)
@Composable
fun TarjetaResumenPreview() {
    MoneraTheme {
        TarjetaResumen(
            operaciones = listOf(
                OperacionEntity(nombreCriptomoneda = "BITCOIN", importeEuros = 100.0, precioUnidad = 50000.0,
                    fecha = 0L, esVenta = false, totalUnidades = 0.002),
                OperacionEntity(nombreCriptomoneda = "ETHEREUM", importeEuros = 40.0, precioUnidad = 2000.0,
                    fecha = 0L, esVenta = true, totalUnidades = 0.02)
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EstadoVacioPreview() {
    MoneraTheme {
        Surface { EstadoVacio(onNuevaOperacionClick = {}) }
    }
}

@Preview(showBackground = true)
@Composable
fun TarjetaOperacionPreview() {
    MoneraTheme {
        TarjetaOperacion(
            operacion = OperacionEntity(
                nombreCriptomoneda = "BITCOIN",
                importeEuros = 100.0,
                precioUnidad = 50000.0,
                fecha = 0L,
                esVenta = false,
                totalUnidades = 0.002
            )
        )
    }
}
