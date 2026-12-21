package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.amigos.ConfigAmigos
import com.josemanuel.monera.data.amigos.EstadisticasCalculadas
import com.josemanuel.monera.data.amigos.NivelPrivacidad
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.formatearPorcentaje
import com.josemanuel.monera.ui.theme.coloresMonera

@Composable
fun PrivacidadScreen(
    config: ConfigAmigos,
    estadisticas: EstadisticasCalculadas?,
    onCambio: ((ConfigAmigos) -> ConfigAmigos) -> Unit,
    onVolver: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Privacidad entre amigos", onVolver = onVolver)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Tus amigos nunca ven importes en euros ni cantidades. Elige qué más pueden ver.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            NivelPrivacidad.entries.forEach { nivel ->
                val sel = config.nivel == nivel
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent,
                    border = BorderStroke(2.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().selectable(selected = sel, role = Role.RadioButton) {
                        onCambio { it.copy(nivel = nivel) }
                    }
                ) {
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 12.dp)) {
                        RadioButton(selected = sel, onClick = null, modifier = Modifier.padding(12.dp).size(20.dp))
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text(nivel.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(nivel.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (config.nivel == NivelPrivacidad.VISIBLE) {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Interruptor("Mostrar mi rendimiento en %", "Solo el porcentaje, nunca euros. Apagado por defecto.", config.mostrarRendimiento) { v ->
                        onCambio { it.copy(mostrarRendimiento = v) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 14.dp))
                    Interruptor("Mostrar mi watchlist", "Las criptos que sigues sin tenerlas. Síguelas con la estrella en su detalle.", config.mostrarWatchlist) { v ->
                        onCambio { it.copy(mostrarWatchlist = v) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 14.dp))
                    Interruptor("Avisar cuando sigo una cripto nueva", "Aparece en Novedades de tus amigos.", config.avisarWatchlist) { v ->
                        onCambio { it.copy(avisarWatchlist = v) }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Text("Tus tesis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Una frase por cripto: por qué la tienes. La leen tus amigos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val criptos = estadisticas?.composicion.orEmpty().mapNotNull { it.criptomoneda }
                    if (criptos.isEmpty()) {
                        Text("Cuando tengas criptos podrás escribir aquí por qué las tienes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    criptos.forEach { c ->
                        CampoTesis(c, config.tesis[c.name].orEmpty()) { texto ->
                            onCambio { it.copy(tesis = if (texto.isBlank()) it.tesis - c.name else it.tesis + (c.name to texto)) }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ASÍ TE VEN TUS AMIGOS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(asiTeVen(config, estadisticas), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private fun asiTeVen(config: ConfigAmigos, e: EstadisticasCalculadas?): String {
    val reparto = e?.composicion.orEmpty().joinToString(", ") { "${it.criptomoneda?.nombre ?: it.cripto} ${it.porcentaje} %" }
        .ifEmpty { "sin criptos todavía" }
    return when (config.nivel) {
        NivelPrivacidad.PRIVADO -> "Tu nombre y tu @usuario. Nada de tu cartera."
        NivelPrivacidad.COMPOSICION -> "$reparto. Nada más."
        NivelPrivacidad.VISIBLE -> buildList {
            add(reparto)
            e?.estilo?.let { add("estilo ${it.etiqueta}") }
            if ((e?.rachaSemanas ?: 0) > 0) add("racha de ${e?.rachaSemanas} ${if (e?.rachaSemanas == 1) "semana" else "semanas"}")
            if (config.tesis.isNotEmpty()) add("tus tesis")
            if (config.mostrarWatchlist) add("tu watchlist")
            if (config.mostrarRendimiento) e?.rendimiento?.let { add("rendimiento ${formatearPorcentaje(it)}") }
        }.joinToString(" · ") + "."
    }
}

@Composable
private fun Interruptor(titulo: String, descripcion: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = valor, role = Role.Switch, onValueChange = onCambio)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = valor,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = coloresMonera.botonNaranja, checkedThumbColor = coloresMonera.sobreBotonNaranja)
        )
    }
}

@Composable
private fun CampoTesis(cripto: Criptomoneda, guardada: String, onGuardar: (String) -> Unit) {
    var texto by remember(guardada) { mutableStateOf(guardada) }
    val foco = LocalFocusManager.current
    val guardar = { if (texto.trim() != guardada) onGuardar(texto.trim()) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (guardada.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .padding(start = 14.dp)
    ) {
        LogoCripto(cripto, 32.dp)
        TextField(
            value = texto,
            onValueChange = { if (it.length <= 90) texto = it },
            placeholder = { Text("Tengo ${cripto.simbolo} porque…") },
            label = { Text("Tesis de ${cripto.nombre}") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { guardar(); foco.clearFocus() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier.weight(1f).onFocusChanged { if (!it.isFocused) guardar() }
        )
    }
}
