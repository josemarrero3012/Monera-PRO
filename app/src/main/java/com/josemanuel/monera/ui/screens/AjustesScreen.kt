package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.josemanuel.monera.data.remote.CacheMercado
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.theme.TemaMonera
import com.josemanuel.monera.ui.theme.fondoAurora
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon

@Composable
fun AjustesScreen(
    cache: CacheMercado,
    permitirMovil: Boolean,
    onMovil: (Boolean) -> Unit,
    modoOscuro: Boolean,
    onModoOscuroChange: (Boolean) -> Unit,
    tema: TemaMonera,
    onTemaClick: () -> Unit,
    onVolver: () -> Unit,
    /** Redactar el resumen semanal con IA: null sin sesión. */
    resumenConIA: Boolean? = null,
    onResumenConIA: (Boolean) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Ajustes", onVolver = onVolver)

        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = "Personalización",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Card(shape = RoundedCornerShape(20.dp), onClick = onTemaClick, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 32.dp)
                            .fondoAurora(tema, RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(text = "Tema", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${tema.nombre} · ${tema.descripcion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (modoOscuro) {
                Text(
                    text = "Los temas se ven en modo claro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Apariencia",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
            ) {
                OpcionApariencia(texto = "Modo claro", seleccionada = !modoOscuro) { onModoOscuroChange(false) }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                OpcionApariencia(texto = "Modo oscuro", seleccionada = modoOscuro) { onModoOscuroChange(true) }
            }
            if (resumenConIA != null) ResumenIA(resumenConIA, onResumenConIA)
            Almacenamiento(cache, permitirMovil, onMovil)
        }
    }
}

internal fun fechaMercado(fecha: Long): String =
    java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(fecha))

@Composable
private fun ResumenIA(activada: Boolean, onCambio: (Boolean) -> Unit) {
    Text("Resumen semanal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp))
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Redactarlo con IA (Gemini)", Modifier.weight(1f))
                Switch(checked = activada, onCheckedChange = onCambio)
            }
            Text(
                if (activada) "Se envían a Google tus porcentajes, el reparto de tu cartera, tu estilo, tu racha, tu experiencia y tu objetivo. " +
                    "No se envían importes en euros, ni los nombres de tus amigos ni sus tesis."
                else "Desactivado: el resumen se escribe en tu móvil y no sale ningún dato.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun Almacenamiento(cache: CacheMercado, permitirMovil: Boolean, onMovil: (Boolean) -> Unit) {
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

@Composable
private fun OpcionApariencia(texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = seleccionada, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text = texto, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        RadioButton(selected = seleccionada, onClick = null)
    }
}
