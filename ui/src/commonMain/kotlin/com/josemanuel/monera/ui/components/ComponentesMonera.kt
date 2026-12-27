package com.josemanuel.monera.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.josemanuel.monera.data.FichaCripto
import com.josemanuel.monera.ui.screens.LogoCripto
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.LocalTemaMonera
import com.josemanuel.monera.ui.theme.SobreBloque
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.ui.theme.fondoDestacado
import com.josemanuel.monera.ui.theme.paleta
import kotlin.math.abs

/* ───────────────────────── Medidas y colores del rediseño ───────────────────────── */

/** Medidas comunes de las maquetas aprobadas. */
object Medidas {
    /** Margen lateral de las pantallas (13 dp en móviles estrechos, ver [margenPantalla]). */
    val margen = 20.dp
    val radioDestacada = 30.dp
    val radioPanel = 24.dp
    val alturaBoton = 54.dp
    val avatarCabecera = 42.dp
}

/** true en móviles muy estrechos (menos de 360 dp): márgenes y cifras algo menores, como en las maquetas. */
@Composable
@ReadOnlyComposable
fun pantallaEstrecha(): Boolean =
    with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } < 360.dp

@Composable
@ReadOnlyComposable
fun margenPantalla(): Dp = if (pantallaEstrecha()) 14.dp else Medidas.margen

/** Fondo de los paneles y tarjetas blancas: blanco con un tema claro, tarjeta cálida en modo oscuro. */
@Composable
@ReadOnlyComposable
fun colorPanel(): Color =
    if (LocalTemaMonera.current != null) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest

/* ───────────────────────── Privacidad de importes ───────────────────────── */

/** Si el usuario ha ocultado los importes con el ojo de Cartera (se guarda en las preferencias). */
val LocalImportesOcultos = staticCompositionLocalOf { false }

/** Cambia la preferencia de ocultar importes; la da MainActivity. */
val LocalCambiarImportesOcultos = staticCompositionLocalOf<() -> Unit> { {} }

const val OCULTO = "••••"

/** El texto, o «•••• €» si los importes están ocultos. */
@Composable
@ReadOnlyComposable
fun privado(texto: String, sufijo: String = " €"): String = if (LocalImportesOcultos.current) OCULTO + sufijo else texto

/* ───────────────────────── Formato ───────────────────────── */

/** Signo de una cifra con el menos tipográfico: «+» o «−». */
fun signo(valor: Double): String = if (valor < 0) "−" else "+"

/** Importe con signo, p. ej. «+386,40 €» o «−8,20 €». */
fun eurosConSigno(valor: Double): String =
    // Lo que se redondea a cero va sin signo: «0,00 €», no «−0,00 €»
    if (esCeroRedondeado(valor, 2)) formatearEuros(0.0) else signo(valor) + formatearEuros(abs(valor))

/** Porcentaje con signo, p. ej. «+3,19 %». */
fun porcentajeConSigno(valor: Double, decimales: Int = 2): String {
    val texto = formatearNumero(abs(valor), decimales)
    // Lo que se redondea a cero va sin signo: «0,00 %», no «−0,00 %»
    return if (esCeroRedondeado(valor, decimales)) "$texto %" else signo(valor) + texto + " %"
}

/** true si [valor] se ve como 0 con [decimales] cifras (p. ej. −0,004 con 2). */
fun esCeroRedondeado(valor: Double, decimales: Int = 2): Boolean {
    var limite = 0.5
    repeat(decimales) { limite /= 10 }
    return abs(valor) < limite
}

@Composable
@ReadOnlyComposable
fun colorCambio(valor: Double): Color = when {
    esCeroRedondeado(valor) -> MaterialTheme.colorScheme.onSurfaceVariant // Sin cambio: color neutro
    valor < 0 -> coloresMonera.perdida
    else -> coloresMonera.ganancia
}

/* ───────────────────────── Móvil u ordenador ───────────────────────── */

/** Dónde se pinta un componente: a pantalla completa en el móvil o, en ordenador, en una página o en un diálogo. */
enum class Marco { MOVIL, PAGINA, DIALOGO }

val LocalMarco = staticCompositionLocalOf { Marco.MOVIL }

