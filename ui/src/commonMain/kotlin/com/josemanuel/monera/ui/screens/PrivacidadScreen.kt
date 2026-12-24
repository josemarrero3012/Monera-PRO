package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.amigos.ConfigAmigos
import com.josemanuel.monera.data.amigos.EstadisticasCalculadas
import com.josemanuel.monera.data.amigos.NivelPrivacidad
import com.josemanuel.monera.data.color
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.coloresInterruptor
import com.josemanuel.monera.ui.components.formatearPorcentaje
import com.josemanuel.monera.ui.components.parteAnimada
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta

@Composable
fun PrivacidadScreen(
    config: ConfigAmigos,
    estadisticas: EstadisticasCalculadas?,
    onCambio: ((ConfigAmigos) -> ConfigAmigos) -> Unit,
    onVolver: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Privacidad", onVolver = onVolver)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelectorSegmentado(
                opciones = NivelPrivacidad.entries.map { it.corto },
                seleccion = NivelPrivacidad.entries.indexOf(config.nivel),
                onSeleccion = { i -> onCambio { it.copy(nivel = NivelPrivacidad.entries[i]) } }
            )
            AsiTeVen(config, estadisticas)

            if (config.nivel == NivelPrivacidad.VISIBLE) {
                Card(shape = RoundedCornerShape(Medidas.radioPanel), colors = CardDefaults.cardColors(containerColor = colorPanel()), modifier = Modifier.fillMaxWidth()) {
                    Interruptor("Mi rendimiento en %", config.mostrarRendimiento) { v ->
                        onCambio { it.copy(mostrarRendimiento = v) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 14.dp))
                    Interruptor("Las criptos que sigo", config.mostrarWatchlist) { v ->
                        onCambio { it.copy(mostrarWatchlist = v) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 14.dp))
                    Interruptor("Avisar si sigo una nueva", config.avisarWatchlist) { v ->
                        onCambio { it.copy(avisarWatchlist = v) }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Text("Tus tesis", style = EstilosMonera.tituloBloque, modifier = Modifier.padding(top = 8.dp))
                    Text(
                        "Por qué la tienes, en una frase",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val criptos = estadisticas?.composicion.orEmpty().mapNotNull { it.criptomoneda }
                    criptos.forEach { c ->
                        CampoTesis(c, config.tesis[c.name].orEmpty()) { texto ->
                            onCambio { it.copy(tesis = if (texto.isBlank()) it.tesis - c.name else it.tesis + (c.name to texto)) }
                        }
                    }
                }
            }
        }
    }
}

/** Nombre de cada nivel en el selector. */
private val NivelPrivacidad.corto: String
    get() = when (this) {
        NivelPrivacidad.VISIBLE -> "Perfil"
        NivelPrivacidad.COMPOSICION -> "Solo reparto"
        NivelPrivacidad.PRIVADO -> "Nada"
    }

/** Lo que ven tus amigos con lo elegido, tal cual: cambia al tocar el selector o un interruptor. */
@Composable
private fun AsiTeVen(config: ConfigAmigos, estadisticas: EstadisticasCalculadas?) {
    TarjetaDestacada(invertido = true) {
        Text("Así te ven", style = EstilosMonera.antetitulo)
        val partes = if (config.nivel == NivelPrivacidad.PRIVADO) emptyList() else estadisticas?.composicion.orEmpty()
        if (partes.isNotEmpty()) {
            val abre = parteAnimada(1f)
            val tinta = paleta.tinta
            val colores = partes.map { it.criptomoneda?.color ?: tinta }
            Canvas(Modifier.fillMaxWidth().padding(top = 12.dp).height(34.dp)) {
                val hueco = 3.dp.toPx()
                val total = partes.sumOf { it.porcentaje.toDouble() }.takeIf { it > 0 } ?: 1.0
                var x = 0f
                partes.forEachIndexed { i, parte ->
                    val ancho = (parte.porcentaje / total).toFloat() * size.width * abre()
                    if (ancho > hueco) drawRoundRect(colores[i], Offset(x, 0f), Size(ancho - hueco, size.height), CornerRadius(9.dp.toPx()))
                    x += ancho
                }
            }
        }
        Text(asiTeVen(config, estadisticas), style = EstilosMonera.nombre, modifier = Modifier.padding(top = 10.dp))
        Text("Nunca importes ni cantidades", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
    }
}

private fun asiTeVen(config: ConfigAmigos, e: EstadisticasCalculadas?): String {
    val reparto = e?.composicion.orEmpty().joinToString(", ") { "${it.criptomoneda?.nombre ?: it.cripto} ${it.porcentaje} %" }
        .ifEmpty { "sin criptos todavía" }
    return when (config.nivel) {
        NivelPrivacidad.PRIVADO -> "Solo tu nombre y tu @usuario"
        NivelPrivacidad.COMPOSICION -> reparto
        NivelPrivacidad.VISIBLE -> buildList {
            add(reparto)
            e?.estilo?.let { add("estilo ${it.etiqueta}") }
            if ((e?.rachaSemanas ?: 0) > 0) add("racha de ${e?.rachaSemanas} ${if (e?.rachaSemanas == 1) "semana" else "semanas"}")
            if (config.tesis.isNotEmpty()) add("tus tesis")
            if (config.mostrarWatchlist) add("tu watchlist")
            if (config.mostrarRendimiento) e?.rendimiento?.let { add("rendimiento ${formatearPorcentaje(it)}") }
        }.joinToString(" · ")
    }
}

@Composable
private fun Interruptor(titulo: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .toggleable(value = valor, role = Role.Switch, onValueChange = onCambio)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, style = EstilosMonera.nombre)
        }
        Switch(
            checked = valor,
            onCheckedChange = null,
            colors = coloresInterruptor()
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
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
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
