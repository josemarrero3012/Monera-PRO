package com.josemanuel.monera.ui.components

import android.graphics.Bitmap
import com.josemanuel.monera.data.color
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.amigos.PorcentajeCripto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Avatar de otra persona a partir de su perfil público. */
@Composable
fun AvatarDe(perfil: Perfil?, foto: Bitmap?, tamano: Dp, modifier: Modifier = Modifier) {
    val avatar = perfil?.aAvatar(foto) ?: Avatar.Iniciales
    CirculoAvatar(avatar = avatar, iniciales = perfil?.iniciales.orEmpty(), tamano = tamano, modifier = modifier)
}

/** Color de la cripto, salvo las casi negras (XRP, Stellar…), que usan el color del texto para verse en modo oscuro. */
@Composable
fun colorVisible(cripto: Criptomoneda?): Color {
    val color = cripto?.color ?: MaterialTheme.colorScheme.outline
    return if (color.luminance() < 0.05f) MaterialTheme.colorScheme.onSurface else color
}

/** Etiqueta pequeña redondeada (estilo, nivel de privacidad, «NUEVO»…). */
@Composable
fun Etiqueta(
    texto: String,
    modifier: Modifier = Modifier,
    fondo: Color = MaterialTheme.colorScheme.surfaceVariant,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(shape = RoundedCornerShape(8.dp), color = fondo, contentColor = color, modifier = modifier) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/** Donut con el % de cada cripto y un texto en el centro. */
@Composable
fun DonutComposicion(
    composicion: List<PorcentajeCripto>,
    tamano: Dp,
    modifier: Modifier = Modifier,
    centro: @Composable () -> Unit = {}
) {
    val colores = composicion.map { colorVisible(it.criptomoneda) }
    val vacio = MaterialTheme.colorScheme.surfaceVariant
    val descripcion = composicion.joinToString(", ") { "${it.criptomoneda?.nombre ?: it.cripto} ${it.porcentaje} %" }
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(tamano).semantics { contentDescription = descripcion }) {
        Canvas(modifier = Modifier.size(tamano)) {
            val grosor = size.minDimension * 0.2f
            val estilo = Stroke(width = grosor)
            val inset = grosor / 2
            val area = androidx.compose.ui.geometry.Size(size.width - grosor, size.height - grosor)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            val total = composicion.sumOf { it.porcentaje }.takeIf { it > 0 }
            if (total == null) {
                drawArc(vacio, 0f, 360f, false, topLeft, area, style = estilo)
                return@Canvas
            }
            var inicio = -90f
            composicion.forEachIndexed { i, p ->
                val barrido = p.porcentaje * 360f / total
                drawArc(colores[i], inicio, barrido, false, topLeft, area, style = estilo)
                inicio += barrido
            }
        }
        centro()
    }
}

/** Leyenda del donut: punto de color, nombre y porcentaje. */
@Composable
fun LeyendaComposicion(composicion: List<PorcentajeCripto>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        composicion.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(10.dp).background(colorVisible(p.criptomoneda), CircleShape))
                Text(
                    text = p.criptomoneda?.nombre ?: p.cripto,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp).weight(1f)
                )
                Text(text = "${p.porcentaje} %", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Barra horizontal con el reparto (usada en «¿Y si…?»). */
@Composable
fun BarraComposicion(composicion: List<PorcentajeCripto>, modifier: Modifier = Modifier) {
    val colores = composicion.map { colorVisible(it.criptomoneda) }
    Row(modifier = modifier.fillMaxWidth().height(14.dp).background(Color.Transparent, RoundedCornerShape(7.dp))) {
        composicion.forEachIndexed { i, p ->
            if (p.porcentaje > 0) {
                Box(
                    modifier = Modifier
                        .weight(p.porcentaje.toFloat())
                        .height(14.dp)
                        .background(
                            colores[i],
                            when (i) {
                                0 -> RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp, topEnd = if (composicion.size == 1) 7.dp else 0.dp, bottomEnd = if (composicion.size == 1) 7.dp else 0.dp)
                                composicion.lastIndex -> RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp)
                                else -> RoundedCornerShape(0.dp)
                            }
                        )
                )
            }
        }
    }
}

private val es = Locale.forLanguageTag("es-ES")

/** "Hace 2 horas", "Ayer", "Hace 5 días" o la fecha. */
fun haceCuanto(fecha: Long, ahora: Long = System.currentTimeMillis()): String {
    val minutos = (ahora - fecha) / 60_000
    return when {
        minutos < 1 -> "Ahora mismo"
        minutos < 60 -> "Hace $minutos min"
        minutos < 24 * 60 -> (minutos / 60).let { if (it == 1L) "Hace 1 hora" else "Hace $it horas" }
        minutos < 48 * 60 -> "Ayer"
        minutos < 7 * 24 * 60 -> "Hace ${minutos / (24 * 60)} días"
        else -> SimpleDateFormat("d MMM", es).format(Date(fecha))
    }
}

fun nombreMes(fecha: Long): String = SimpleDateFormat("MMMM", es).format(Date(fecha))

fun formatearPorcentaje(valor: Double, conSigno: Boolean = true): String {
    val texto = String.format(es, "%.1f %%", kotlin.math.abs(valor))
    return if (!conSigno) texto else (if (valor >= 0) "+" else "−") + texto
}

/** Nombre del día de la semana de [java.util.Calendar.DAY_OF_WEEK], en minúscula: "lunes". */
fun nombreDia(dia: Int): String = when (dia) {
    java.util.Calendar.MONDAY -> "lunes"
    java.util.Calendar.TUESDAY -> "martes"
    java.util.Calendar.WEDNESDAY -> "miércoles"
    java.util.Calendar.THURSDAY -> "jueves"
    java.util.Calendar.FRIDAY -> "viernes"
    java.util.Calendar.SATURDAY -> "sábado"
    else -> "domingo"
}

/** Selector de pestañas con el mismo estilo que el de Comprar / Vender / Saldo inicial. */
@Composable
fun SelectorSegmentado(opciones: List<String>, seleccion: Int, onSeleccion: (Int) -> Unit, modifier: Modifier = Modifier) {
    // Rediseño: carril en forma de píldora y la opción elegida en una píldora blanca con sombra suave
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colorCarril())
            .padding(4.dp)
    ) {
        opciones.forEachIndexed { i, texto ->
            val sel = i == seleccion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(if (sel) Modifier.shadow(2.dp, RoundedCornerShape(25.dp)) else Modifier)
                    .clip(RoundedCornerShape(25.dp))
                    .background(if (sel) colorPanel() else Color.Transparent)
                    .semantics { selected = sel; role = Role.Tab }
                    .clickable { onSeleccion(i) }
            ) {
                Text(
                    text = texto,
                    fontSize = if (pantallaEstrecha()) 12.sp else 13.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}
