package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.coloresInterruptor
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.DialogoMonera
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    TituloBloque("Datos de mercado")
    Panel {
        Column(Modifier.padding(vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Usar datos móviles y redes de uso medido", Modifier.weight(1f).padding(end = 12.dp), style = EstilosMonera.nombre)
                Switch(checked = permitirMovil, onCheckedChange = onMovil, colors = coloresInterruptor())
            }
            Divisor(Modifier.padding(vertical = 12.dp))
            uso?.let {
                val tamano = android.text.format.Formatter.formatFileSize(contexto, it.bytes)
                Text("Precios y gráficas · $tamano", style = EstilosMonera.nombre)
                Text(it.actualizado?.let { fecha -> "Últimos precios del ${fechaMercado(fecha)}" }
                    ?: "Sin cotizaciones guardadas", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (it.bytes > 0) EnlaceAccion("Borrar caché", { confirmar = true })
            }
            if (error) Text("No se pudo borrar la caché", color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmar) DialogoMonera(
        titulo = "¿Borrar la caché de mercado?",
        texto = "Se borrarán las copias del dispositivo. Tu cartera y tus operaciones se conservarán. Los precios volverán a guardarse al actualizarse.",
        confirmar = "Borrar",
        onConfirmar = {
            confirmar = false
            scope.launch {
                error = false
                try { cache.limpiar() }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { error = true }
            }
        },
        onCerrar = { confirmar = false }
    )
}

