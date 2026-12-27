package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.theme.EstilosMonera

/** Los que caben sin tapar la Cartera; el resto se cuenta y se ve en Mis alertas. */
private const val MAXIMO = 3

/**
 * Lo que han avisado tus alertas desde la última vez que las miraste, arriba de la Cartera. Es el único aviso en iPhone
 * y en la web, y en Android cubre a quien tiene las notificaciones apagadas. [abiertaDesde] es cuándo se abrió Monera.
 */
@Composable
fun AlertasSinVer(avisos: List<Alerta>, abiertaDesde: Long, onVer: () -> Unit, onCerrar: () -> Unit, modifier: Modifier = Modifier) {
    if (avisos.isEmpty()) return
    val ahora = ahoraMs()
    Panel(modifier.clickable(onClickLabel = "Ver mis alertas", onClick = onVer)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Text(
                if (avisos.all { (it.ultimoAviso ?: 0) < abiertaDesde }) "Mientras no estabas" else "Han avisado tus alertas",
                style = EstilosMonera.nombre, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCerrar, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar los avisos", modifier = Modifier.size(18.dp))
            }
        }
        avisos.take(MAXIMO).forEach { alerta ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                LogoAlerta(alerta, 34.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(tituloAlerta(alerta), style = MaterialTheme.typography.bodyMedium)
                    alerta.ultimoAviso?.let {
                        Text(cuandoFue(it, ahora).replaceFirstChar(Char::uppercase), style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        EnlaceAccion(if (avisos.size > MAXIMO) "Ver las ${avisos.size} en Mis alertas" else "Ver mis alertas", onVer)
    }
}
