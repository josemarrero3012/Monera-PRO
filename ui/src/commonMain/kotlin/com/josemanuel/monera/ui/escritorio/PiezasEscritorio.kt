package com.josemanuel.monera.ui.escritorio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.theme.EstilosMonera

/** Margen lateral de las páginas de escritorio. */
internal val MARGEN = 36.dp
/** Lo que el fondo de una fila sobresale de su texto a cada lado: así el texto queda en el margen de la página. */
internal val SANGRIA_FILA = 12.dp

internal val estiloCifraTabla: TextStyle get() = EstilosMonera.valor.copy(fontSize = 15.sp)

/* ───────────────────────── Página ───────────────────────── */

/** Una sección en ordenador: título, acciones a la derecha y contenido a todo el ancho, con una lista perezosa. */
@Composable
internal fun PaginaEscritorio(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {},
    contenido: LazyListScope.(ancho: Dp) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val ancho = maxWidth - MARGEN * 2
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 48.dp)) {
            item(key = "titulo") { TituloPagina(titulo, onVolver, acciones) }
            contenido(ancho)
        }
    }
}

@Composable
internal fun TituloPagina(titulo: String, onVolver: (() -> Unit)? = null, acciones: @Composable RowScope.() -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, top = 24.dp, bottom = 18.dp).heightIn(min = 40.dp)
    ) {
        if (onVolver != null) BotonVolver(onVolver)
        Text(titulo, style = EstilosMonera.tituloGrande, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        acciones()
    }
}

@Composable
internal fun BotonVolver(onVolver: () -> Unit) {
    IconButton(onClick = onVolver, modifier = Modifier.size(40.dp).pointerHoverIcon(PointerIcon.Hand)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
    }
}

@Composable
internal fun TituloSeccion(texto: String, modifier: Modifier = Modifier, accion: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().padding(bottom = 6.dp).height(32.dp)) {
        Text(texto, style = EstilosMonera.tituloBloque.copy(fontSize = 17.sp), modifier = Modifier.weight(1f), maxLines = 1)
        accion?.invoke()
    }
}

/** Línea etiqueta y cifra, sin tarjeta, para las columnas laterales. */
@Composable
internal fun LineaCuenta(etiqueta: String, valor: String, color: Color = Color.Unspecified, fuerte: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(32.dp)) {
        Text(
            etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = if (fuerte) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(valor, style = EstilosMonera.valor.copy(fontSize = if (fuerte) 17.sp else 15.sp), color = color, maxLines = 1)
    }
}

/** Cifra con su nombre encima, para una fila de resumen. */
@Composable
internal fun CifraResumen(nombre: String, valor: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, grande: Boolean = false) {
    Column(modifier) {
        Text(nombre, style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            valor,
            style = if (grande) EstilosMonera.cifra else EstilosMonera.valor.copy(fontSize = 22.sp, lineHeight = 30.sp),
            color = color, maxLines = 1
        )
    }
}

/** Mensaje de una página sin datos. */
@Composable
internal fun TextoVacio(texto: String, modifier: Modifier = Modifier) {
    Text(texto, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/* ───────────────────────── Controles ───────────────────────── */

/** Opciones en línea a la medida de su texto. */
@Composable
internal fun Opciones(opciones: List<String>, elegida: Int, onElegir: (Int) -> Unit, modifier: Modifier = Modifier, conCarril: Boolean = true) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.then(if (conCarril) Modifier.clip(RoundedCornerShape(12.dp)).background(colorCarril()).padding(4.dp) else Modifier)
    ) {
        opciones.forEachIndexed { i, texto ->
            val sel = i == elegida
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (sel) colorPanel() else Color.Transparent)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onElegir(i) }
                    .semantics { selected = sel; role = Role.Tab }
                    .height(32.dp)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    texto, style = EstilosMonera.antetitulo, maxLines = 1,
                    color = if (sel || !conCarril) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Campo de búsqueda de 40 dp; con [enfocar] se puede escribir nada más abrir la página. */
@Composable
internal fun CampoBuscar(texto: String, onTexto: (String) -> Unit, marcador: String, modifier: Modifier = Modifier, enfocar: Boolean = false) {
    val foco = remember { FocusRequester() }
    if (enfocar) LaunchedEffect(Unit) { foco.requestFocus() }
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(colorPanel()).height(40.dp).padding(start = 13.dp, end = 4.dp)
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = suave, modifier = Modifier.size(18.dp))
        BasicTextField(
            value = texto,
            onValueChange = onTexto,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { campo ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (texto.isEmpty()) Text(marcador, style = MaterialTheme.typography.bodyMedium, color = suave, maxLines = 1)
                    campo()
                }
            },
            modifier = Modifier.weight(1f).focusRequester(foco).semantics { contentDescription = marcador }
        )
        if (texto.isNotEmpty()) {
            IconButton(onClick = { onTexto("") }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Borrar búsqueda", modifier = Modifier.size(16.dp))
            }
        }
    }
}

/* ───────────────────────── Tablas ───────────────────────── */

/**
 * Columna de una tabla. La que no tiene [ancho] ocupa lo que sobra y va a la izquierda; las demás, alineadas a la
 * derecha salvo [izquierda]. Con [valor] se puede ordenar por ella; [desde] es el ancho de tabla a partir del cual cabe.
 */
