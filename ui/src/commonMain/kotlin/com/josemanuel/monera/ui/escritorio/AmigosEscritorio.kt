package com.josemanuel.monera.ui.escritorio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.amigos.Amigo
import com.josemanuel.monera.data.amigos.Solicitud
import com.josemanuel.monera.data.amigos.UsuarioEncontrado
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.screens.FilaAmigo
import com.josemanuel.monera.ui.screens.PanelAnadir
import com.josemanuel.monera.ui.screens.TarjetaNovedad
import com.josemanuel.monera.ui.screens.TarjetaSolicitud
import com.josemanuel.monera.ui.screens.novedadesDe
import kotlinx.coroutines.launch

/** Amigos en ordenador: tus amigos y solicitudes a la izquierda y sus novedades a la vista, sin pestañas. */
@Composable
fun AmigosEscritorio(
    amigos: List<Amigo>,
    recibidas: List<Solicitud>,
    onBuscar: suspend (String) -> UsuarioEncontrado?,
    onEnviar: suspend (String) -> Unit,
    onAceptar: suspend (String) -> Unit,
    onRechazar: suspend (String) -> Unit,
    onAmigo: (String) -> Unit,
    onMensaje: (String) -> Unit
) {
    var anadir by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val accion: (suspend () -> Unit, String) -> Unit = { bloque, error -> scope.launch { runCatching { bloque() }.onFailure { onMensaje(error) } } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TituloPagina("Amigos") { BotonCompacto("Añadir amigo", Icons.Default.Add, { anadir = true }) }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, bottom = 48.dp)) {
            val lista: @Composable () -> Unit = {
                if (recibidas.isNotEmpty()) {
                    TituloSeccion("Quieren ser tus amigos")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 28.dp)) {
                        recibidas.forEach { s ->
                            TarjetaSolicitud(
                                s,
                                onAceptar = { accion({ onAceptar(s.uid) }, "No se ha podido aceptar la solicitud") },
                                onRechazar = { accion({ onRechazar(s.uid) }, "No se ha podido rechazar la solicitud") }
                            )
                        }
                    }
                }
                if (amigos.isEmpty()) TextoVacio("Aún no tienes amigos en Monera. Pulsa «Añadir amigo» y búscalos por su nombre de usuario.")
                amigos.forEachIndexed { i, a ->
                    if (i > 0) Divisor()
                    FilaAmigo(a) { onAmigo(a.uid) }
                }
            }
            val novedades: @Composable () -> Unit = {
                TituloSeccion("Novedades")
                val todas = remember(amigos) { novedadesDe(amigos) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    todas.take(30).forEach { n -> TarjetaNovedad(n) { onAmigo(n.amigo.uid) } }
                }
                if (todas.isEmpty()) TextoVacio("Cuando tus amigos sigan una cripto nueva, escriban por qué tienen una o cumplan una racha, lo verás aquí.")
            }
            if (maxWidth >= 820.dp) Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Column(Modifier.weight(1f)) { lista() }
                Column(Modifier.width(360.dp)) { novedades() }
            } else Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                Column { lista() }
                Column { novedades() }
            }
        }
    }
    if (anadir) HojaInferior("Añadir amigo", onCerrar = { anadir = false }) {
        PanelAnadir(onBuscar, { uid -> accion({ onEnviar(uid) }, "No se ha podido enviar la solicitud") }, onMensaje)
    }
}
