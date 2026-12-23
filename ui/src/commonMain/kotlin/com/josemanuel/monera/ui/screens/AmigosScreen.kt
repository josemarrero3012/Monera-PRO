package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.shape.CircleShape
import com.josemanuel.monera.ui.components.CabeceraPantalla
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import com.josemanuel.monera.ui.components.colorPanel
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.amigos.Amigo
import com.josemanuel.monera.data.amigos.EstiloInversor
import com.josemanuel.monera.data.amigos.NivelPrivacidad
import com.josemanuel.monera.data.amigos.Novedad
import com.josemanuel.monera.data.amigos.Relacion
import com.josemanuel.monera.data.amigos.Solicitud
import com.josemanuel.monera.data.amigos.UsuarioEncontrado
import com.josemanuel.monera.ui.components.AvatarDe
import com.josemanuel.monera.ui.components.Etiqueta
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.haceCuanto
import com.josemanuel.monera.ui.theme.coloresMonera
import kotlinx.coroutines.launch

/** Una novedad de un amigo, lista para el feed. */
data class NovedadAmigo(val amigo: Amigo, val novedad: Novedad)

fun novedadesDe(amigos: List<Amigo>): List<NovedadAmigo> =
    amigos.flatMap { a -> a.estadisticas?.novedades.orEmpty().map { NovedadAmigo(a, it) } }
        .sortedByDescending { it.novedad.fecha }

/** Frase de una novedad: "Laura ha empezado a seguir Chainlink (LINK)." */
fun textoNovedad(n: NovedadAmigo): String {
    val quien = n.amigo.nombreCorto
    val cripto = Criptomoneda.desdeNombreGuardado(n.novedad.cripto.orEmpty())
    return when (n.novedad.tipo) {
        Novedad.WATCHLIST -> "$quien ha empezado a seguir ${cripto?.nombre ?: n.novedad.cripto} (${cripto?.simbolo ?: ""})."
        Novedad.TESIS -> "$quien ha escrito su tesis sobre ${cripto?.nombre ?: n.novedad.cripto}:"
        Novedad.RACHA -> "$quien lleva ${n.novedad.semanas} semanas seguidas con compras periódicas. ¡Racha DCA!"
        Novedad.ESTILO -> "$quien ha pasado a estilo ${EstiloInversor.desdeId(n.novedad.estilo)?.etiqueta ?: ""}."
        else -> quien
    }
}

