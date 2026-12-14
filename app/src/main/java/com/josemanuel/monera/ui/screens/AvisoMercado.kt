package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.claveHistorico
import com.josemanuel.monera.data.PeriodoGrafica

internal data class RecargaMercado(val revision: Int, val avisoVisible: Boolean, val reintentar: () -> Unit)
internal val LocalRecarga = compositionLocalOf { RecargaMercado(0, false) {} }

@Composable
internal fun AvisoMercado(texto: String, onReintentar: (() -> Unit)?) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 6.dp)
        ) {
            Text(texto, Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
            if (onReintentar != null) {
                TextButton(onClick = onReintentar) { Text("Reintentar") }
            } else {
                CircularProgressIndicator(Modifier.padding(8.dp).size(16.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
internal fun AvisoHistorico(ids: Collection<String>, periodo: PeriodoGrafica, historicos: Map<String, EstadoHistorico>) {
    if (!periodo.necesitaHistorico) return
    val recarga = LocalRecarga.current
    val estados = ids.map { historicos[claveHistorico(it, periodo.dias)] }
    val fecha = estados.filterIsInstance<EstadoHistorico.Listo>().mapNotNull { it.copia }.minOrNull()
    if (fecha == null && EstadoHistorico.Error !in estados) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (fecha != null) {
            Text("Histórico guardado el ${fechaMercado(fecha)}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        }
        if (!recarga.avisoVisible && estados.none { it == null || it == EstadoHistorico.Cargando }) {
            TextButton(onClick = recarga.reintentar) { Text("Reintentar histórico") }
        }
    }
}
