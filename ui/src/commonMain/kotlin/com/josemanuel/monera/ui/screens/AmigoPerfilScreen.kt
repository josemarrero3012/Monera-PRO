package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import com.josemanuel.monera.ui.components.colorPanel
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.amigos.Amigo
import com.josemanuel.monera.data.amigos.EstadisticasAmigo
import com.josemanuel.monera.data.amigos.NivelPrivacidad
import com.josemanuel.monera.ui.components.AvatarDe
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.LocalMarco
import com.josemanuel.monera.ui.components.Marco
import com.josemanuel.monera.ui.components.DonutComposicion
import com.josemanuel.monera.ui.components.Etiqueta
import com.josemanuel.monera.ui.components.LeyendaComposicion
import com.josemanuel.monera.ui.components.colorVisible
import com.josemanuel.monera.ui.components.formatearPorcentaje
import com.josemanuel.monera.ui.components.nombreDia
import com.josemanuel.monera.ui.components.nombreMes
import com.josemanuel.monera.ui.theme.coloresMonera

@Composable
fun AmigoPerfilScreen(
    amigo: Amigo?,
    onVolver: () -> Unit,
    onYSi: () -> Unit,
    onEliminar: () -> Unit
) {
    var confirmar by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = amigo?.nombreCorto ?: "", onVolver = onVolver)
        if (amigo == null) {
            Text(
                "Ya no sois amigos.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
            return
        }
        val e = amigo.estadisticas
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarDe(amigo.perfil, amigo.foto, 64.dp)
                Column(modifier = Modifier.padding(start = 14.dp)) {
                    Text(amigo.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "@${amigo.perfil?.usuario.orEmpty()}" + (amigo.desde?.let { " · amigos desde ${nombreMes(it)}" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when {
                e == null -> Text(
                    "${amigo.nombreCorto} aún no ha compartido nada. Aparecerá aquí cuando abra Monera.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                e.nivel == NivelPrivacidad.PRIVADO -> PerfilPrivado(amigo.nombreCorto)
                else -> {
                    AvisoConfianza(amigo.nombreCorto)
                    val dosColumnas = LocalMarco.current == Marco.PAGINA && e.nivel != NivelPrivacidad.COMPOSICION
                    if (dosColumnas) Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            TarjetaComposicion(e)
                            EstiloYRendimiento(e)
                            if (e.rachaSemanas > 0 || e.semanas.any { it }) TarjetaRacha(e)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            if (e.composicion.isNotEmpty()) BotonYSi(amigo.nombreCorto, onYSi)
                            Tesis(e)
                            Watchlist(e)
                        }
                    } else {
                        TarjetaComposicion(e)
                        if (e.nivel == NivelPrivacidad.COMPOSICION) {
                            Text(
                                "${amigo.nombreCorto} solo comparte la composición de su cartera.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                            )
                        } else {
                            EstiloYRendimiento(e)
                            if (e.rachaSemanas > 0 || e.semanas.any { it }) TarjetaRacha(e)
                            Tesis(e)
                            Watchlist(e)
                        }
                        if (e.composicion.isNotEmpty()) BotonYSi(amigo.nombreCorto, onYSi)
                    }
                }
            }

            TextButton(onClick = { confirmar = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Dejar de ser amigos", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (confirmar && amigo != null) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("¿Dejar de ser amigos?") },
            text = { Text("Dejaréis de ver vuestras estadísticas. Podréis volver a enviaros una solicitud cuando queráis.") },
            confirmButton = { TextButton(onClick = { confirmar = false; onEliminar() }) { Text("Dejar de ser amigos") } },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun PerfilPrivado(nombre: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp, start = 16.dp, end = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(88.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
        }
        Text("$nombre tiene su perfil en privado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(
            "Seguís siendo amigos. Cuando vuelva a abrirlo, verás aquí su composición y sus ideas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AvisoConfianza(nombre: String) {
    Surface(shape = RoundedCornerShape(14.dp), color = coloresMonera.fondoCompra, contentColor = coloresMonera.compra) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                "Son los datos que $nombre apunta en su app. Solo los ves porque sois amigos.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}

@Composable
private fun TarjetaComposicion(e: EstadisticasAmigo) {
    Card(colors = CardDefaults.cardColors(containerColor = colorPanel()), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Composición de la cartera", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (e.composicion.isEmpty()) {
                Text("Ahora mismo no tiene criptos.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DonutComposicion(e.composicion, 120.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${e.composicion.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(if (e.composicion.size == 1) "cripto" else "criptos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(20.dp))
                    LeyendaComposicion(e.composicion, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun EstiloYRendimiento(e: EstadisticasAmigo) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        TarjetaDato("Estilo inversor", Modifier.weight(1f)) {
            Text(e.estilo?.etiqueta ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            e.mesesMedios?.let {
                Text(
                    when (it) { 0 -> "Mantiene sus criptos menos de un mes de media"; 1 -> "Mantiene sus criptos 1 mes de media"; else -> "Mantiene sus criptos $it meses de media" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TarjetaDato("Rendimiento", Modifier.weight(1f)) {
            val r = e.rendimiento
            if (r != null) {
                Text(formatearPorcentaje(r), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (r >= 0) coloresMonera.ganancia else coloresMonera.perdida)
                Text("Desde su primera operación", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("Prefiere no mostrarlo", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TarjetaDato(titulo: String, modifier: Modifier, contenido: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = colorPanel()), shape = RoundedCornerShape(20.dp), modifier = modifier.heightIn(min = 112.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            contenido()
        }
    }
}

@Composable
fun TarjetaRacha(e: EstadisticasAmigo) {
    Card(colors = CardDefaults.cardColors(containerColor = colorPanel()), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Racha de compras periódicas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${e.rachaSemanas} sem.", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                e.semanas.forEach { compro ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .background(
                                if (compro) coloresMonera.botonNaranja else MaterialTheme.colorScheme.surfaceContainerHigh,
                                RoundedCornerShape(5.dp)
                            )
                    )
                }
            }
            // Sin smart cast entre módulos: se copian a locales
            val dia = e.diaHabitual
            val inicio = e.inicioRacha
            val texto = when {
                e.rachaSemanas == 0 -> "Esta racha se ha cortado"
                dia != null && inicio != null -> "Compra cada ${nombreDia(dia)} desde ${nombreMes(inicio)}"
                inicio != null -> "Compra cada semana desde ${nombreMes(inicio)}"
                else -> "Últimas 16 semanas"
            }
            Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Tesis(e: EstadisticasAmigo) {
    if (e.tesis.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Por qué tiene cada cripto", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        e.tesis.entries.sortedByDescending { t -> e.composicion.find { it.cripto == t.key }?.porcentaje ?: 0 }.forEach { (cripto, texto) ->
            val c = Criptomoneda.desdeNombreGuardado(cripto)
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (c != null) LogoCripto(c, 32.dp)
                Text("«$texto»", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Watchlist(e: EstadisticasAmigo) {
    val lista = e.watchlist ?: return
    if (lista.isEmpty()) return
    val recientes = e.novedades.filter { it.tipo == "watchlist" && it.fecha > ahoraMs() - 7L * 24 * 60 * 60 * 1000 }
        .mapNotNull { it.cripto }.toSet()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Está siguiendo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lista.forEach { nombre ->
                val c = Criptomoneda.desdeNombreGuardado(nombre)
                Surface(shape = RoundedCornerShape(17.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(34.dp).padding(horizontal = 12.dp)) {
                        Box(Modifier.size(10.dp).background(colorVisible(c), CircleShape))
                        Text(c?.nombre ?: nombre, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                        if (nombre in recientes) {
                            Etiqueta(
                                "NUEVO",
                                fondo = MaterialTheme.colorScheme.primaryContainer,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonYSi(nombre: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = coloresMonera.botonNaranja,
        contentColor = coloresMonera.sobreBotonNaranja,
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("¿Y si hubiera invertido como $nombre?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Simulación con tu dinero, sin ver el suyo", style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}
