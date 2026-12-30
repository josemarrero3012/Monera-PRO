package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.Medidas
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

data class RecargaMercado(val revision: Int, val avisoVisible: Boolean, val reintentar: () -> Unit)
val LocalRecarga = compositionLocalOf { RecargaMercado(0, false) {} }

@Composable
fun AvisoMercado(texto: String, onReintentar: (() -> Unit)?) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(Medidas.radioPieza),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 6.dp)
        ) {
            Text(texto, Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
            if (onReintentar != null) {
                EnlaceAccion("Reintentar", onReintentar)
            } else {
                CircularProgressIndicator(Modifier.padding(8.dp).size(16.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
fun AvisoHistorico(ids: Collection<String>, dias: Int?, historicos: Map<String, EstadoHistorico>) {
    if (dias == null) return
    val recarga = LocalRecarga.current
    val estados = ids.map { historicos[claveHistorico(it, dias)] }
    val fecha = estados.filterIsInstance<EstadoHistorico.Listo>().mapNotNull { it.copia }.minOrNull()
    if (fecha == null && EstadoHistorico.Error !in estados) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (fecha != null) {
            Text("Histórico guardado el ${fechaMercado(fecha)}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        }
        if (!recarga.avisoVisible && estados.none { it == null || it == EstadoHistorico.Cargando }) {
            EnlaceAccion("Volver a cargar la gráfica", recarga.reintentar)
        }
    }
}

/** Lo que se dice en el sitio de una gráfica que no se puede dibujar. */
@Composable
fun textoSinGrafica(error: Boolean): String = when {
    LocalRecarga.current.avisoVisible -> "La gráfica aparecerá cuando haya conexión"
    error -> "Histórico no disponible ahora"
    else -> "Sin datos para este periodo"
}