internal class Columna<T>(
    val titulo: String,
    val ancho: Dp? = null,
    val desde: Dp = 0.dp,
    val izquierda: Boolean = ancho == null,
    val valor: ((T) -> Comparable<*>?)? = null,
    val celda: @Composable (T) -> Unit
)

/** Columna por la que se ordena una tabla, y hacia dónde. */
internal class OrdenTabla(columna: String, ascendente: Boolean) {
    var columna by mutableStateOf(columna)
        private set
    var ascendente by mutableStateOf(ascendente)
        private set

    fun pulsar(titulo: String) {
        if (columna == titulo) ascendente = !ascendente else { columna = titulo; ascendente = false }
    }

    /** Las filas en este orden; las que no tienen el dato van siempre al final. */
    fun <T> aplicar(filas: List<T>, columnas: List<Columna<T>>): List<T> {
        val valor = columnas.find { it.titulo == columna }?.valor ?: return filas
        val (con, sin) = filas.partition { valor(it) != null }
        @Suppress("UNCHECKED_CAST")
        val orden = Comparator<T> { a, b -> compareValues(valor(a) as Comparable<Any>, valor(b) as Comparable<Any>) }
        return con.sortedWith(if (ascendente) orden else orden.reversed()) + sin
    }

    companion object {
        val Guardar = listSaver<OrdenTabla, Any>({ listOf(it.columna, it.ascendente) }, { OrdenTabla(it[0] as String, it[1] as Boolean) })
    }
}

@Composable
internal fun recordarOrden(columna: String, ascendente: Boolean = false): OrdenTabla =
    rememberSaveable(saver = OrdenTabla.Guardar) { OrdenTabla(columna, ascendente) }

/** Tabla dentro de una [PaginaEscritorio]: solo se componen las filas que se ven. */
internal fun <T : Any> LazyListScope.tabla(
    clave: String,
    ancho: Dp,
    columnas: List<Columna<T>>,
    filas: List<T>,
    orden: OrdenTabla,
    id: (T) -> Any,
    onFila: ((T) -> Unit)? = null
) {
    val visibles = columnas.filter { ancho >= it.desde }
    item(key = "$clave-cabecera") { CabeceraTabla(visibles, orden, Modifier.padding(horizontal = MARGEN)) }
    items(orden.aplicar(filas, columnas), key = { "$clave-${id(it)}" }) { f ->
        Column(Modifier.padding(horizontal = MARGEN - SANGRIA_FILA)) { FilaTabla(f, visibles, onFila) }
    }
}

/** La misma tabla para listas cortas, en cualquier sitio. Las filas sobresalen [SANGRIA_FILA] por cada lado. */
@Composable
internal fun <T> Tabla(columnas: List<Columna<T>>, filas: List<T>, orden: OrdenTabla, modifier: Modifier = Modifier, onFila: ((T) -> Unit)? = null) {
    BoxWithConstraints(modifier) {
        val visibles = columnas.filter { maxWidth >= it.desde }
        Column {
            CabeceraTabla(visibles, orden, Modifier.padding(horizontal = SANGRIA_FILA))
            orden.aplicar(filas, columnas).forEach { FilaTabla(it, visibles, onFila) }
        }
    }
}

@Composable
private fun <T> RowScope.Celda(c: Columna<T>, contenido: @Composable () -> Unit) {
    Box(
        contentAlignment = if (c.izquierda) Alignment.CenterStart else Alignment.CenterEnd,
        modifier = if (c.ancho == null) Modifier.weight(1f).padding(end = 12.dp) else Modifier.width(c.ancho)
    ) { contenido() }
}

@Composable
private fun <T> CabeceraTabla(columnas: List<Columna<T>>, orden: OrdenTabla, modifier: Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        columnas.forEach { c ->
            Celda(c) {
                val elegida = c.valor != null && c.titulo == orden.columna
                Text(
                    c.titulo + if (elegida) (if (orden.ascendente) " ↑" else " ↓") else "",
                    style = EstilosMonera.antetitulo,
                    color = if (elegida) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = (if (c.valor == null) Modifier else Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClickLabel = "Ordenar por ${c.titulo}") { orden.pulsar(c.titulo) }).padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun <T> FilaTabla(fila: T, columnas: List<Columna<T>>, onFila: ((T) -> Unit)?) {
    val interaccion = remember { MutableInteractionSource() }
    val encima by interaccion.collectIsHoveredAsState()
    Column {
        Divisor(Modifier.padding(horizontal = SANGRIA_FILA))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (encima && onFila != null) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f) else Color.Transparent)
                .hoverable(interaccion)
                .then(if (onFila != null) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable { onFila(fila) } else Modifier)
                .heightIn(min = 60.dp)
                .padding(horizontal = SANGRIA_FILA)
        ) { columnas.forEach { c -> Celda(c) { c.celda(fila) } } }
    }
}

/** Logo, nombre y una línea debajo: la primera columna de casi todas las tablas. */
@Composable
internal fun CeldaActivo(cripto: com.josemanuel.monera.data.Criptomoneda?, nombre: String, debajo: String?) =
    CeldaNombre({ LogoActivo(cripto, 34.dp) }, nombre, debajo)

@Composable
internal fun CeldaNombre(logo: @Composable () -> Unit, nombre: String, debajo: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        logo()
        Column {
            Text(nombre, style = EstilosMonera.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!debajo.isNullOrBlank()) {
                Text(debajo, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun Cifra(texto: String, color: Color = Color.Unspecified) = Text(texto, style = estiloCifraTabla, color = color, maxLines = 1)
