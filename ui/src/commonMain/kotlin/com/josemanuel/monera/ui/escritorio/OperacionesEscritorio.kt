package com.josemanuel.monera.ui.escritorio

import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.hayStakingDeFuera
import com.josemanuel.monera.data.loPuesto
import com.josemanuel.monera.data.LoPuesto
import com.josemanuel.monera.ui.screens.notasDeLoPuesto
import androidx.compose.foundation.layout.FlowRow
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.screens.verboPuesto
import com.josemanuel.monera.ui.screens.partesDeLoPuesto
import com.josemanuel.monera.ui.screens.importeTotal
import com.josemanuel.monera.ui.screens.contiene
import com.josemanuel.monera.ui.components.CampoBuscar
import com.josemanuel.monera.ui.components.Opciones
import com.josemanuel.monera.ui.components.IconosMonera
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.formatearDia
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.screens.BarraReparto
import com.josemanuel.monera.ui.screens.EtiquetaTipo
import com.josemanuel.monera.ui.screens.buscarCripto
import com.josemanuel.monera.ui.screens.formatearCantidad
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearPrecio
import com.josemanuel.monera.ui.screens.layoutSangria
import com.josemanuel.monera.ui.screens.textoCarga

/** Todas las operaciones en una tabla, con las cuentas de lo que has puesto arriba. */
@Composable
fun OperacionesEscritorio(
    operaciones: List<OperacionEntity>,
    carga: EstadoCarga,
    criptoInicial: Criptomoneda?,
    onOperacion: (String) -> Unit,
    onNueva: () -> Unit,
    onExportar: () -> Unit,
    stakings: List<Staking> = emptyList(),
    /** Lo que valía una cripto en un momento, para lo que ya se tenía sin precio. */
    precioEn: (idCoinGecko: String, instante: Long) -> Double? = { _, _ -> null }
) {
    var filtro by rememberSaveable { mutableIntStateOf(0) }
    var cripto by rememberSaveable { mutableStateOf(criptoInicial) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    val orden = recordarOrden("Fecha")
    val columnas = columnasOperaciones(conActivo = true)
    val deCripto = remember(operaciones, cripto, busqueda) {
        operaciones.filter { (cripto == null || buscarCripto(it.nombreCriptomoneda) == cripto) && it.contiene(busqueda) }
    }
    val filas = when (filtro) {
        1 -> deCripto.filter { !it.esVenta && !it.esSaldoInicial }
        2 -> deCripto.filter { it.esVenta }
        3 -> deCripto.filter { it.esSaldoInicial }
        else -> deCripto
    }
    PaginaEscritorio("Operaciones") { ancho ->
        if (operaciones.isEmpty()) {
            item(key = "vacio") {
                Column(Modifier.padding(horizontal = MARGEN), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TextoVacio(textoCarga(carga, "tus operaciones") ?: "Aún no hay operaciones.")
                    if (carga == EstadoCarga.LISTA) BotonCompacto("Registrar una compra", null, onNueva)
                }
            }
            return@PaginaEscritorio
        }
        item(key = "cuentas") { 
            Cuentas(
                deCripto,
                loPuesto(operaciones, stakings, precioEn) { op -> (cripto == null || buscarCripto(op.nombreCriptomoneda) == cripto) && op.contiene(busqueda) },
                cripto == null && busqueda.isBlank() && hayStakingDeFuera(stakings),
                Modifier.padding(horizontal = MARGEN)
            )
        }
        item(key = "filtros") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(start = MARGEN, end = MARGEN, top = 30.dp, bottom = 14.dp)
            ) {
                Opciones(listOf("Todas", "Compras", "Ventas") + if (operaciones.any { it.esSaldoInicial }) listOf("Saldos iniciales") else emptyList(), filtro, { filtro = it })
                ElegirCripto(operaciones, cripto) { cripto = it }
                CampoBuscar(busqueda, { busqueda = it }, "Criptomoneda o nota", Modifier.weight(1f))
                BotonSuave("Exportar", IconosMonera.Descargar, onExportar)
            }
        }
        if (filas.isEmpty()) item(key = "nada") { TextoVacio(if (busqueda.isBlank()) "No hay operaciones con este filtro." else "No hay operaciones con «${busqueda.trim()}».", Modifier.padding(horizontal = MARGEN)) }
        else tabla("operaciones", ancho, columnas, filas, orden, id = { it.id }) { onOperacion(it.id) }
    }
}

