package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.VigilarCambios
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.contacto.MensajeContacto
import com.josemanuel.monera.data.contacto.TipoMensaje
import com.josemanuel.monera.ui.components.Aviso
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.CampoEtiquetado
import com.josemanuel.monera.ui.components.Etiqueta
import com.josemanuel.monera.ui.components.formatearDia
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

/**
 * Contacto con el desarrollador: pedir que se añada un caso de staking, una sugerencia o un problema.
 * Los mensajes se guardan en Firestore y la respuesta aparece en «Mis mensajes».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactoScreen(
    mensajes: List<MensajeContacto>,
    tipoInicial: TipoMensaje,
    onEnviar: suspend (TipoMensaje, String?, String) -> Unit,
    onVolver: () -> Unit,
    onAviso: (Aviso) -> Unit
) {
    var tipo by rememberSaveable { mutableStateOf(tipoInicial) }
    var plataforma by rememberSaveable { mutableStateOf("") }
    var texto by rememberSaveable { mutableStateOf("") }
    var enviando by rememberSaveable { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()

    VigilarCambios((plataforma + texto).isNotBlank())

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Contacto", onVolver = onVolver)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Escríbeme y te contesto aquí mismo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoMensaje.entries.forEach { opcion ->
                    val elegido = opcion == tipo
                    Surface(
                        onClick = { tipo = opcion },
                        shape = RoundedCornerShape(Medidas.radioPanel),
                        color = if (elegido) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
                        contentColor = if (elegido) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, if (elegido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = opcion.etiqueta,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
            CampoEtiquetado(
                etiqueta = if (tipo == TipoMensaje.STAKING) "Red o plataforma" else "Sobre qué (opcional)",
                valor = plataforma,
                onValorChange = { plataforma = it },
                marcador = if (tipo == TipoMensaje.STAKING) "Ej.: lium.io · subnet 51" else "Ej.: gráfica de Inicio"
            )
            CampoEtiquetado(
                etiqueta = if (tipo == TipoMensaje.STAKING) "Cuéntame tu caso" else "Tu mensaje",
                valor = texto,
                onValorChange = { texto = it.take(2000) },
                marcador = if (tipo == TipoMensaje.STAKING) "Qué tienes en staking y cómo te aparece" else null,
                lineas = 4,
                pista = if (texto.length >= 1500) "${texto.length} de 2000 caracteres" else null
            )
            BotonInferior(
                texto = if (enviando) "Enviando…" else "Enviar mensaje",
                activo = texto.isNotBlank() && !enviando,
                enLinea = true,
                onClick = {
                    enviando = true
                    alcance.launch {
                        runCatching { onEnviar(tipo, plataforma, texto) }
                            .onSuccess {
                                onAviso(Aviso("Mensaje enviado", "Te responderé aquí, en «Mis mensajes»"))
                                plataforma = ""
                                texto = ""
                            }
                            .onFailure { e ->
                                if (e is TimeoutCancellationException) {
                                    onAviso(Aviso("Sin conexión", "Tu mensaje se enviará cuando vuelva la red"))
                                    plataforma = ""
                                    texto = ""
                                } else {
                                    onAviso(Aviso("No se ha podido enviar", "Revisa tu conexión e inténtalo otra vez", esError = true))
                                }
                            }
                        enviando = false
                    }
                }
            )

            if (mensajes.isNotEmpty()) {
                Text("Mis mensajes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                mensajes.forEach { TarjetaMensaje(it) }
            }
        }
    }
}

@Composable
private fun TarjetaMensaje(mensaje: MensajeContacto) {
    Surface(
        shape = RoundedCornerShape(Medidas.radioPieza),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mensaje.plataforma ?: mensaje.tipo.etiqueta,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (mensaje.respuesta != null) {
                    Etiqueta("Respondido", fondo = MaterialTheme.colorScheme.primaryContainer, color = MaterialTheme.colorScheme.onPrimaryContainer)
                } else {
                    Etiqueta("Pendiente")
                }
            }
            Text(
                text = "${mensaje.tipo.etiqueta} · enviado el ${formatearDia(mensaje.fecha)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = mensaje.texto, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
            mensaje.respuesta?.let {
                Surface(
                    shape = RoundedCornerShape(Medidas.radioPieza),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Text(
                        text = "«$it»",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
