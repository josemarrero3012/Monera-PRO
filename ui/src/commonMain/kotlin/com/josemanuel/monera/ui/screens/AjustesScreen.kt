package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.IconoTema
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.coloresInterruptor
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.TemaMonera
import com.josemanuel.monera.ui.theme.paleta

@Composable
fun AjustesScreen(
    modoOscuro: Boolean,
    onModoOscuroChange: (Boolean) -> Unit,
    tema: TemaMonera,
    onTemaClick: () -> Unit,
    onVolver: () -> Unit,
    /** Redactar el resumen semanal con IA: null sin sesión. */
    resumenConIA: Boolean? = null,
    onResumenConIA: (Boolean) -> Unit = {},
    /** Lo que solo tiene una de las apps, al final (en Android, los datos de mercado guardados). */
    extra: @Composable () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Ajustes", onVolver = onVolver)

        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            SelectorSegmentado(listOf("Claro", "Oscuro"), if (modoOscuro) 1 else 0, { onModoOscuroChange(it == 1) })
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Medidas.radioPanel))
                    .background(colorPanel())
                    .clickable(onClick = onTemaClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(paleta.campo)) {
                    IconoTema(tema, Modifier.size(35.dp))
                }
                Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(text = "Tema", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = tema.nombre, style = EstilosMonera.nombre)
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (resumenConIA != null) ResumenIA(resumenConIA, onResumenConIA)
            extra()
        }
    }
}

@Composable
private fun ResumenIA(activada: Boolean, onCambio: (Boolean) -> Unit) {
    Card(
        shape = RoundedCornerShape(Medidas.radioPanel),
        colors = CardDefaults.cardColors(containerColor = colorPanel()),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Resumen semanal con IA", style = EstilosMonera.nombre, modifier = Modifier.weight(1f))
                Switch(
                    checked = activada, onCheckedChange = onCambio, colors = coloresInterruptor(),
                    modifier = Modifier.semantics { contentDescription = "Resumen semanal con IA" }
                )
            }
            Text(
                if (activada) "Gemini (Google) recibe porcentajes, el reparto de tu cartera, tu estilo, racha, experiencia y objetivo. Nunca euros, ni los nombres o los motivos de tus amigos."
                else "Ahora se escribe en tu dispositivo: no sale ningún dato.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
