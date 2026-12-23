package com.josemanuel.monera.ui.escritorio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DatosAlertas
import com.josemanuel.monera.data.alertas.EstadoAlerta
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.screens.LogoAlerta
import com.josemanuel.monera.ui.screens.detalleAlerta
import com.josemanuel.monera.ui.screens.tituloAlerta
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.coloresMonera

/** Las alertas en ordenador: se activan, se pausan y se borran desde su propia fila. */
@Composable
fun AlertasEscritorio(
    alertas: List<Alerta>,
    datos: DatosAlertas,
    onNueva: () -> Unit,
    onActivar: (id: String, activa: Boolean) -> Unit,
    onEliminar: (Alerta) -> Unit
) {
    val vigentes = alertas.filter { it.estado == EstadoAlerta.ACTIVA || it.estado == EstadoAlerta.PAUSADA }
    val avisadas = alertas.filter { it.estado == EstadoAlerta.DISPARADA || it.estado == EstadoAlerta.AVISADA }
    var borrar by remember { mutableStateOf<Alerta?>(null) }
    val suave = MaterialTheme.colorScheme.onSurfaceVariant

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TituloPagina("Alertas") { BotonCompacto("Nueva alerta", null, onNueva) }
        Column(Modifier.padding(horizontal = MARGEN - SANGRIA_FILA).padding(bottom = 48.dp)) {
            val sangria = Modifier.padding(horizontal = SANGRIA_FILA)
            Text(
                if (alertas.isEmpty()) "Crea una alerta para que Monera te avise de un precio, de tu precio medio, del valor de tu cartera o de un staking."
                else "Los precios se revisan cada 5 minutos, también con Monera cerrada. El aviso llega a tus móviles Android.",
                style = MaterialTheme.typography.bodyLarge, color = suave, modifier = sangria.padding(bottom = 22.dp)
            )
            if (vigentes.isNotEmpty()) TablaAlertas("Vigilando", vigentes, datos, onActivar) { borrar = it }
            if (avisadas.isNotEmpty()) {
                TituloSeccion("Ya avisadas", sangria.padding(top = if (vigentes.isEmpty()) 0.dp else 34.dp))
                TablaAlertas("Alerta", avisadas, datos, onActivar) { borrar = it }
            }
            if (alertas.isNotEmpty()) Text("Precios: Powered by CoinGecko", style = EstilosMonera.sub, color = suave, modifier = sangria.padding(top = 16.dp))
        }
    }
    borrar?.let { alerta ->
        HojaInferior("¿Borrar esta alerta?", onCerrar = { borrar = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text(tituloAlerta(alerta), style = MaterialTheme.typography.bodyLarge, color = suave)
                BotonPrincipal("Borrar alerta", icono = null, onClick = { onEliminar(alerta); borrar = null })
            }
        }
    }
}

@Composable
private fun TablaAlertas(titulo: String, alertas: List<Alerta>, datos: DatosAlertas, onActivar: (String, Boolean) -> Unit, onBorrar: (Alerta) -> Unit) {
    val ocultos = LocalImportesOcultos.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Tabla(
        listOf<Columna<Alerta>>(
            Columna(titulo, valor = { tituloAlerta(it).lowercase() }) { a -> CeldaNombre({ LogoAlerta(a, 34.dp) }, tituloAlerta(a), detalleAlerta(a, datos.valorActual(a), ocultos)) },
            Columna("Activa", 84.dp) { a ->
                Switch(
                    checked = a.vigilando,
                    onCheckedChange = { onActivar(a.id, it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = coloresMonera.botonNaranja, checkedThumbColor = coloresMonera.sobreBotonNaranja),
                    modifier = Modifier.semantics { contentDescription = "Vigilar: ${tituloAlerta(a)}" }
                )
            },
            Columna("", 52.dp) { a ->
                IconButton(onClick = { onBorrar(a) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Borrar: ${tituloAlerta(a)}", tint = suave, modifier = Modifier.size(18.dp))
                }
            }
        ),
        alertas, recordarOrden("")
    )
}
