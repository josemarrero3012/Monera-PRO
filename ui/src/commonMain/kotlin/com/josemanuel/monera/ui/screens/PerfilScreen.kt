package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.amigos.EstiloInversor
import com.josemanuel.monera.data.sumaDecimal
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.ColorAvatar
import com.josemanuel.monera.ui.components.DibujoAvatar
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.Etiqueta
import com.josemanuel.monera.ui.components.FilaOpcion
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.FondoAvatar
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.Mosaico
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.SeccionDesplegable
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.entrada
import com.josemanuel.monera.ui.components.hundir
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.viewmodel.Experiencia
import kotlin.math.roundToInt

/**
 * Perfil: quién eres (el avatar abre su personalización), cuatro cifras que llevan a su pantalla
 * (operaciones, Earn, amigos y seguidas) y una sola lista con los ajustes y la cuenta.
 */
@Composable
fun PerfilScreen(
    /** El perfil, o null mientras se carga. */
    perfil: Perfil? = null,
    /** Avatar ya resuelto (la foto la pone cada app). */
    avatar: Avatar = Avatar.Iniciales,
    iniciales: String = "",
    onEditarPerfil: () -> Unit = {},
    operaciones: List<OperacionEntity> = emptyList(),
    onOperacionesClick: () -> Unit = {},
    onAjustesClick: () -> Unit = {},
    onCerrarSesion: () -> Unit = {},
    estilo: EstiloInversor? = null,
    solicitudesPendientes: Int = 0,
    privacidadNueva: Boolean = false,
    onAmigosClick: () -> Unit = {},
    onPrivacidadClick: () -> Unit = {},
    onContactoClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    onVolver: (() -> Unit)? = null,
    /** Guarda el dibujo del avatar y sus colores (ids de DibujoAvatar, ColorAvatar y FondoAvatar). */
    onCambiarAvatar: ((dibujo: String, color: String, fondo: String) -> Unit)? = null,
    /** Los botones para poner una foto (cada app los suyos) y qué hacer con el JPEG elegido. */
    fotos: BotonesFoto? = null,
    onCambiarFoto: (ByteArray) -> Unit = {},
    stakingsActivos: Int = 0,
    siguiendo: Int = 0,
    numeroAmigos: Int = 0,
    /** El tema puesto, junto a «Ajustes». */
    nombreTema: String? = null,
    onEarnClick: () -> Unit = {},
    onSiguiendoClick: () -> Unit = {},
    onCuentaClick: () -> Unit = {},
    /** El correo aún no está confirmado: se avisa junto a «Correo y contraseña». */
    correoSinConfirmar: Boolean = false
) {
    val numeroOperaciones = operaciones.size

    val compras = operaciones.filter { !it.esVenta && !it.esSaldoInicial }
    val balance = MotorFinanciero.balance(operaciones)
    val totalInvertido = balance.aportado
    val totalRecuperado = balance.recuperado
    var verEstadisticas by rememberSaveable { mutableStateOf(false) }
    var editandoAvatar by rememberSaveable { mutableStateOf(false) }
    val margen = margenPantalla()

    Column(modifier = modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Perfil", onVolver = onVolver, grande = onVolver == null)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = margen, end = margen, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val experiencia = Experiencia.desdeId(perfil?.experiencia)

            TarjetaDestacada {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val toque = remember { MutableInteractionSource() }
                    val editable = onCambiarAvatar != null && perfil != null
                    CirculoAvatar(
                        avatar = avatar,
                        iniciales = iniciales,
                        tamano = 84.dp,
                        animado = true,
                        modifier = Modifier
                            .hundir(toque, 0.92f)
                            .clip(CircleShape)
                            .clickable(toque, null, enabled = editable, onClickLabel = "Personalizar el avatar") { editandoAvatar = true }
                    )
                    Column(Modifier.weight(1f)) {
                        Text(text = perfil?.nombreCompleto.orEmpty(), style = EstilosMonera.titulo, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (perfil != null) Text(text = "@${perfil.usuario}", style = EstilosMonera.nombre, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOfNotNull(experiencia?.let { "${it.etiqueta} en cripto" }, estilo?.etiqueta).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
                            Text(it, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Mosaico(if (numeroOperaciones == 1) "Operación" else "Operaciones", numeroOperaciones.toString(), IconosMonera.Historial, onOperacionesClick, Modifier.weight(1f).entrada(1))
                Mosaico("En Earn", stakingsActivos.toString(), IconosMonera.Brote, onEarnClick, Modifier.weight(1f).entrada(2))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Mosaico(
                    if (numeroAmigos == 1) "Amigo" else "Amigos", numeroAmigos.toString(), IconosMonera.Usuarios, onAmigosClick, Modifier.weight(1f).entrada(3),
                    extra = if (solicitudesPendientes > 0) { { Insignia(solicitudesPendientes) } } else null
                )
                Mosaico("Siguiendo", siguiendo.toString(), IconosMonera.Estrella, onSiguiendoClick, Modifier.weight(1f).entrada(4))
            }

            if (numeroOperaciones > 0) Panel {
                SeccionDesplegable("Tus números", verEstadisticas, { verEstadisticas = it }) {
                    FilaPar("Neto invertido", privado(formatearEuros(balance.inversionNeta)))
                    FilaPar("Aportado", privado(formatearEuros(totalInvertido)))
                    FilaPar("Recuperado con ventas", privado(formatearEuros(totalRecuperado)))
                    FilaPar("Comisiones", privado(formatearEuros(balance.comisiones)))
                    if (totalInvertido > 0) MisCriptomonedas(compras, totalInvertido)
                }
            }

            Panel {
                FilaOpcion(IconosMonera.Ajustes, "Ajustes", onAjustesClick, nota = nombreTema)
                Divisor()
                FilaOpcion(IconosMonera.Lapiz, "Editar perfil", onEditarPerfil)
                Divisor()
                FilaOpcion(
                    IconosMonera.Escudo, "Privacidad", onPrivacidadClick,
                    extra = if (privacidadNueva) { {
                        Etiqueta("NUEVO", fondo = MaterialTheme.colorScheme.primaryContainer, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    } } else null
                )
                Divisor()
                FilaOpcion(IconosMonera.Usuario, "Correo y contraseña", onCuentaClick, nota = if (correoSinConfirmar) "Sin confirmar" else null)
                Divisor()
                FilaOpcion(IconosMonera.Mensaje, "Contacto", onContactoClick)
                Divisor()
                FilaOpcion(IconosMonera.Salir, "Cerrar sesión", onCerrarSesion, tinteIcono = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (editandoAvatar && onCambiarAvatar != null) {
        HojaAvatar(
            actual = avatar,
            iniciales = iniciales,
            onGuardar = { d, c, f ->
                onCambiarAvatar(d.id, c.id, f.id)
                editandoAvatar = false
            },
            onCerrar = { editandoAvatar = false },
            fotos = fotos,
            onGuardarFoto = { onCambiarFoto(it); editandoAvatar = false }
        )
    }
}

/** Cambiar el avatar sin pasar por todo el formulario: un personaje con sus colores o, si [fotos] no es null, una foto. */
@Composable
internal fun HojaAvatar(
    actual: Avatar,
    iniciales: String,
    onGuardar: (DibujoAvatar, ColorAvatar, FondoAvatar) -> Unit,
    onCerrar: () -> Unit,
    fotos: BotonesFoto? = null,
    onGuardarFoto: (ByteArray) -> Unit = {}
) {
    val inicial = actual as? Avatar.Dibujo
    var dibujo by rememberSaveable { mutableStateOf(inicial?.dibujo ?: DibujoAvatar.entries.first()) }
    var color by rememberSaveable { mutableStateOf(inicial?.color ?: ColorAvatar.PREDETERMINADO) }
    var fondo by rememberSaveable { mutableStateOf(inicial?.fondo ?: FondoAvatar.PREDETERMINADO) }
    // Lo que se ve en grande; hasta tocar algo, el avatar que ya hay
    var elegido by remember { mutableStateOf(actual) }
    var jpeg by remember { mutableStateOf<ByteArray?>(null) }
    var preparando by remember { mutableStateOf(false) }
    var fallo by remember { mutableStateOf(false) }
    fun usarDibujo() {
        jpeg = null
        fallo = false
        elegido = Avatar.Dibujo(dibujo, color, fondo)
    }

    HojaInferior(titulo = "¿Cómo te ven?", onCerrar = onCerrar) {
        EditorAvatar(
            avatar = elegido, iniciales = iniciales, dibujo = dibujo, color = color, fondo = fondo,
            onDibujo = { dibujo = it; usarDibujo() },
            onColor = { color = it; usarDibujo() },
            onFondo = { fondo = it; usarDibujo() },
            preparandoFoto = preparando,
            fotos = fotos?.let { botones ->
                {
                    botones({ preparando = true; fallo = false }) { bytes, imagen ->
                        preparando = false
                        fallo = bytes == null || imagen == null
                        if (bytes != null && imagen != null) {
                            jpeg = bytes
                            elegido = Avatar.Foto(imagen)
                        }
                    }
                }
            }
        )
        if (fallo) Text(
            "No se ha podido leer la foto",
            style = EstilosMonera.sub,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 10.dp)
        )
        Spacer(modifier = Modifier.height(18.dp))
        BotonPrincipal(
            texto = "Guardar",
            onClick = {
                val foto = jpeg
                when {
                    foto != null -> onGuardarFoto(foto)
                    elegido is Avatar.Dibujo && elegido != actual -> onGuardar(dibujo, color, fondo)
                    else -> onCerrar()
                }
            },
            icono = Icons.Default.Check,
            activo = !preparando,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun OpcionPerfil(
    icono: ImageVector,
    texto: String,
    onClick: () -> Unit,
    destacada: Boolean = false,
    extra: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = if (destacada) MaterialTheme.colorScheme.primary else LocalContentColor.current
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = texto, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (extra != null) {
            extra()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Número de solicitudes pendientes, en un círculo. */
@Composable
private fun Insignia(numero: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(paleta.boton)
            .semantics { contentDescription = if (numero == 1) "1 solicitud" else "$numero solicitudes" }
    ) {
        Text(
            text = numero.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = paleta.sobreBoton
        )
    }
}

@Composable
fun MisCriptomonedas(operaciones: List<OperacionEntity>, totalInvertido: Double) {
    val porCripto = operaciones
        .filter { !it.esVenta && !it.esSaldoInicial }
        .groupBy { it.nombreCriptomoneda.uppercase() }
        .mapValues { (_, compras) -> compras.sumaDecimal { it.importeNeto } }
        .toList()
        .sortedByDescending { it.second }

    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(21.dp), color = colorPanel()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = "Tus compras", style = EstilosMonera.nombre)

            porCripto.forEach { (nombre, importe) ->
                val cripto = buscarCripto(nombre)
                val fraccion = (importe / totalInvertido).toFloat()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (cripto != null) LogoCripto(cripto = cripto, tamano = 36.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row {
                            Text(
                                text = cripto?.nombre ?: nombre,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${privado(formatearEuros(importe))} · ${(fraccion * 100).roundToInt()} %",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { fraccion },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = paleta.puesto,
                            trackColor = colorCarril(),
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }
        }
    }
}
