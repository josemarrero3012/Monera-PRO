package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.sumaDecimal
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.ORDEN_CRONOLOGICO
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.MosaicoIcono
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.components.SeccionDesplegable
import com.josemanuel.monera.ui.components.BotonIcono
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.viewmodel.OperacionViewModel
import com.josemanuel.monera.data.CambioOperacion
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.EstadoSync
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

/** Mis operaciones, leyendo la lista del ViewModel. */
@Composable
fun PantallaPrincipal(
    viewModel: OperacionViewModel,
    onOperacionClick: (String) -> Unit,
    onNuevaOperacionClick: () -> Unit,
    onVolver: (() -> Unit)? = null,
    criptoInicial: Criptomoneda? = null
) {
    val operaciones by viewModel.listaOperaciones.collectAsStateWithLifecycle()
    val estados by viewModel.estados.collectAsStateWithLifecycle()
    val rechazados by viewModel.rechazados.collectAsStateWithLifecycle()
    val carga by viewModel.carga.collectAsStateWithLifecycle()
    ListaOperaciones(
        operaciones, onOperacionClick, onNuevaOperacionClick, onVolver, criptoInicial,
        estados = estados,
        rechazados = rechazados,
        carga = carga,
        onReintentar = { viewModel.reintentar(it) },
        onDescartar = viewModel::descartar
    )
}

/**
 * Historial de operaciones: neto invertido, compras y ventas, filtros por tipo y por cripto,
 * y las operaciones agrupadas por mes en filas compactas que abren su detalle.
 */
@Composable
fun ListaOperaciones(
    operaciones: List<OperacionEntity>,
    onOperacionClick: (String) -> Unit,
    onNuevaOperacionClick: () -> Unit,
    onVolver: (() -> Unit)? = null,
    criptoInicial: Criptomoneda? = null,
    estados: Map<String, EstadoSync> = emptyMap(),
    rechazados: List<CambioOperacion> = emptyList(),
    carga: EstadoCarga = EstadoCarga.LISTA,
    onReintentar: (CambioOperacion) -> Unit = {},
    onDescartar: (CambioOperacion) -> Unit = {}
) {
    var filtro by rememberSaveable { mutableStateOf(FiltroOperaciones.TODAS) }
    var cripto by rememberSaveable { mutableStateOf(criptoInicial) }
    var eligiendoCripto by rememberSaveable { mutableStateOf(false) }
    val margen = margenPantalla()

    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Mis operaciones", onVolver = onVolver) {
            if (operaciones.isNotEmpty()) BotonIcono(IconosMonera.Filtros, "Filtrar por criptomoneda", { eligiendoCripto = true })
        }

        // Los cambios rechazados van arriba aunque la lista esté vacía (un alta rechazada no está en ella)
        AvisoCambiosRechazados(
            rechazados = rechazados,
            onReintentar = onReintentar,
            onDescartar = onDescartar,
            modifier = Modifier.padding(start = margen, end = margen, bottom = 10.dp)
        )

        if (operaciones.isEmpty()) {
            Box(modifier = Modifier.weight(1f)) {
                val cargando = textoCarga(carga, "tus operaciones")
                if (cargando != null) {
                    Text(
                        text = cargando,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = margen, vertical = 16.dp)
                    )
                } else {
                    EstadoVacio(onNuevaOperacionClick = onNuevaOperacionClick)
                }
            }
        } else {

        val deCripto = if (cripto == null) operaciones else operaciones.filter { buscarCripto(it.nombreCriptomoneda) == cripto }
        val filtradas = when (filtro) {
            FiltroOperaciones.TODAS -> deCripto
            FiltroOperaciones.COMPRAS -> deCripto.filter { !it.esVenta && !it.esSaldoInicial }
            FiltroOperaciones.VENTAS -> deCripto.filter { it.esVenta }
        }
        val porMes = filtradas
            .sortedWith(ORDEN_CRONOLOGICO.reversed())
            .groupBy { if (it.sinFecha()) "Sin fecha" else formatearMes(it.fecha) }

        LazyColumn(
            contentPadding = PaddingValues(start = margen, end = margen, bottom = 12.dp),
            modifier = Modifier.weight(1f)
        ) {
            item(key = "resumen") { TarjetaResumen(operaciones = deCripto) }

            item(key = "filtros") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 14.dp)) {
                    SelectorSegmentado(
                        opciones = FiltroOperaciones.entries.map { opcion ->
                            val n = when (opcion) {
                                FiltroOperaciones.TODAS -> null
                                FiltroOperaciones.COMPRAS -> deCripto.count { !it.esVenta && !it.esSaldoInicial }
                                FiltroOperaciones.VENTAS -> deCripto.count { it.esVenta }
                            }
                            if (n == null) opcion.etiqueta else "${opcion.etiqueta} · $n"
                        },
                        seleccion = filtro.ordinal,
                        onSeleccion = { filtro = FiltroOperaciones.entries[it] }
                    )
                    if (cripto != null) FiltroCripto(cripto = cripto, onAbrir = { eligiendoCripto = true }, onQuitar = { cripto = null })
                }
            }

            if (filtradas.isEmpty()) {
                item(key = "vacio") {
                    Text(
                        text = "No hay operaciones con este filtro.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            porMes.forEach { (mes, opsDelMes) ->
                item(key = "mes_$mes") {
                    Column {
                        CabeceraMes(mes = mes)
                        Panel {
                            opsDelMes.forEachIndexed { i, operacion ->
                                if (i > 0) Divisor()
                                TarjetaOperacion(operacion = operacion, onClick = { onOperacionClick(operacion.id) }, estado = estados[operacion.id])
                            }
                        }
                    }
                }
            }
        }

        PieAcciones {
            BotonPrincipal(texto = "Nueva operación", onClick = onNuevaOperacionClick, modifier = Modifier.weight(1f))
        }
        }
    }

    if (eligiendoCripto) {
        val presentes = remember(operaciones) {
            operaciones.mapNotNull { buscarCripto(it.nombreCriptomoneda) }.distinct().sortedBy { it.nombre }
        }
        HojaInferior(titulo = "Filtrar por cripto", onCerrar = { eligiendoCripto = false }) {
            OpcionCripto(texto = "Todas las criptos", elegida = cripto == null, logo = null) {
                cripto = null
                eligiendoCripto = false
            }
            presentes.forEach { c ->
                val n = operaciones.count { buscarCripto(it.nombreCriptomoneda) == c }
                OpcionCripto(texto = "${c.nombre} · $n", elegida = c == cripto, logo = c) {
                    cripto = c
                    eligiendoCripto = false
                }
            }
        }
    }
}

