package com.josemanuel.monera.ui.escritorio

import com.josemanuel.monera.ui.components.IconosMonera
import androidx.compose.foundation.layout.Spacer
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
import com.josemanuel.monera.data.MotorFinanciero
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
import com.josemanuel.monera.ui.theme.coloresMonera

/** Todas las operaciones en una tabla, con las cuentas de lo que has puesto arriba. */
@Composable
fun OperacionesEscritorio(
    operaciones: List<OperacionEntity>,
    carga: EstadoCarga,
    criptoInicial: Criptomoneda?,
    onOperacion: (String) -> Unit,
    onNueva: () -> Unit,
    onExportar: () -> Unit
) {
    var filtro by rememberSaveable { mutableIntStateOf(0) }
    var cripto by rememberSaveable { mutableStateOf(criptoInicial) }
    val orden = recordarOrden("Fecha")
    val columnas = columnasOperaciones(conActivo = true)
    val deCripto = remember(operaciones, cripto) { if (cripto == null) operaciones else operaciones.filter { buscarCripto(it.nombreCriptomoneda) == cripto } }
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
                    TextoVacio(textoCarga(carga, "tus operaciones") ?: "Aún no has apuntado ninguna operación. Cada compra y cada venta que apuntes aparecerá aquí.")
                    if (carga == EstadoCarga.LISTA) BotonCompacto("Nueva operación", null, onNueva)
                }
            }
            return@PaginaEscritorio
        }
        item(key = "cuentas") { Cuentas(deCripto, Modifier.padding(horizontal = MARGEN)) }
        item(key = "filtros") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(start = MARGEN, end = MARGEN, top = 30.dp, bottom = 14.dp)
            ) {
                Opciones(listOf("Todas", "Compras", "Ventas") + if (operaciones.any { it.esSaldoInicial }) listOf("Saldos iniciales") else emptyList(), filtro, { filtro = it })
                ElegirCripto(operaciones, cripto) { cripto = it }
                Spacer(Modifier.weight(1f))
                BotonSuave("Exportar a CSV", IconosMonera.Descargar, onExportar)
            }
        }
        if (filas.isEmpty()) item(key = "nada") { TextoVacio("No hay operaciones con este filtro.", Modifier.padding(horizontal = MARGEN)) }
        else tabla("operaciones", ancho, columnas, filas, orden, id = { it.id }) { onOperacion(it.id) }
    }
}

/** Neto invertido, lo que entró y lo que salió, y en qué criptos se fue lo comprado. */
@Composable
private fun Cuentas(operaciones: List<OperacionEntity>, modifier: Modifier) {
    val balance = MotorFinanciero.balance(operaciones)
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            CifraResumen("Neto invertido", privado(formatearEuros(balance.inversionNeta)), grande = true)
            CifraResumen("Compras", privado(formatearEuros(balance.aportado)))
            CifraResumen("Ventas", privado(formatearEuros(balance.recuperado)))
            CifraResumen("Comisiones", privado(formatearEuros(balance.comisiones)))
        }
        val compras = operaciones.filter { !it.esVenta && !it.esSaldoInicial }
        if (compras.map { it.nombreCriptomoneda }.distinct().size > 1) {
            Column(Modifier.padding(top = 18.dp).widthIn(max = 720.dp)) { BarraReparto(compras) }
        }
    }
}

@Composable
private fun ElegirCripto(operaciones: List<OperacionEntity>, elegida: Criptomoneda?, onElegir: (Criptomoneda?) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val presentes = remember(operaciones) { operaciones.mapNotNull { buscarCripto(it.nombreCriptomoneda) }.distinct().sortedBy { it.nombre } }
    Box {
        BotonSuave(elegida?.nombre ?: "Todas las criptos", Icons.Default.KeyboardArrowDown, { abierto = true }, iconoAlFinal = true)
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
    Tabla(columnasOperaciones(conActivo), operaciones, recordarOrden("Fecha"), Modifier.layoutSangria(SANGRIA_FILA)) { onOperacion(it.id) }
}

@Composable
private fun columnasOperaciones(conActivo: Boolean): List<Columna<OperacionEntity>> {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val venta = coloresMonera.venta
    return buildList {
        if (conActivo) add(Columna("Activo", valor = { (buscarCripto(it.nombreCriptomoneda)?.nombre ?: it.nombreCriptomoneda).lowercase() }) { op ->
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
        add(Columna("Importe", 130.dp, valor = { if (it.esSaldoInicial) null else it.importeNeto }) { op ->
            // El saldo inicial no mueve dinero
            if (op.esSaldoInicial) Cifra("—", suave)
            else Cifra(privado((if (op.esVenta) "+" else "−") + formatearEuros(op.importeNeto)), if (op.esVenta) venta else MaterialTheme.colorScheme.onSurface)
        })
    }
}
