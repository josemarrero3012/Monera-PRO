package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.hayStakingDeFuera
import com.josemanuel.monera.data.loPuesto
import com.josemanuel.monera.data.LoPuesto
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import com.josemanuel.monera.ui.components.letraGrande
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import com.josemanuel.monera.ui.components.formatearDia
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.CampoBuscar
import com.josemanuel.monera.ui.components.Medidas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.CambioOperacion
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.EstadoSync
import com.josemanuel.monera.data.ORDEN_CRONOLOGICO
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.color
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.data.sumaDecimal
import com.josemanuel.monera.ui.components.BotonIcono
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CifraRodante
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.MosaicoIcono
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.SeccionDesplegable
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.VacioConMoneda
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import kotlin.math.roundToInt

enum class FiltroOperaciones(val etiqueta: String) {
    TODAS("Todas"),
    COMPRAS("Compras"),
    VENTAS("Ventas"),
    /** Lo que ya se tenía al empezar: solo se ofrece si hay alguno. */
    SALDOS("Saldos")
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
    onDescartar: (CambioOperacion) -> Unit = {},
    onExportar: () -> Unit = {},
    stakings: List<Staking> = emptyList(),
    /** Lo que valía una cripto en un momento, para lo que ya se tenía sin precio. */
    precioEn: (idCoinGecko: String, instante: Long) -> Double? = { _, _ -> null }
) {
    var filtro by rememberSaveable { mutableStateOf(FiltroOperaciones.TODAS) }
    var cripto by rememberSaveable { mutableStateOf(criptoInicial) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var eligiendoCripto by rememberSaveable { mutableStateOf(false) }
    val margen = margenPantalla()
    // Con el teclado abierto, el sitio es para los resultados
    val escribiendo = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Operaciones", onVolver = onVolver) {
            if (operaciones.isNotEmpty()) {
                EnlaceAccion("Exportar", onExportar, icono = IconosMonera.Descargar)
                BotonIcono(IconosMonera.Filtros, "Filtrar por criptomoneda", { eligiendoCripto = true })
            }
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

        val deCripto = operaciones.filter { (cripto == null || buscarCripto(it.nombreCriptomoneda) == cripto) && it.contiene(busqueda) }
        val filtradas = when (filtro) {
            FiltroOperaciones.TODAS -> deCripto
            FiltroOperaciones.COMPRAS -> deCripto.filter { !it.esVenta && !it.esSaldoInicial }
            FiltroOperaciones.VENTAS -> deCripto.filter { it.esVenta }
            FiltroOperaciones.SALDOS -> deCripto.filter { it.esSaldoInicial }
        }
        val porMes = filtradas
            .sortedWith(ORDEN_CRONOLOGICO.reversed())
            .groupBy { if (it.sinFecha()) "Sin fecha" else formatearMes(it.fecha) }

        LazyColumn(
            contentPadding = PaddingValues(start = margen, end = margen, bottom = 12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (!escribiendo) item(key = "resumen") { 
                TarjetaResumen(
                    operaciones = deCripto,
                    puesto = loPuesto(operaciones, stakings, precioEn) { op -> (cripto == null || buscarCripto(op.nombreCriptomoneda) == cripto) && op.contiene(busqueda) },
                    stakingDeFuera = cripto == null && busqueda.isBlank() && hayStakingDeFuera(stakings)
                )
            }

            item(key = "filtros") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 14.dp)) {
                    CampoBuscar(busqueda, { busqueda = it }, "Criptomoneda o nota", Modifier.fillMaxWidth())
                    SelectorSegmentado(
                        opciones = FiltroOperaciones.entries.filter { it != FiltroOperaciones.SALDOS || filtro == it || operaciones.any { op -> op.esSaldoInicial } }.map { opcion ->
                            val n = when (opcion) {
                                FiltroOperaciones.TODAS -> null
                                FiltroOperaciones.COMPRAS -> deCripto.count { !it.esVenta && !it.esSaldoInicial }
                                FiltroOperaciones.VENTAS -> deCripto.count { it.esVenta }
                                FiltroOperaciones.SALDOS -> deCripto.count { it.esSaldoInicial }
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
                        text = if (busqueda.isBlank()) "No hay operaciones con este filtro." else "No hay operaciones con «${busqueda.trim()}».",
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

        if (!escribiendo) PieAcciones {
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
            .clip(RoundedCornerShape(Medidas.radioPieza))
            .background(if (elegida) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        if (logo != null) LogoActivo(logo, 32.dp) else MosaicoIcono(IconosMonera.Filtros, modifier = Modifier.size(32.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (elegida) Icon(Icons.Default.Check, contentDescription = "Elegida", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    }
}

/** La operación nombra [texto]: por la criptomoneda, su símbolo o la nota. */
fun OperacionEntity.contiene(texto: String): Boolean {
    val consulta = texto.trim().sinTildes()
    if (consulta.isEmpty()) return true
    val cripto = buscarCripto(nombreCriptomoneda)
    return listOfNotNull(nombreCriptomoneda, cripto?.nombre, cripto?.simbolo, nota).any { consulta in it.sinTildes() }
}

/** Lo que mueve una operación, con su comisión: lo que pagaste, lo que recibiste o lo que te costó lo que ya tenías. */
fun OperacionEntity.importeTotal(): Double = if (esSaldoInicial) importeEuros else importeNeto

/** Lo que has puesto, igual que en Cartera, y de dónde sale: compras, lo que ya tenías y ventas. */
@Composable
fun TarjetaResumen(operaciones: List<OperacionEntity>, puesto: LoPuesto = loPuesto(operaciones), stakingDeFuera: Boolean = false) {
    val compras = operaciones.filter { !it.esVenta && !it.esSaldoInicial }

    TarjetaDestacada {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = verboPuesto(puesto.total, total = true),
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
        CifraRodante(privado(formatearEuros(kotlin.math.abs(puesto.total))), Modifier.padding(top = 2.dp, bottom = 4.dp))
        partesDeLoPuesto(puesto).forEach { (nombre, importe) -> FilaPar(nombre, privado(importe), altoMinimo = 30.dp) }
        notasDeLoPuesto(puesto, stakingDeFuera).forEach {
            Text(it, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        if (puesto.compras > 0) {
            var abierta by rememberSaveable { mutableStateOf(false) }
            SeccionDesplegable("Reparto de compras", abierta, { abierta = it }) {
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
        // Las cuatro mayores con nombre; el resto se junta en «Otras» para que la leyenda las nombre todas
        .let { lista -> if (lista.size <= 5) lista else lista.take(4) + (OTRAS to lista.drop(4).sumaDecimal { it.second }) }
    val total = repartos.sumaDecimal { it.second }
    if (total <= 0) return
    val colores = coloresReparto(repartos.map { it.first })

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
                        .background(colores.getValue(nombre))
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repartos.forEach { (nombre, importe) ->
                val cripto = buscarCripto(nombre)
                val porcentaje = (importe / total * 100).roundToInt()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(colores.getValue(nombre), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${if (nombre == OTRAS) "Otras" else cripto?.simbolo ?: nombre} $porcentaje %",
                        style = EstilosMonera.sub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Las cuentas de «Has puesto», en el orden en que se suman y se restan. Lo que no hay no se nombra. */
fun partesDeLoPuesto(p: LoPuesto): List<Pair<String, String>> = buildList {
    if (p.compras > 0) add("Compras" to formatearEuros(p.compras))
    if (p.saldosIniciales > 0) add("Lo que ya tenías" to formatearEuros(p.saldosIniciales))
    if (p.ventas > 0) add("Ventas" to "−" + formatearEuros(p.ventas))
}

/** Lo que no está en esa cuenta, y por qué. */
fun notasDeLoPuesto(p: LoPuesto, stakingDeFuera: Boolean): List<String> = buildList {
    if (p.ventasSinCompra) add("Has vendido más de lo que tienes apuntado. Lo que no tiene compra no cuenta.")
    if (p.sinPrecio > 0) add("Sin contar lo que ya tenías y apuntaste sin precio.")
    if (stakingDeFuera) add("Sin contar el staking que añadiste aparte, que sí suma en Cartera.")
}

private const val OTRAS = "\u0000otras"

/**
 * Color de cada tramo: el de la marca, salvo que sea casi negro o se repita (varios logos son negros y sus
 * tramos no se distinguirían); entonces uno de reserva. «Otras» va en gris.
 */
@Composable
private fun coloresReparto(nombres: List<String>): Map<String, Color> {
    val reserva = listOf(Color(0xFF7C8DB5), Color(0xFF5FA8A0), Color(0xFFB58AA5), Color(0xFFC9A66B))
    val usados = mutableListOf<Color>()
    var siguiente = 0
    return nombres.associateWith { nombre ->
        val marca = if (nombre == OTRAS) MaterialTheme.colorScheme.outline else buscarCripto(nombre)?.color ?: Color.Gray
        val elegido = if (nombre != OTRAS && (marca.luminance() < 0.06f || marca in usados)) reserva[siguiente++ % reserva.size] else marca
        usados += elegido
        elegido
    }
}

@Composable
fun DatoResumen(titulo: String, valor: String, colorValor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Medidas.radioPieza))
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
        modifier = Modifier.padding(start = 3.dp, top = 18.dp, bottom = 8.dp).semantics { heading() }
    )
}

@Composable
fun EstadoVacio(onNuevaOperacionClick: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        VacioConMoneda("Aún no hay operaciones", ganada = true) {
            BotonPrincipal(texto = "Registrar una compra", onClick = onNuevaOperacionClick)
        }
    }
}

/** Fila compacta de una operación: logo, nombre, tipo y fecha, y a la derecha el importe y las unidades. */
@Composable
fun TarjetaOperacion(operacion: OperacionEntity, onClick: () -> Unit = {}, estado: EstadoSync? = null) {
    val criptomoneda = buscarCripto(operacion.nombreCriptomoneda)
    val nombre = criptomoneda?.nombre ?: operacion.nombreCriptomoneda
    val simbolo = criptomoneda?.simbolo ?: ""

    val unidadesTexto = privado("${formatearCantidad(operacion.totalUnidades)} $simbolo", "")
    val tipo = when {
        operacion.esSaldoInicial -> "Saldo inicial"
        operacion.esVenta -> "Venta"
        else -> "Compra"
    }
    val fecha = if (operacion.sinFecha()) "Sin fecha" else formatearDia(operacion.fecha)

    val grande = letraGrande()
    val cifras: @Composable () -> Unit = {
        Text(
            text = if (operacion.esSaldoInicial && operacion.importeEuros <= 0) "—" else privado(formatearEuros(operacion.importeTotal())),
            style = EstilosMonera.valorPar,
            maxLines = 1
        )
        Text(
            text = unidadesTexto,
            style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        if (operacion.comisionEuros > 0) Text(
            text = "${if (operacion.esVenta) "menos" else "con"} ${privado(formatearEuros(operacion.comisionEuros))} de comisión",
            style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }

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
                maxLines = if (grande) 3 else 1,
                overflow = TextOverflow.Ellipsis
            )
            // Con la letra grande, las cifras van debajo: al lado no dejaban sitio al nombre
            if (grande) cifras()
            EtiquetaEstadoSync(estado)
        }
        if (!grande) Column(horizontalAlignment = Alignment.End) { cifras() }
    }
}

@Composable
fun EtiquetaTipo(esVenta: Boolean, esSaldoInicial: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(Medidas.radioPieza),
        color = colorCarril(),
        contentColor = MaterialTheme.colorScheme.onSurface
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
    operacion.precioMedioConocido -> "media ${formatearPrecio(operacion.precioUnidad)}"
    // Corto para que quepa en la fila; el detalle de la operación explica que es el precio del día en que se registró
    else -> "a ${formatearPrecio(operacion.precioUnidad)}"
}

fun formatearMes(fecha: Long): String = formatearFechaPatron(fecha, "MMMM yyyy")
