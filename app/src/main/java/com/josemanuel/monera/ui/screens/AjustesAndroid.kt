package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.josemanuel.monera.data.remote.CacheMercado
import kotlinx.coroutines.launch

// AjustesScreen es común (:ui); esto usa la caché de mercado de Android (Room), que el iPhone no tiene.

/** Datos de mercado guardados en el móvil: uso de datos móviles, tamaño y borrar la caché. */
@Composable
fun AlmacenamientoMercado(cache: CacheMercado, permitirMovil: Boolean, onMovil: (Boolean) -> Unit) {
    val uso by remember(cache) { cache.dao.uso() }.collectAsStateWithLifecycle(initialValue = null)
    val contexto = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmar by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    Text("Datos de mercado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp))
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Usar datos móviles y redes de uso medido", Modifier.weight(1f))
                Switch(checked = permitirMovil, onCheckedChange = onMovil)
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            uso?.let {
                val tamano = android.text.format.Formatter.formatFileSize(contexto, it.bytes)
                Text("Precios y gráficas · $tamano")
                Text(it.actualizado?.let { fecha -> "Últimos precios del ${fechaMercado(fecha)}" }
                    ?: "Sin cotizaciones guardadas", style = MaterialTheme.typography.bodySmall)
                TextButton(enabled = it.bytes > 0, onClick = { confirmar = true }) { Text("Borrar caché") }
            }
            if (error) Text("No se pudo borrar la caché", color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmar) AlertDialog(
        onDismissRequest = { confirmar = false },
        title = { Text("¿Borrar la caché de mercado?") },
        text = { Text("Se borrarán las copias del dispositivo. Tu cartera y tus operaciones se conservarán. Los precios volverán a guardarse al actualizarse.") },
        confirmButton = {
            TextButton(onClick = {
                confirmar = false
                scope.launch {
                    error = false
                    try { cache.limpiar() }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (_: Exception) { error = true }
                }
            }) { Text("Borrar") }
        },
        dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } }
    )
}