/** Lo que has puesto, igual que en Cartera, de dónde sale, y en qué criptos se fue lo comprado. */
@Composable
private fun Cuentas(operaciones: List<OperacionEntity>, puesto: LoPuesto, stakingDeFuera: Boolean, modifier: Modifier) {
    Column(modifier) {
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CifraResumen(verboPuesto(puesto.total, total = true), privado(formatearEuros(kotlin.math.abs(puesto.total))), grande = true)
            partesDeLoPuesto(puesto).forEach { (nombre, importe) -> CifraResumen(nombre, privado(importe)) }
            if (puesto.comisiones > 0) CifraResumen("Comisiones incluidas", privado(formatearEuros(puesto.comisiones)))
        }
        notasDeLoPuesto(puesto, stakingDeFuera).forEach { Text(it, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)) }
        val compras = operaciones.filter { !it.esVenta && !it.esSaldoInicial }
        if (compras.map { it.nombreCriptomoneda }.distinct().size > 1) {
            Column(Modifier.padding(top = 18.dp).widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reparto de compras", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BarraReparto(compras)
            }
        }
    }
}

@Composable
private fun ElegirCripto(operaciones: List<OperacionEntity>, elegida: Criptomoneda?, onElegir: (Criptomoneda?) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val presentes = remember(operaciones) { operaciones.mapNotNull { buscarCripto(it.nombreCriptomoneda) }.distinct().sortedBy { it.nombre } }
    Box {
        BotonSuave(elegida?.nombre ?: "Todas las criptos", Icons.Default.KeyboardArrowDown, { abierto = true })
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, containerColor = colorPanel()) {
            DropdownMenuItem(text = { Text("Todas las criptos") }, onClick = { onElegir(null); abierto = false })
            presentes.forEach { c ->
                DropdownMenuItem(text = { Text(c.nombre) }, leadingIcon = { LogoActivo(c, 24.dp) }, onClick = { onElegir(c); abierto = false })
            }
        }
    }
}

/** Tabla corta de operaciones para el detalle de una cripto. */
@Composable
internal fun TablaOperaciones(operaciones: List<OperacionEntity>, conActivo: Boolean, onOperacion: (String) -> Unit) {
    Tabla(columnasOperaciones(conActivo), operaciones, recordarOrden("Fecha"), Modifier.layoutSangria(SANGRIA_FILA), onFila = { onOperacion(it.id) })
}

@Composable
private fun columnasOperaciones(conActivo: Boolean): List<Columna<OperacionEntity>> {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    return buildList {
        if (conActivo) add(Columna("Criptomoneda", valor = { (buscarCripto(it.nombreCriptomoneda)?.nombre ?: it.nombreCriptomoneda).lowercase() }) { op ->
            val c = buscarCripto(op.nombreCriptomoneda)
            CeldaActivo(c, c?.nombre ?: op.nombreCriptomoneda, op.nota)
        })
        add(Columna("Tipo", 116.dp, izquierda = true, valor = { if (it.esVenta) 2 else if (it.esSaldoInicial) 1 else 0 }) { EtiquetaTipo(it.esVenta, it.esSaldoInicial) })
        add(Columna("Fecha", if (conActivo) 124.dp else null, izquierda = true, valor = { if (it.sinFecha()) null else it.fecha }) { op ->
            Text(if (op.sinFecha()) "Sin fecha" else formatearDia(op.fecha), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
        })
        add(Columna("Cantidad", 168.dp, valor = { it.totalUnidades }) { op ->
            Cifra(privado("${formatearCantidad(op.totalUnidades)} ${buscarCripto(op.nombreCriptomoneda)?.simbolo.orEmpty()}", ""))
        })
        add(Columna("Precio", 124.dp, desde = if (conActivo) 800.dp else 640.dp, valor = { it.precioUnidad }) { Cifra(if (it.precioUnidad > 0) formatearPrecio(it.precioUnidad) else "—", suave) })
        add(Columna("Comisión", 100.dp, desde = 860.dp, valor = { it.comisionEuros }) { Cifra(if (it.comisionEuros > 0) privado(formatearEuros(it.comisionEuros)) else "—", suave) })
        add(Columna("Importe", 130.dp, valor = { it.importeTotal() }) { op ->
            Cifra(if (op.esSaldoInicial && op.importeEuros <= 0) "—" else privado(formatearEuros(op.importeTotal())))
        })
    }
}
