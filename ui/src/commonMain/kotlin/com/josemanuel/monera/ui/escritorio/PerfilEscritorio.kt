package com.josemanuel.monera.ui.escritorio

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.amigos.EstiloInversor
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.FilaOpcion
import com.josemanuel.monera.ui.components.IconoTema
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.screens.BotonesFoto
import com.josemanuel.monera.ui.screens.HojaAvatar
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.TemaMonera
import com.josemanuel.monera.ui.theme.fondoAurora

/** Perfil y ajustes en una sola página: los temas se eligen aquí mismo, viendo el cambio en toda la app. */
@Composable
fun PerfilEscritorio(
    perfil: Perfil?,
    avatar: Avatar,
    iniciales: String,
    estilo: EstiloInversor?,
    operaciones: List<OperacionEntity>,
    tema: TemaMonera,
    onTema: (TemaMonera) -> Unit,
    modoOscuro: Boolean,
    onModoOscuro: (Boolean) -> Unit,
    onCambiarAvatar: (dibujo: String, color: String, fondo: String) -> Unit,
    onEditarPerfil: () -> Unit,
    fotos: BotonesFoto?,
    onCambiarFoto: (ByteArray) -> Unit,
    onCuenta: () -> Unit,
    correoSinConfirmar: Boolean,
    onPrivacidad: () -> Unit,
    onContacto: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    var editandoAvatar by remember { mutableStateOf(false) }
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TituloPagina("Perfil y ajustes")
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, bottom = 48.dp)) {
            val cuenta: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                    CirculoAvatar(avatar, iniciales, 72.dp, animado = true)
                    Column {
                        Text(perfil?.nombreCompleto.orEmpty(), style = EstilosMonera.titulo)
                        if (perfil != null) Text("@${perfil.usuario}", style = MaterialTheme.typography.bodyMedium, color = suave)
                        if (estilo != null) Text("Estilo ${estilo.etiqueta}", style = EstilosMonera.sub, color = suave)
                    }
                }
                val mano = Modifier.pointerHoverIcon(PointerIcon.Hand)
                FilaOpcion(IconosMonera.Lapiz, "Editar perfil", onEditarPerfil, mano)
                Divisor()
                if (perfil != null) {
                    FilaOpcion(IconosMonera.Paleta, "Personalizar avatar", { editandoAvatar = true }, mano)
                    Divisor()
                }
                FilaOpcion(IconosMonera.Escudo, "Correo y contraseña", onCuenta, mano, nota = if (correoSinConfirmar) "Sin confirmar" else null)
                Divisor()
                FilaOpcion(IconosMonera.Usuarios, "Privacidad entre amigos", onPrivacidad, mano)
                Divisor()
                FilaOpcion(IconosMonera.Mensaje, "Contacto y sugerencias", onContacto, mano)
                Divisor()
                FilaOpcion(IconosMonera.Salir, "Cerrar sesión", onCerrarSesion, mano, tinteIcono = MaterialTheme.colorScheme.error)
            }
            val ajustes: @Composable () -> Unit = {
                TituloSeccion("Apariencia") { Opciones(listOf("Claro", "Oscuro"), if (modoOscuro) 1 else 0, { onModoOscuro(it == 1) }) }
                Text(
                    if (modoOscuro) "Los temas de color se ven en modo claro." else "El tema cambia los colores de toda la app.",
                    style = MaterialTheme.typography.bodyMedium, color = suave, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
                Temas(tema, onTema)
                if (operaciones.isNotEmpty()) {
                    val balance = MotorFinanciero.balance(operaciones)
                    TituloSeccion("Tu cuenta en cifras", Modifier.padding(top = 34.dp))
                    LineaCuenta("Operaciones", operaciones.size.toString())
                    LineaCuenta("Criptomonedas", operaciones.distinctBy { it.nombreCriptomoneda.uppercase() }.size.toString())
                    LineaCuenta("Capital aportado", privado(formatearEuros(balance.aportado)))
                    LineaCuenta("Recuperado con ventas", privado(formatearEuros(balance.recuperado)))
                    LineaCuenta("Comisiones incluidas", privado(formatearEuros(balance.comisiones)))
                }
            }
            if (maxWidth >= 780.dp) Row(horizontalArrangement = Arrangement.spacedBy(56.dp)) {
                Column(Modifier.width(320.dp)) { cuenta() }
                Column(Modifier.weight(1f)) { ajustes() }
            } else Column(verticalArrangement = Arrangement.spacedBy(36.dp)) {
                Column { cuenta() }
                Column { ajustes() }
            }
        }
    }
    if (editandoAvatar) HojaAvatar(
        avatar, iniciales,
        onGuardar = { d, c, f -> onCambiarAvatar(d.id, c.id, f.id); editandoAvatar = false },
        onCerrar = { editandoAvatar = false },
        fotos = fotos,
        onGuardarFoto = { onCambiarFoto(it); editandoAvatar = false }
    )
}

@Composable
private fun Temas(actual: TemaMonera, onTema: (TemaMonera) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TemaMonera.entries.forEach { t ->
            val elegido = t == actual
            Column(
                Modifier
                    .width(112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onTema(t) }
                    .semantics { selected = elegido; role = Role.RadioButton; contentDescription = "Tema ${t.nombre}, ${t.descripcion}" }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .border(2.dp, if (elegido) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(16.dp))
                        .padding(4.dp)
                        .fondoAurora(t, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    IconoTema(t, Modifier.size(42.dp))
                }
                Text(t.nombre, style = if (elegido) EstilosMonera.antetitulo else EstilosMonera.sub, modifier = Modifier.padding(start = 6.dp, top = 5.dp, bottom = 4.dp))
            }
        }
    }
}
