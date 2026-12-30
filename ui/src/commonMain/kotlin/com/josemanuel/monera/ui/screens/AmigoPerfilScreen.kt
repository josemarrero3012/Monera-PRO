package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.components.letraGrande
import com.josemanuel.monera.ui.components.DialogoMonera
import com.josemanuel.monera.ui.components.Medidas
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
import androidx.compose.material3.Card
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
import com.josemanuel.monera.ui.components.DonutComposicion
import com.josemanuel.monera.ui.components.Etiqueta
import com.josemanuel.monera.ui.components.LeyendaComposicion
import com.josemanuel.monera.ui.components.LocalMarco
import com.josemanuel.monera.ui.components.Marco
import com.josemanuel.monera.ui.components.colorBoton
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.colorVisible
import com.josemanuel.monera.ui.components.formatearPorcentaje
import com.josemanuel.monera.ui.components.nombreMes
import com.josemanuel.monera.ui.components.sobreColorBoton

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
                AvatarDe(amigo.perfil, amigo.foto, 64.dp, animado = true)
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
                    "${amigo.nombreCorto} aún no ha compartido nada",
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
                            MesesYRendimiento(e)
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
                                "${amigo.nombreCorto} solo comparte su reparto",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                            )
                        } else {
                            MesesYRendimiento(e)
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
        DialogoMonera(
            titulo = "¿Dejar de ser amigos?",
            texto = "Dejaréis de ver vuestras estadísticas.",
            confirmar = "Dejar de ser amigos",
            onConfirmar = { confirmar = false; onEliminar() },
            onCerrar = { confirmar = false },
            peligroso = true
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
            "Seguís siendo amigos",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AvisoConfianza(nombre: String) {
    Surface(shape = RoundedCornerShape(Medidas.radioPieza), color = colorPanel()) {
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
    Card(colors = CardDefaults.cardColors(containerColor = colorPanel()), shape = RoundedCornerShape(Medidas.radioPanel), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Composición de la cartera", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (e.composicion.isEmpty()) {
                Text("Ahora mismo no tiene criptos.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val grande = letraGrande()
                val rueda: @Composable () -> Unit = {
                    DonutComposicion(e.composicion, if (grande) 180.dp else 120.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${e.composicion.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(if (e.composicion.size == 1) "cripto" else "criptos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (grande) {
                    rueda()
                    LeyendaComposicion(e.composicion, modifier = Modifier.fillMaxWidth())
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    rueda()
                    Spacer(Modifier.width(20.dp))
                    LeyendaComposicion(e.composicion, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MesesYRendimiento(e: EstadisticasAmigo) {
    // Con letra grande, una tarjeta por fila
    val ancho = if (letraGrande()) 1f else 0.48f
    FlowRow(horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        TarjetaDato("Mantiene sus criptos", Modifier.fillMaxWidth(ancho)) {
            Text(
                when (val meses = e.mesesMedios) { null -> "—"; 0 -> "Menos de un mes"; 1 -> "1 mes"; else -> "$meses meses" },
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
            )
            Text("De media", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TarjetaDato("Rendimiento", Modifier.fillMaxWidth(ancho)) {
            val r = e.rendimiento
            if (r != null) {
                Text(formatearPorcentaje(r), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Desde su primera operación", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("Prefiere no mostrarlo", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TarjetaDato(titulo: String, modifier: Modifier, contenido: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = colorPanel()), shape = RoundedCornerShape(Medidas.radioPanel), modifier = modifier.heightIn(min = 112.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            contenido()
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
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(Medidas.radioPanel))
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
                Surface(shape = RoundedCornerShape(Medidas.radioPanel), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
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
        shape = RoundedCornerShape(Medidas.radioPanel),
        color = colorBoton(),
        contentColor = sobreColorBoton(),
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