/** Alto y forma de los botones principales: una píldora para el pulgar o, en ordenador, uno más bajo. */
@Composable
@ReadOnlyComposable
fun alturaBoton(): Dp = if (LocalMarco.current == Marco.MOVIL) Medidas.alturaBoton else 44.dp

@Composable
@ReadOnlyComposable
fun formaBoton(): Shape = if (LocalMarco.current == Marco.MOVIL) CircleShape else RoundedCornerShape(12.dp)

/* ───────────────────────── Cabecera ───────────────────────── */

/**
 * Cabecera de pantalla del rediseño: volver (opcional), un elemento inicial (logo de la cripto),
 * el título en Outfit y las acciones a la derecha.
 */
@Composable
fun CabeceraPantalla(
    titulo: String,
    onVolver: (() -> Unit)?,
    modifier: Modifier = Modifier,
    grande: Boolean = false,
    inicio: (@Composable () -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    val margen = margenPantalla()
    // Un diálogo se cierra con la X de la derecha; una pantalla, con la flecha
    val enDialogo = LocalMarco.current == Marco.DIALOGO
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(start = if (onVolver != null && !enDialogo) margen - 9.dp else margen, end = margen - 7.dp, top = 4.dp, bottom = 6.dp)
    ) {
        if (onVolver != null && !enDialogo) {
            IconButton(onClick = onVolver, modifier = Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        }
        inicio?.invoke()
        Text(
            text = titulo,
            style = if (grande) EstilosMonera.tituloGrande else EstilosMonera.titulo,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (grande) 3.dp else 0.dp)
        )
        acciones()
        if (onVolver != null && enDialogo) {
            IconButton(onClick = onVolver, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar")
            }
        }
    }
}

/** Botón redondo de icono para la cabecera (historial, filtro, tema…). */
@Composable
fun BotonIcono(icono: ImageVector, descripcion: String, onClick: () -> Unit, tinte: Color = Color.Unspecified) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            icono,
            contentDescription = descripcion,
            tint = if (tinte == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tinte,
            modifier = Modifier.size(22.dp)
        )
    }
}

/* ───────────────────────── Tarjetas y paneles ───────────────────────── */

/**
 * Bloque de color de una pantalla: liso y con la tinta encima, como en la web. Con [invertido] usa el tono de Earn.
 * En ordenador sigue el degradado Aurora.
 */
@Composable
fun TarjetaDestacada(
    modifier: Modifier = Modifier,
    invertido: Boolean = false,
    relleno: PaddingValues = PaddingValues(horizontal = if (pantallaEstrecha()) 14.dp else 19.dp, vertical = 17.dp),
    contenido: @Composable ColumnScope.() -> Unit
) {
    if (LocalMarco.current != Marco.MOVIL) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .fondoDestacado(RoundedCornerShape(Medidas.radioDestacada), invertido)
                .padding(relleno),
            content = contenido
        )
        return
    }
    SobreBloque {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Medidas.radioDestacada))
                .background(if (invertido) paleta.suelo else paleta.campo)
                .padding(relleno),
            content = contenido
        )
    }
}

/** Panel blanco redondeado para filas de datos («Tu posición», «Mercado»…). */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = colorPanel(),
    contenido: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Medidas.radioPanel))
            .background(color)
            .padding(horizontal = 16.dp, vertical = 3.dp),
        content = contenido
    )
}

/** Línea fina entre las filas de un panel o de una lista. */
@Composable
fun Divisor(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

/** Fila etiqueta-valor de un panel. Con [onClick] se puede pulsar; [inicio] va antes de la etiqueta (un punto, un logo…). */
@Composable
fun FilaPar(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    colorValor: Color = Color.Unspecified,
    inicio: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    altoMinimo: Dp = 46.dp
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = altoMinimo)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp)
    ) {
        inicio?.invoke()
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(text = valor, style = EstilosMonera.valorPar, color = colorValor, maxLines = 1)
    }
}