/** Píldora del filtro por cripto: abre la hoja para elegirla; con una elegida, se puede quitar. */
@Composable
private fun FiltroCripto(cripto: Criptomoneda?, onAbrir: () -> Unit, onQuitar: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(CircleShape)
                .background(if (cripto != null) MaterialTheme.colorScheme.primaryContainer else colorCarril())
                .clickable(onClickLabel = "Filtrar por cripto", onClick = onAbrir)
                .padding(start = if (cripto != null) 6.dp else 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)
        ) {
            if (cripto != null) LogoActivo(cripto, 22.dp) else Icon(IconosMonera.Filtros, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(
                text = cripto?.nombre ?: "Todas las criptos",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
        if (cripto != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colorCarril())
                    .clickable(onClickLabel = "Quitar el filtro", onClick = onQuitar)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Quitar el filtro", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun OpcionCripto(texto: String, elegida: Boolean, logo: Criptomoneda?, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (elegida) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        if (logo != null) LogoActivo(logo, 32.dp) else MosaicoIcono(IconosMonera.Filtros, modifier = Modifier.size(32.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (elegida) Icon(Icons.Default.Check, contentDescription = "Elegida", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    }
}

/**
 * Neto invertido (lo que has puesto menos lo que has sacado, con comisiones) y el total de compras y ventas.
 * Los saldos iniciales no son dinero nuevo: se cuentan aparte.
 */
@Composable
fun TarjetaResumen(operaciones: List<OperacionEntity>) {
    val compras = operaciones.filter { !it.esVenta && !it.esSaldoInicial }
    val balance = MotorFinanciero.balance(operaciones)
    val saldos = operaciones.filter { it.esSaldoInicial }
    val totalCompras = balance.aportado
    val totalVentas = balance.recuperado
    val netoInvertido = balance.inversionNeta

    TarjetaDestacada {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Neto invertido",
                style = EstilosMonera.antetitulo,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (operaciones.size == 1) "1 operación" else "${operaciones.size} operaciones",
                style = EstilosMonera.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(text = privado(formatearEuros(netoInvertido)), style = EstilosMonera.cifra, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
            Text("Compras · ${privado(formatearEuros(totalCompras))}", style = EstilosMonera.sub, modifier = Modifier.weight(1f))
            Text("Ventas · ${privado(formatearEuros(totalVentas))}", style = EstilosMonera.sub, modifier = Modifier.weight(1f))
        }
        if (saldos.isNotEmpty()) {
            Text(
                text = if (saldos.size == 1) "Y 1 saldo inicial, que no cuenta como dinero invertido"
                else "Y ${saldos.size} saldos iniciales, que no cuentan como dinero invertido",
                style = EstilosMonera.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
        if (totalCompras > 0) {
            var abierta by rememberSaveable { mutableStateOf(false) }
            SeccionDesplegable("Reparto de compras", abierta, { abierta = it }) {
                Text("Comisiones incluidas · ${privado(formatearEuros(balance.comisiones))}", style = EstilosMonera.sub)
                Spacer(Modifier.height(8.dp))
                BarraReparto(operaciones = compras)
            }
        }
    }
}

/** Reparto de las compras por cripto, en una barra con los colores de cada una. */
@Composable
fun BarraReparto(operaciones: List<OperacionEntity>) {
    val repartos = operaciones
        .filter { !it.esVenta && it.importeEuros > 0 }
        .groupBy { it.nombreCriptomoneda.uppercase() }
        .mapValues { (_, compras) -> compras.sumaDecimal { it.importeNeto } }
        .toList()
        .sortedByDescending { it.second }
    val total = repartos.sumaDecimal { it.second }
    if (total <= 0) return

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
                        style = EstilosMonera.sub,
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
            .clip(RoundedCornerShape(16.dp))
            .background(colorPanel())
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = titulo, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(text = valor, style = EstilosMonera.valor, color = colorValor, maxLines = 1)
    }
}

@Composable
fun CabeceraMes(mes: String) {
    Text(
        text = mes.replaceFirstChar { it.uppercase() },
        style = EstilosMonera.tituloBloque.copy(fontSize = 16.sp),
        modifier = Modifier.padding(start = 3.dp, top = 18.dp, bottom = 8.dp)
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
                .size(104.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(text = "Empieza tu cartera", style = EstilosMonera.titulo, textAlign = TextAlign.Center)

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Registra tu primera compra o venta de criptomonedas y aquí verás tu resumen y tu historial.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        BotonPrincipal(texto = "Añadir operación", onClick = onNuevaOperacionClick)
    }
}

/** Fila compacta de una operación: logo, nombre, tipo y fecha, y a la derecha el importe y las unidades. */
@Composable
fun TarjetaOperacion(operacion: OperacionEntity, onClick: () -> Unit = {}, estado: EstadoSync? = null) {
    val criptomoneda = buscarCripto(operacion.nombreCriptomoneda)
    val nombre = criptomoneda?.nombre ?: operacion.nombreCriptomoneda
    val simbolo = criptomoneda?.simbolo ?: ""

    val signoEuros = if (operacion.esVenta) "+" else "−"
    val signoUnidades = if (operacion.esVenta) "−" else "+"
    val colorImporte = if (operacion.esVenta) coloresMonera.venta else coloresMonera.compra
    val unidadesTexto = privado("$signoUnidades${formatearUnidades(operacion.totalUnidades)} $simbolo", "")
    val tipo = when {
        operacion.esSaldoInicial -> "Saldo inicial"
        operacion.esVenta -> "Venta"
        else -> "Compra"
    }
    val fecha = if (operacion.sinFecha()) "Sin fecha" else formatearFechaCorta(operacion.fecha)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp)
    ) {
        LogoActivo(criptomoneda, 36.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = nombre, style = EstilosMonera.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = listOfNotNull(tipo, fecha, operacion.nota).joinToString(" · "),
                style = EstilosMonera.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            EtiquetaEstadoSync(estado)
        }
        Column(horizontalAlignment = Alignment.End) {
            // El saldo inicial no mueve dinero: se muestran las unidades y su precio medio
            Text(
                text = if (operacion.esSaldoInicial) unidadesTexto else privado(signoEuros + formatearEuros(operacion.importeNeto)),
                style = EstilosMonera.valor.copy(fontSize = 16.sp),
                color = if (operacion.esSaldoInicial) MaterialTheme.colorScheme.onSurface else colorImporte,
                maxLines = 1
            )
            Text(
                text = if (operacion.esSaldoInicial) textoPrecioSaldo(operacion) else unidadesTexto,
                style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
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
    String.format(Locale.forLanguageTag("es-ES"), "%,.2f €", java.math.BigDecimal.valueOf(importe).setScale(2, java.math.RoundingMode.HALF_EVEN))

fun formatearUnidades(cantidad: Double): String {
    val simbolos = DecimalFormatSymbols(Locale.forLanguageTag("es-ES"))
    return DecimalFormat("#,##0.##################", simbolos).format(java.math.BigDecimal.valueOf(cantidad))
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
fun ListaOperacionesPreview() {
    MoneraTheme {
        Surface {
            ListaOperaciones(
                operaciones = listOf(
                    OperacionEntity(id = "1", nombreCriptomoneda = "BITCOIN", importeEuros = 100.0, precioUnidad = 50000.0,
                        fecha = 0L, esVenta = false, totalUnidades = 0.002),
                    OperacionEntity(id = "2", nombreCriptomoneda = "ETHEREUM", importeEuros = 40.0, precioUnidad = 2000.0,
                        fecha = 0L, esVenta = true, totalUnidades = 0.02)
                ),
                onOperacionClick = {},
                onNuevaOperacionClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun EstadoVacioPreview() {
    MoneraTheme {
        Surface { EstadoVacio(onNuevaOperacionClick = {}) }
    }
}
