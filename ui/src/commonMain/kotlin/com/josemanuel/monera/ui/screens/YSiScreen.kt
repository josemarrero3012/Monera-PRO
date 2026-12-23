package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import com.josemanuel.monera.ui.components.colorPanel
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.amigos.Amigo
import com.josemanuel.monera.data.amigos.NivelPrivacidad
import com.josemanuel.monera.data.amigos.PeriodoSimulacion
import com.josemanuel.monera.data.amigos.ResultadoSimulacion
import com.josemanuel.monera.data.amigos.simular
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.AvatarDe
import com.josemanuel.monera.ui.components.BarraComposicion
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.formatearPorcentaje
import com.josemanuel.monera.ui.theme.coloresMonera

private fun euros(valor: Double): String = formatearNumero(valor, 0) + " €"

@Composable
fun YSiScreen(
    amigos: List<Amigo>,
    amigoInicial: String?,
    operaciones: List<OperacionEntity>,
    monedas: List<MonedaMercado>,
    precioEnFecha: suspend (String, Long) -> Double?,
    onVolver: () -> Unit
) {
    val disponibles = amigos.filter { it.estadisticas?.nivel != NivelPrivacidad.PRIVADO && it.estadisticas?.composicion?.isNotEmpty() == true }
    var elegido by rememberSaveable { mutableStateOf(amigoInicial) }
    var periodo by rememberSaveable { mutableStateOf(PeriodoSimulacion.SEIS_MESES) }
    val amigo = disponibles.find { it.uid == elegido } ?: disponibles.firstOrNull()
    var resultado by remember { mutableStateOf<ResultadoSimulacion?>(null) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(amigo?.uid, amigo?.estadisticas?.composicion, periodo, monedas.isNotEmpty()) {
        if (amigo == null || monedas.isEmpty()) return@LaunchedEffect
        cargando = true; error = false
        resultado = runCatching {
            simular(operaciones, monedas, amigo.estadisticas!!.composicion, periodo, precioEnFecha, ahoraMs())
        }.getOrNull()
        error = resultado == null
        cargando = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "¿Y si…?", onVolver = onVolver)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (amigo == null) {
                Text(
                    "Necesitas algún amigo que comparta la composición de su cartera para probar esto.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Invertir como", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    disponibles.forEach { a ->
                        val sel = a.uid == amigo.uid
                        Surface(
                            onClick = { elegido = a.uid },
                            shape = RoundedCornerShape(22.dp),
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            border = BorderStroke(2.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(44.dp).padding(start = 4.dp, end = 14.dp)) {
                                AvatarDe(a.perfil, a.foto, 32.dp)
                                Text(a.nombreCorto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Desde hace", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SelectorSegmentado(
                    opciones = PeriodoSimulacion.entries.map { it.etiqueta },
                    seleccion = periodo.ordinal,
                    onSeleccion = { periodo = PeriodoSimulacion.entries[it] }
                )
            }

            val composicion = amigo.estadisticas!!.composicion
            Card(colors = CardDefaults.cardColors(containerColor = colorPanel()), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    val r = resultado
                    when {
                        cargando || (r == null && !error) -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        r == null -> Text(
                            "No hemos podido conseguir los precios de entonces. Prueba de nuevo en un rato.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        else -> {
                            Text(
                                "Si hace ${periodo.hace} hubieras repartido ${if (r.sinCartera) "" else "tus "}${euros(r.base)} como ${amigo.nombreCorto} reparte su cartera, hoy tendrías",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text(euros(r.conAmigo), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                                Text(
                                    if (r.diferencia >= 0) "${euros(r.diferencia)} más que ${if (r.sinCartera) "sin invertirlos" else "con tu reparto"}" else "${euros(-r.diferencia)} menos que ${if (r.sinCartera) "sin invertirlos" else "con tu reparto"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (r.diferencia >= 0) coloresMonera.ganancia else coloresMonera.perdida
                                )
                            }
                            val maximo = maxOf(kotlin.math.abs(r.porcentajeAmigo), kotlin.math.abs(r.porcentajeTuyo), 1.0)
                            BarraComparacion("Con el reparto de ${amigo.nombreCorto}", r.porcentajeAmigo, maximo, coloresMonera.botonNaranja)
                            BarraComparacion(when { r.sinCartera -> "Sin invertirlos"; r.repartoDeEntonces -> "Con tu reparto de entonces"; else -> "Con tu reparto de hoy" }, r.porcentajeTuyo, maximo, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("REPARTO DE ${amigo.nombreCorto.uppercase()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    BarraComposicion(composicion)
                    Text(
                        composicion.joinToString(" · ") { "${it.criptomoneda?.nombre ?: it.cripto} ${it.porcentaje} %" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                "Usamos solo los porcentajes de ${amigo.nombreCorto} y tu propio dinero: tú no ves cuánto tiene y ${amigo.nombreCorto} no ve esta simulación. Es un juego para comparar ideas, no un consejo de inversión.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BarraComparacion(titulo: String, porcentaje: Double, maximo: Double, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row {
            Text(titulo, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(formatearPorcentaje(porcentaje), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().height(12.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(6.dp))) {
            Box(
                Modifier
                    .fillMaxWidth((kotlin.math.abs(porcentaje) / maximo).toFloat().coerceIn(0.02f, 1f))
                    .height(12.dp)
                    .background(color, RoundedCornerShape(6.dp))
            )
        }
    }
}