@Composable
fun AmigosScreen(
    amigos: List<Amigo>,
    recibidas: List<Solicitud>,
    pestanaInicial: Int = 0,
    onBuscar: suspend (String) -> UsuarioEncontrado?,
    onEnviar: suspend (String) -> Unit,
    onAceptar: suspend (String) -> Unit,
    onRechazar: suspend (String) -> Unit,
    onAmigoClick: (String) -> Unit,
    onVolver: () -> Unit,
    onMensaje: (String) -> Unit
) {
    var pestana by rememberSaveable { mutableStateOf(pestanaInicial) }
    var anadir by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val accion: (suspend () -> Unit, String) -> Unit = { bloque, error ->
        scope.launch { runCatching { bloque() }.onFailure { onMensaje(error) } }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // La misma cabecera que el resto de pantallas; el botón queda en el margen, con la forma de los demás
        CabeceraPantalla(titulo = "Amigos", onVolver = onVolver) {
            Button(
                onClick = { anadir = !anadir },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = coloresMonera.botonNaranja,
                    contentColor = coloresMonera.sobreBotonNaranja
                ),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.padding(end = 7.dp).height(40.dp)
            ) {
                Icon(if (anadir) Icons.Default.Close else Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (anadir) "Cerrar" else "Añadir", fontWeight = FontWeight.Bold)
            }
        }

        if (anadir) {
            PanelAnadir(onBuscar = onBuscar, onEnviar = { uid -> accion({ onEnviar(uid) }, "No se ha podido enviar la solicitud") }, onMensaje = onMensaje)
        }

        SelectorSegmentado(
            opciones = listOf("Amigos", "Novedades"),
            seleccion = pestana,
            onSeleccion = { pestana = it },
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        if (pestana == 0) {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (recibidas.isNotEmpty()) {
                    item { TituloSeccion("SOLICITUDES") }
                    items(recibidas, key = { "s" + it.uid }) { s ->
                        TarjetaSolicitud(
                            solicitud = s,
                            onAceptar = { accion({ onAceptar(s.uid) }, "No se ha podido aceptar la solicitud") },
                            onRechazar = { accion({ onRechazar(s.uid) }, "No se ha podido rechazar la solicitud") }
                        )
                    }
                    item { Spacer(Modifier.height(6.dp)) }
                }
                item { TituloSeccion("TUS AMIGOS · ${amigos.size}") }
                if (amigos.isEmpty()) {
                    item {
                        Text(
                            "Aún no tienes amigos en Monera. Pulsa «Añadir» y búscalos por su nombre de usuario.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                items(amigos, key = { it.uid }) { a -> FilaAmigo(a, onClick = { onAmigoClick(a.uid) }) }
            }
        } else {
            val novedades = novedadesDe(amigos)
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(novedades) { n -> TarjetaNovedad(n, onClick = { onAmigoClick(n.amigo.uid) }) }
                item {
                    Text(
                        text = if (novedades.isEmpty()) "Cuando tus amigos sigan una cripto nueva, escriban una tesis o cumplan una racha, lo verás aquí."
                        else "Aquí solo aparecen ideas y hábitos de tus amigos. Nunca importes ni quién gana más.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun PanelAnadir(
    onBuscar: suspend (String) -> UsuarioEncontrado?,
    onEnviar: (String) -> Unit,
    onMensaje: (String) -> Unit
) {
    var texto by rememberSaveable { mutableStateOf("") }
    var buscando by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<UsuarioEncontrado?>(null) }
    var sinResultado by remember { mutableStateOf(false) }
    var enviada by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val buscar = {
        scope.launch {
            buscando = true; sinResultado = false; enviada = false
            resultado = runCatching { onBuscar(texto) }.onFailure { onMensaje("No se ha podido buscar. Revisa tu conexión") }.getOrNull()
            sinResultado = resultado == null
            buscando = false
        }
        Unit
    }

    Card(colors = CardDefaults.cardColors(containerColor = colorPanel()), modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp).fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it.trim().lowercase(); resultado = null; sinResultado = false },
                label = { Text("Busca por nombre de usuario") },
                prefix = { Text("@") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { buscar() }),
                trailingIcon = {
                    if (buscando) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    else IconButton(onClick = buscar, enabled = texto.length >= 3) { Icon(Icons.Default.Search, contentDescription = "Buscar") }
                },
                modifier = Modifier.fillMaxWidth()
            )
            resultado?.let { r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarDe(r.perfil, r.foto, 40.dp)
                    Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(r.perfil.nombreCompleto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("@${r.perfil.usuario}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val (textoBoton, activo) = when {
                        enviada || r.relacion == Relacion.ENVIADA -> "Enviada" to false
                        r.relacion == Relacion.AMIGO -> "Ya sois amigos" to false
                        r.relacion == Relacion.TU -> "Eres tú" to false
                        r.relacion == Relacion.RECIBIDA -> "Aceptar" to true
                        else -> "Enviar solicitud" to true
                    }
                    Button(
                        onClick = { onEnviar(r.uid); enviada = true },
                        enabled = activo,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = coloresMonera.botonNaranja,
                            contentColor = coloresMonera.sobreBotonNaranja
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) { Text(textoBoton, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
                }
            }
            if (sinResultado) {
                Text("No hay nadie con ese nombre de usuario.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Text(
                "Solo veréis vuestras estadísticas cuando acepte la solicitud. Nadie puede verte sin que le aceptes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun TarjetaSolicitud(solicitud: Solicitud, onAceptar: () -> Unit, onRechazar: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
            AvatarDe(solicitud.perfil, solicitud.foto, 40.dp)
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(solicitud.perfil?.nombreCompleto ?: "…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("@${solicitud.perfil?.usuario.orEmpty()} · quiere ser tu amigo", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onRechazar) { Icon(Icons.Default.Close, contentDescription = "Rechazar") }
            Button(
                onClick = onAceptar,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = coloresMonera.botonNaranja,
                    contentColor = coloresMonera.sobreBotonNaranja
                ),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) { Text("Aceptar", fontWeight = FontWeight.Bold) }
        }
    }
}

/** Línea de un amigo: estilo y racha, o lo que deja ver. */
fun lineaAmigo(a: Amigo): String {
    val e = a.estadisticas ?: return "Aún no ha compartido nada"
    return when (e.nivel) {
        NivelPrivacidad.PRIVADO -> "Ha puesto su perfil en privado"
        NivelPrivacidad.COMPOSICION -> "${e.composicion.size} ${if (e.composicion.size == 1) "cripto" else "criptos"}"
        NivelPrivacidad.VISIBLE -> listOfNotNull(
            e.estilo?.etiqueta,
            if (e.rachaSemanas >= 2) "racha de ${e.rachaSemanas} semanas" else "${e.composicion.size} ${if (e.composicion.size == 1) "cripto" else "criptos"}"
        ).joinToString(" · ")
    }
}

@Composable
internal fun FilaAmigo(a: Amigo, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(vertical = 8.dp)
    ) {
        AvatarDe(a.perfil, a.foto, 48.dp)
        Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
            Text(a.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(lineaAmigo(a), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Etiqueta(a.estadisticas?.nivel?.titulo ?: "Sin datos", modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
internal fun TarjetaNovedad(n: NovedadAmigo, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = colorPanel()), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(modifier = Modifier.padding(14.dp)) {
            AvatarDe(n.amigo.perfil, n.amigo.foto, 36.dp)
            Column(modifier = Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(textoNovedad(n), style = MaterialTheme.typography.bodyMedium)
                if (n.novedad.tipo == Novedad.TESIS && !n.novedad.texto.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                        Text(
                            "«${n.novedad.texto}»",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                Text(
                    haceCuanto(n.novedad.fecha) + if (n.novedad.tipo == Novedad.WATCHLIST) " · en su watchlist" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