/** Fila de opción con icono, texto, una nota opcional a la derecha y flecha (Perfil). */
@Composable
fun FilaOpcion(
    icono: ImageVector,
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    nota: String? = null,
    tinteIcono: Color = MaterialTheme.colorScheme.onSurface,
    extra: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        Icon(icono, contentDescription = null, tint = tinteIcono, modifier = Modifier.size(19.dp))
        Text(text = texto, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
        extra?.invoke()
        if (nota != null) {
            Text(text = nota, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Título de sección con una acción opcional a la derecha («Historial ›»). */
@Composable
fun TituloBloque(
    texto: String,
    modifier: Modifier = Modifier,
    arriba: Dp = 18.dp,
    accion: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(start = 3.dp, end = 3.dp, top = arriba, bottom = 6.dp)
    ) {
        Text(text = texto, style = EstilosMonera.tituloBloque, modifier = Modifier.weight(1f))
        accion?.invoke()
    }
}

/** Enlace de texto con icono pequeño, en el color principal del tema. */
@Composable
fun EnlaceAccion(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 32.dp)
            .padding(horizontal = 4.dp)
    ) {
        Text(text = texto, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
    }
}

/** Cuadrado redondeado con un icono, en el tono secundario del tema (Earn, resumen…). */
@Composable
fun MosaicoIcono(icono: ImageVector, modifier: Modifier = Modifier, fondo: Color = MaterialTheme.colorScheme.secondaryContainer, tinte: Color = MaterialTheme.colorScheme.secondary) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
    ) {
        Icon(icono, contentDescription = null, tint = tinte, modifier = Modifier.size(21.dp))
    }
}

/* ───────────────────────── Selectores ───────────────────────── */

/** Selector de periodos de una gráfica (24 h · 7 días · 1 mes · 1 año) dentro de una tarjeta destacada. */
@Composable
fun SelectorPeriodo(opciones: List<String>, seleccion: Int, onSeleccion: (Int) -> Unit, modifier: Modifier = Modifier) {
    val posicion = posicionPildora(seleccion)
    val tinta = MaterialTheme.colorScheme.onSurface
    val sobre = if (paleta.oscura) MaterialTheme.colorScheme.background else Color.White
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val ancho = size.width / opciones.size
                drawRoundRect(tinta, Offset(ancho * posicion(), 0f), Size(ancho, size.height), CornerRadius(size.height / 2))
            }
    ) {
        opciones.forEachIndexed { i, texto ->
            val sel = i == seleccion
            val color by animateColorAsState(if (sel) sobre else tinta)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(CircleShape)
                    .semantics { selected = sel; role = Role.Tab }
                    .clickable { onSeleccion(i) }
            ) {
                TextoAjustado(
                    texto,
                    LocalTextStyle.current.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                    Modifier.padding(horizontal = 2.dp),
                    color
                )
            }
        }
    }
}

/* ───────────────────────── Cifras y cambios ───────────────────────── */

