package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.CambioOperacion
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.EstadoSync
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.TipoCambio
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera

/** Texto corto del estado de una operación que aún no está subida (B1). */
fun textoEstadoSync(estado: EstadoSync): String? = when (estado) {
    EstadoSync.CONFIRMADA -> null
    EstadoSync.PENDIENTE -> "Pendiente de subir"
    EstadoSync.RECHAZADA -> "No se ha guardado"
}

@Composable
fun EtiquetaEstadoSync(estado: EstadoSync?, modifier: Modifier = Modifier) {
    val texto = estado?.let(::textoEstadoSync) ?: return
    Text(
        text = texto,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (estado == EstadoSync.RECHAZADA) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** Qué quería hacer el usuario, en una línea: «Compra de 0,002 BTC · 100,00 €». */
@Composable
private fun descripcion(cambio: CambioOperacion): String {
    val op: OperacionEntity = cambio.operacion
    val cripto = buscarCripto(op.nombreCriptomoneda)
    val unidades = privado("${formatearUnidades(op.totalUnidades)} ${cripto?.simbolo ?: op.nombreCriptomoneda}", "")
    val accion = when {
        cambio.tipo == TipoCambio.BORRAR -> "Borrar"
        cambio.anterior != null -> "Cambios en"
        else -> "Nueva"
    }
    val tipo = when {
        op.esSaldoInicial -> "saldo inicial"
        op.esVenta -> "venta"
        else -> "compra"
    }
    val importe = if (op.esSaldoInicial) "" else " · " + privado(formatearEuros(op.importeEuros))
    return "$accion $tipo de $unidades$importe"
}

/**
 * Cambios que el servidor no aceptó. No se pierden: se puede reintentar con lo escrito o descartarlos
 * y quedarse con lo que hay guardado.
 */
@Composable
fun AvisoCambiosRechazados(
    rechazados: List<CambioOperacion>,
    onReintentar: (CambioOperacion) -> Unit,
    onDescartar: (CambioOperacion) -> Unit,
    modifier: Modifier = Modifier
) {
    if (rechazados.isEmpty()) return
    Panel(modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(
            text = if (rechazados.size == 1) "Un cambio no se ha guardado" else "${rechazados.size} cambios no se han guardado",
            style = EstilosMonera.nombre,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 10.dp)
        )
        rechazados.forEachIndexed { i, cambio ->
            if (i > 0) Divisor()
            Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(text = descripcion(cambio), style = EstilosMonera.sub)
                cambio.motivo?.let {
                    Text(text = it, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onReintentar(cambio) }) { Text("Reintentar") }
                    TextButton(onClick = { onDescartar(cambio) }) { Text("Descartar") }
                }
            }
        }
    }
}

/** Resumen de una línea para la portada, que lleva al historial. */
@Composable
fun EnlaceCambiosRechazados(cantidad: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (cantidad == 0) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Text(
            text = if (cantidad == 1) "Un cambio no se ha guardado" else "$cantidad cambios no se han guardado",
            color = MaterialTheme.colorScheme.error,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        EnlaceAccion("Revisar", onClick)
    }
}

/** Mensaje mientras no se sabe qué hay en la cuenta, en lugar de «no tienes operaciones». */
fun textoCarga(carga: EstadoCarga, queSeCarga: String): String? = when (carga) {
    EstadoCarga.CARGANDO -> "Cargando $queSeCarga…"
    EstadoCarga.ERROR -> "No se han podido leer $queSeCarga. Revisa la conexión."
    EstadoCarga.LISTA -> null
}
