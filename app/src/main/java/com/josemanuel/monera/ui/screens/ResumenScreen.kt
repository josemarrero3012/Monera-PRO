package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.amigos.Amigo
import com.josemanuel.monera.data.amigos.ResumenSemanal
import com.josemanuel.monera.ui.components.AvatarDe
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.Etiqueta
import com.josemanuel.monera.ui.components.formatearPorcentaje
import com.josemanuel.monera.ui.theme.coloresMonera
import java.util.Locale
import kotlin.math.abs

@Composable
fun ResumenScreen(
    guardados: List<ResumenSemanal>,
    amigos: List<Amigo>,
    generar: suspend () -> ResumenSemanal,
    onVerNovedades: () -> Unit,
    onVolver: () -> Unit
) {
    var lista by remember { mutableStateOf(guardados) }
    var indice by remember { mutableIntStateOf(guardados.lastIndex) }
    var cargando by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        val actual = runCatching { generar() }.getOrNull()
        if (actual != null) {
            lista = (lista.filter { it.semana != actual.semana } + actual).sortedBy { it.semana }
            indice = lista.lastIndex
        }
        cargando = false
    }
    val resumen = lista.getOrNull(indice)

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Resumen semanal", onVolver = onVolver)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (resumen == null) {
                Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                    if (cargando) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text("Escribiendo tu resumen…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else Text("No se ha podido preparar el resumen.", style = MaterialTheme.typography.bodyMedium)
                }
                return@Column
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                FilledTonalIconButton(onClick = { indice-- }, enabled = indice > 0) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Semana anterior")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(resumen.etiqueta, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Etiqueta(
                        if (resumen.porIA) "Escrito por IA" else "Resumen automático",
                        fondo = MaterialTheme.colorScheme.primaryContainer,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                FilledTonalIconButton(onClick = { indice++ }, enabled = indice < lista.lastIndex) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Semana siguiente")
                }
            }

            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TU SEMANA", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    resumen.cambioPorcentaje?.let { pct ->
                        val euros = resumen.cambioEuros?.let {
                            " · " + (if (it >= 0) "+" else "−") + String.format(Locale.forLanguageTag("es-ES"), "%,.0f €", abs(it))
                        }.orEmpty()
                        Text(
                            formatearPorcentaje(pct) + euros,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (pct >= 0) coloresMonera.ganancia else coloresMonera.perdida
                        )
                    }
                    Text(resumen.tuSemana, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (resumen.amigos.isNotEmpty()) {
                Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("TUS AMIGOS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        resumen.amigos.forEach { linea ->
                            val amigo = amigos.find { it.uid == linea.uid }
                            Row(verticalAlignment = Alignment.Top) {
                                if (amigo != null) AvatarDe(amigo.perfil, amigo.foto, 28.dp)
                                else Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp).padding(4.dp))
                                Text(linea.texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("UNA PREGUNTA PARA TI", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(resumen.pregunta, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
            }

            OutlinedButton(
                onClick = onVerNovedades,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) { Text("Ver novedades de amigos", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface) }

            Text(
                if (resumen.porIA) "Se genera cada semana con tus operaciones y lo que tus amigos comparten contigo. La IA puede equivocarse: revisa los datos antes de decidir nada."
                else "Este resumen se ha escrito automáticamente porque la IA no estaba disponible. Vuelve a abrirlo más tarde para que lo redacte la IA.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
