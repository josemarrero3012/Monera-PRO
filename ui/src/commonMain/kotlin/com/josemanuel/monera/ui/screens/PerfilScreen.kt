package com.josemanuel.monera.ui.screens

import kotlin.math.roundToInt
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.sumaDecimal
import com.josemanuel.monera.data.Perfil
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.josemanuel.monera.data.amigos.EstiloInversor
import com.josemanuel.monera.ui.components.Etiqueta
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.BotonIcono
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.ColorAvatar
import com.josemanuel.monera.ui.components.DibujoAvatar
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.FilaOpcion
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.FondoAvatar
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.MosaicoIcono
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.SeccionDesplegable
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.viewmodel.Experiencia
import com.josemanuel.monera.ui.theme.coloresMonera

/**
 * Perfil: avatar centrado con su personalización rápida, el resumen semanal, tu actividad, las
 * preferencias (apariencia, modo oscuro, amigos, privacidad) y la cuenta.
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
    onResumenClick: () -> Unit = {},
    onContactoClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    onVolver: (() -> Unit)? = null,
    /** Guarda el dibujo del avatar y sus colores (ids de DibujoAvatar, ColorAvatar y FondoAvatar). */
    onCambiarAvatar: ((dibujo: String, color: String, fondo: String) -> Unit)? = null,
    stakingsActivos: Int = 0,
    siguiendo: Int = 0,
    numeroAmigos: Int = 0,
    nombreTema: String? = null,
    onTemaClick: (() -> Unit)? = null,
    modoOscuro: Boolean = false,
    onModoOscuroChange: ((Boolean) -> Unit)? = null,
    onEarnClick: () -> Unit = {},
    onSiguiendoClick: () -> Unit = {},
    onCuentaClick: () -> Unit = {},
    /** El correo aún no está confirmado: se avisa junto a «Correo y contraseña». */
    correoSinConfirmar: Boolean = false
) {
    val numeroOperaciones = operaciones.size

    val numeroCriptomonedas = operaciones
        .map { it.nombreCriptomoneda.uppercase() }
        .distinct()
        .size

    val compras = operaciones.filter { !it.esVenta && !it.esSaldoInicial }
    val balance = MotorFinanciero.balance(operaciones)
    val totalInvertido = balance.aportado
    val totalRecuperado = balance.recuperado
    var verEstadisticas by rememberSaveable { mutableStateOf(false) }
    var editandoAvatar by rememberSaveable { mutableStateOf(false) }
    val margen = margenPantalla()

    Column(modifier = modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Perfil", onVolver = onVolver) {
            BotonIcono(IconosMonera.Ajustes, "Ajustes", onAjustesClick)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = margen, end = margen, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val experiencia = Experiencia.desdeId(perfil?.experiencia)

            // Avatar centrado; el lápiz abre la personalización rápida
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box {
                    CirculoAvatar(
                        avatar = avatar,
                        iniciales = iniciales,
                        tamano = 84.dp,
                        modifier = Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    if (onCambiarAvatar != null && perfil != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 4.dp, y = 2.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(coloresMonera.botonNaranja)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                                .clickable(onClickLabel = "Personalizar el avatar") { editandoAvatar = true }
                        ) {
                            Icon(IconosMonera.Paleta, contentDescription = "Personalizar el avatar", tint = coloresMonera.sobreBotonNaranja, modifier = Modifier.size(17.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = perfil?.nombreCompleto.orEmpty(), style = EstilosMonera.titulo, textAlign = TextAlign.Center)
                if (perfil != null) {
                    Text(text = "@${perfil.usuario}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (experiencia != null || estilo != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                        if (experiencia != null) {
                            Etiqueta("${experiencia.etiqueta} en cripto", fondo = MaterialTheme.colorScheme.primaryContainer, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        if (estilo != null) {
                            Etiqueta("Estilo: ${estilo.etiqueta}", fondo = colorCarril(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            TarjetaResumenPerfil(onClick = onResumenClick)

            TituloBloque("Mi actividad", arriba = 0.dp)
            Panel {
                FilaOpcion(IconosMonera.Historial, "Mis operaciones", onOperacionesClick, nota = numeroOperaciones.toString())
                Divisor()
                FilaOpcion(IconosMonera.Brote, "Earn", onEarnClick, nota = if (stakingsActivos == 1) "1 activa" else "$stakingsActivos activas")
                Divisor()
                FilaOpcion(IconosMonera.Estrella, "Siguiendo", onSiguiendoClick, nota = siguiendo.toString())
                if (numeroOperaciones > 0) {
                    Divisor()
                    SeccionDesplegable("Estadísticas", verEstadisticas, { verEstadisticas = it }) {
                        FilaPar("Criptomonedas", numeroCriptomonedas.toString())
                        FilaPar("Capital aportado", privado(formatearEuros(totalInvertido)))
                        FilaPar("Recuperado con ventas", privado(formatearEuros(totalRecuperado)), colorValor = coloresMonera.venta)
                        FilaPar("Neto invertido", privado(formatearEuros(balance.inversionNeta)))
                        FilaPar("Comisiones incluidas", privado(formatearEuros(balance.comisiones)))
                        if (totalInvertido > 0) MisCriptomonedas(compras, totalInvertido)
                    }
                }
            }

            // Preferencias
            TituloBloque("Preferencias", arriba = 6.dp)
            Panel {
                if (onTemaClick != null) {
                    FilaOpcion(IconosMonera.Paleta, "Apariencia", onTemaClick, nota = nombreTema)
                    Divisor()
                }
                if (onModoOscuroChange != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            // Fila e interruptor son un solo control con nombre para VoiceOver y TalkBack
                            .toggleable(value = modoOscuro, role = Role.Switch, onValueChange = onModoOscuroChange)
                            .padding(vertical = 6.dp)
                    ) {
                        Icon(IconosMonera.Ojo, contentDescription = null, modifier = Modifier.size(19.dp))
                        Text("Modo oscuro", style = MaterialTheme.typography.bodyLarge, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Switch(checked = modoOscuro, onCheckedChange = null)
                    }
                    Divisor()
                }
                if (onCambiarAvatar != null && perfil != null) {
                    FilaOpcion(IconosMonera.Usuario, "Personalizar avatar", { editandoAvatar = true })
                    Divisor()
                }
                FilaOpcion(
                    IconosMonera.Usuarios, "Amigos", onAmigosClick,
                    nota = if (numeroAmigos > 0 && solicitudesPendientes == 0) numeroAmigos.toString() else null,
                    tinteIcono = MaterialTheme.colorScheme.primary,
                    extra = if (solicitudesPendientes > 0) { { Insignia(solicitudesPendientes) } } else null
                )
                Divisor()
                FilaOpcion(
                    IconosMonera.Escudo, "Privacidad entre amigos", onPrivacidadClick,
                    tinteIcono = MaterialTheme.colorScheme.primary,
                    extra = if (privacidadNueva) { {
                        Etiqueta("NUEVO", fondo = MaterialTheme.colorScheme.primaryContainer, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    } } else null
                )
                Divisor()
                FilaOpcion(IconosMonera.Ajustes, "Ajustes", onAjustesClick)
            }

            // Cuenta
            TituloBloque("Cuenta", arriba = 6.dp)
            Panel {
                FilaOpcion(IconosMonera.Lapiz, "Editar perfil", onEditarPerfil)
                Divisor()
                FilaOpcion(IconosMonera.Escudo, "Correo y contraseña", onCuentaClick, nota = if (correoSinConfirmar) "Sin confirmar" else null)
                Divisor()
                FilaOpcion(IconosMonera.Mensaje, "Contacto y sugerencias", onContactoClick)
                Divisor()
                FilaOpcion(IconosMonera.Salir, "Cerrar sesión", onCerrarSesion, tinteIcono = MaterialTheme.colorScheme.error)
            }

            Text(
                text = "Monera es tu diario de criptomonedas: apunta cada compra y venta, consulta su detalle y lleva la cuenta de lo que has invertido.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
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
            onCerrar = { editandoAvatar = false }
        )
    }
}

/** Personalización rápida del avatar: dibujo, color y fondo, con la vista previa en vivo. */
@Composable
internal fun HojaAvatar(
    actual: Avatar,
    iniciales: String,
    onGuardar: (DibujoAvatar, ColorAvatar, FondoAvatar) -> Unit,
    onCerrar: () -> Unit
) {
    val inicial = actual as? Avatar.Dibujo
    var dibujo by rememberSaveable { mutableStateOf(inicial?.dibujo ?: DibujoAvatar.entries.first()) }
    var color by rememberSaveable { mutableStateOf(inicial?.color ?: ColorAvatar.PREDETERMINADO) }
    var fondo by rememberSaveable { mutableStateOf(inicial?.fondo ?: FondoAvatar.PREDETERMINADO) }

    HojaInferior(titulo = "Tu avatar", onCerrar = onCerrar) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            CirculoAvatar(avatar = Avatar.Dibujo(dibujo, color, fondo), iniciales = iniciales, tamano = 96.dp)
        }
        if (actual is Avatar.Foto) {
            Text(
                "Ahora usas una foto. Si guardas un dibujo, la foto se queda guardada y puedes volver a ella en Editar perfil.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
        Text("Dibujo", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 10.dp)
        ) {
            DibujoAvatar.entries.forEach { d ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(if (d == dibujo) 3.dp else 0.dp, if (d == dibujo) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                        .clickable(onClickLabel = d.etiqueta) { dibujo = d }
                        .padding(3.dp)
                ) {
                    CirculoAvatar(avatar = Avatar.Dibujo(d, color, fondo), iniciales = iniciales, tamano = 52.dp)
                }
            }
        }
        Text("Color", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FilaMuestras(ColorAvatar.entries, color, { it.color }, { it.etiqueta }) { color = it }
        Text("Fondo", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FilaMuestras(FondoAvatar.entries, fondo, { it.color }, { it.etiqueta }) { fondo = it }
        Spacer(modifier = Modifier.height(8.dp))
        BotonPrincipal(
            texto = "Guardar avatar",
            onClick = { onGuardar(dibujo, color, fondo) },
            icono = Icons.Default.Check,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Fila de círculos de color para elegir uno; el elegido lleva un anillo y una marca. */
@Composable
private fun <T> FilaMuestras(opciones: List<T>, elegida: T, color: (T) -> Color, etiqueta: (T) -> String, onElegir: (T) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 10.dp)
    ) {
        opciones.forEach { o ->
            val sel = o == elegida
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(color(o))
                    .clickable(onClickLabel = etiqueta(o)) { onElegir(o) }
            ) {
                if (sel) Icon(Icons.Default.Check, contentDescription = etiqueta(o), tint = if (color(o).luminanceClara()) Color(0xFF111418) else Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private fun Color.luminanceClara(): Boolean = (0.299 * red + 0.587 * green + 0.114 * blue) > 0.6

/** Acceso al resumen semanal, en la tarjeta destacada del tema. */
@Composable
private fun TarjetaResumenPerfil(onClick: () -> Unit) {
    TarjetaDestacada(modifier = Modifier.clip(RoundedCornerShape(26.dp)).clickable(onClickLabel = "Abrir el resumen semanal", onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MosaicoIcono(IconosMonera.Calendario, fondo = coloresMonera.botonNaranja, tinte = coloresMonera.sobreBotonNaranja)
            Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text("Tu resumen semanal", style = EstilosMonera.nombre)
                Text("Aportaciones, resultado y amigos", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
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

/** Número de solicitudes pendientes, en un círculo naranja. */
@Composable
private fun Insignia(numero: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(coloresMonera.botonNaranja)
            .semantics { contentDescription = if (numero == 1) "1 solicitud" else "$numero solicitudes" }
    ) {
        Text(
            text = numero.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = coloresMonera.sobreBotonNaranja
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
            Text(text = "Lo que has comprado", style = EstilosMonera.nombre)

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
                            color = MaterialTheme.colorScheme.primary,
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