/** Cambio monetario y porcentual con la flecha de tendencia, en verde o rojo: «↗ +386,40 € (+3,19 %)». */
@Composable
fun TextoCambio(
    euros: Double?,
    porcentaje: Double?,
    modifier: Modifier = Modifier,
    ocultarEuros: Boolean = false
) {
    val referencia = euros ?: porcentaje ?: 0.0
    val color = colorCambio(referencia)
    val texto = buildList {
        if (euros != null) add(if (ocultarEuros) OCULTO else eurosConSigno(euros))
        if (porcentaje != null) add(if (euros != null) "(${porcentajeConSigno(porcentaje)})" else porcentajeConSigno(porcentaje))
    }.joinToString("  ")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        Icon(if (referencia < 0) IconosMonera.Baja else IconosMonera.Sube, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(text = texto, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"))
    }
}

/** Punto pequeño que indica que los precios están al día, con la hora de la última actualización. */
@Composable
fun IndicadorActualizado(texto: String, modifier: Modifier = Modifier, activo: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = modifier) {
        val color = if (activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text = texto, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/* ───────────────────────── Filas de activos ───────────────────────── */

/**
 * Fila compacta de un activo: logo, nombre y subtítulo a la izquierda; minigráfica opcional;
 * valor y detalle (variación o peso) a la derecha; y un elemento final opcional (estrella, flecha).
 */
@Composable
fun FilaActivo(
    logo: @Composable () -> Unit,
    titulo: String,
    subtitulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    detalle: String? = null,
    colorDetalle: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    minigrafica: List<Double>? = null,
    colorGrafica: Color = coloresMonera.ganancia,
    anchoValor: Dp = 84.dp,
    onClick: (() -> Unit)? = null,
    final: (@Composable () -> Unit)? = null,
    rellenoLateral: Dp = 3.dp,
    /** Parte del total (de 0 a 1): dibuja una barra a escala en el sitio de la minigráfica. */
    parte: Float? = null
) {
    val estrecha = pantallaEstrecha()
    // Con la letra grande o un importe enorme, el sitio de la minigráfica es para el nombre y las cifras
    val grande = letraGrande()
    val adorno = !grande && valor.length <= 14
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (estrecha) 8.dp else 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = rellenoLateral, vertical = 6.dp)
    ) {
        logo()
        Column(modifier = Modifier.weight(1f)) {
            Text(text = titulo, style = EstilosMonera.nombre.copy(fontSize = if (estrecha) 15.sp else 16.sp), maxLines = if (grande) 2 else 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitulo, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (parte != null && adorno) {
            val crecida = parteAnimada(parte)
            val color = paleta.puesto
            val carril = colorCarril()
            Box(
                Modifier.width(if (estrecha) 38.dp else 72.dp).height(10.dp).drawBehind {
                    val r = CornerRadius(size.height / 2)
                    drawRoundRect(carril, cornerRadius = r)
                    drawRoundRect(color, size = Size((size.width * crecida()).coerceAtLeast(size.height), size.height), cornerRadius = r)
                }
            )
        } else if (minigrafica != null && minigrafica.size >= 2 && adorno) {
            GraficaLinea(
                valores = minigrafica,
                color = colorGrafica,
                grosorLinea = 1.6.dp,
                modifier = Modifier
                    .width(if (estrecha) 38.dp else 56.dp)
                    .height(28.dp)
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = anchoValor, max = maxOf(anchoValor, if (estrecha) 128.dp else 156.dp))) {
            TextoAjustado(valor, EstilosMonera.valor.copy(fontSize = if (estrecha) 15.sp else 17.sp))
            if (detalle != null) {
                Text(text = detalle, style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = colorDetalle, maxLines = 1)
            }
        }
        final?.invoke()
    }
}

/** Logo de una cripto o, si no se conoce, un círculo gris. */
@Composable
fun LogoActivo(cripto: FichaCripto?, tamano: Dp = 36.dp) {
    if (cripto != null) {
        LogoCripto(cripto = cripto, tamano = tamano)
    } else {
        Box(modifier = Modifier.size(tamano).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
    }
}

/* ───────────────────────── Botones ───────────────────────── */

/**
 * Botón principal en forma de píldora (54 dp) de tinta, como en la web: texto a la izquierda e icono a la derecha.
 * El secundario es blanco con borde. En ordenador conserva el color profundo del tema.
 */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = Icons.Default.Add,
    secundario: Boolean = false,
    activo: Boolean = true
) {
    // En ordenador, a la medida del ratón: más bajo y con el texto y el icono juntos en el centro
    val movil = LocalMarco.current == Marco.MOVIL
    val interaccion = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = activo,
        shape = formaBoton(),
        interactionSource = interaccion,
        color = when {
            secundario -> colorPanel()
            else -> colorBoton()
        },
        contentColor = when {
            secundario -> if (movil) paleta.tinta else MaterialTheme.colorScheme.primary
            else -> sobreColorBoton()
        },
        border = if (secundario) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = modifier
            .hundir(interaccion)
            .height(alturaBoton())
            .alpha(if (activo) 1f else 0.45f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (icono != null && movil) Arrangement.SpaceBetween else Arrangement.Center,
            modifier = Modifier.padding(horizontal = if (pantallaEstrecha()) 13.dp else 19.dp)
        ) {
            Text(
                text = texto,
                style = EstilosMonera.boton,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (icono != null) Modifier.weight(1f, fill = false) else Modifier
            )
            if (icono != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(icono, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Acción de solo icono al lado de un botón principal, del mismo alto (la campana del detalle de una cripto). */
@Composable
fun BotonRedondo(icono: ImageVector, descripcion: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val toque = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .hundir(toque, 0.9f)
            .size(alturaBoton())
            .clip(CircleShape)
            .background(colorPanel())
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(toque, null, role = Role.Button, onClick = onClick)
    ) {
        Icon(icono, contentDescription = descripcion, tint = paleta.tinta, modifier = Modifier.size(22.dp))
    }
}

/** Dato con su color: el punto dice a qué parte de la barra o de la pila se refiere (hueco: lo que falta). */
@Composable
fun DatoConPunto(etiqueta: String, valor: String, color: Color?, modifier: Modifier = Modifier) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.size(10.dp).clip(CircleShape)
                    .then(if (color != null) Modifier.background(color) else Modifier)
                    .border(1.2.dp, paleta.tinta, CircleShape)
            )
            Text(etiqueta, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Text(valor, style = EstilosMonera.valor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Barra de botones fija bajo el contenido (no flota encima: así nunca tapa la lista).
 * Se pone después de la lista, que debe ocupar el resto con weight(1f).
 */
@Composable
fun PieAcciones(
    modifier: Modifier = Modifier,
    /** Lo que hay que saber antes de pulsar. Va aquí y no en el formulario porque el teclado lo taparía. */
    aviso: @Composable (ColumnScope.() -> Unit)? = null,
    contenido: @Composable RowScope.() -> Unit
) {
    val margen = margenPantalla()
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = margen, end = margen, top = 10.dp, bottom = 12.dp)
    ) {
        aviso?.invoke(this)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
            content = contenido
        )
    }
}

/* ───────────────────────── Secciones desplegables ───────────────────────── */

/** Fila que abre y cierra una sección («Estadísticas», «Comisión y nota»…) con su contenido animado debajo. */
@Composable
fun SeccionDesplegable(
    titulo: String,
    abierta: Boolean,
    onCambio: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .clickable(onClickLabel = if (abierta) "Ocultar" else "Mostrar") { onCambio(!abierta) }
                .padding(vertical = 10.dp)
        ) {
            Text(text = titulo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Icon(
                if (abierta) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(visible = abierta, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(content = contenido)
        }
    }
}

/* ───────────────────────── Hojas inferiores ───────────────────────── */

/**
 * Hoja inferior de detalle o confirmación: asa, título con botón de cerrar y contenido.
 * Dentro, los paneles van sobre el color de fondo ([colorPanelHoja]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaInferior(
    titulo: String,
    onCerrar: () -> Unit,
    desplazable: Boolean = true,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val margen = margenPantalla()
    val interior: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (desplazable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(start = margen, end = margen, bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Text(text = titulo, style = EstilosMonera.tituloBloque, modifier = Modifier.weight(1f))
                IconButton(onClick = onCerrar, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
            }
            contenido()
        }
    }
    // En ordenador no hay hojas que suban desde abajo: es una ventana centrada
    if (LocalMarco.current != Marco.MOVIL) {
        Dialog(onDismissRequest = onCerrar) {
            Surface(shape = RoundedCornerShape(20.dp), color = colorPanel(), modifier = Modifier.widthIn(max = 480.dp)) {
                Box(Modifier.padding(top = 14.dp)) { interior() }
            }
        }
        return
    }
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = estado,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colorPanel(),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 11.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) { interior() }
}

/** Color de los paneles dentro de una hoja inferior: el fondo de la app, para que se distingan de la hoja. */
@Composable
@ReadOnlyComposable
fun colorPanelHoja(): Color = MaterialTheme.colorScheme.background

/** Aviso suave dentro de un formulario (saldo disponible después…). */
@Composable
fun AvisoSuave(texto: String, modifier: Modifier = Modifier, error: Boolean = false) {
    val fondo = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val color = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary
    Text(
        text = texto,
        color = color,
        fontSize = 13.sp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(fondo)
            .padding(13.dp)
    )
}

/**
 * Fondo del carril de los selectores segmentados y de los botones suaves: el texto al 5 % sobre el fondo.
 * En modo oscuro eso daba casi el color de las tarjetas y se perdía; ahí es el texto al 10 % sobre la tarjeta,
 * más claro que ella, para que se vea tanto sobre el fondo como dentro de un panel.
 */
@Composable
@ReadOnlyComposable
fun colorCarril(): Color =
    if (LocalTemaMonera.current != null) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f).compositeOver(MaterialTheme.colorScheme.background)
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f).compositeOver(MaterialTheme.colorScheme.surfaceContainerHighest)
