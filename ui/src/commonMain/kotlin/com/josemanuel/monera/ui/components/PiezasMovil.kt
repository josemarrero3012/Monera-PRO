package com.josemanuel.monera.ui.components

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Lo ganado o perdido por un activo: a la derecha del eje en naranja si suma, a la izquierda y hueca si resta.
 * [minimo] y [maximo] son los del conjunto (0 si no hay pérdidas o ganancias): el eje se coloca donde toque.
 */
@Composable
fun BarraDivergente(valor: Double, minimo: Double, maximo: Double, modifier: Modifier = Modifier, espera: Int = 0) {
    val rango = (maximo - minimo).takeIf { it > 0 } ?: 1.0
    val parte = parteAnimada((valor / rango).toFloat(), espera)
    val sube = paleta.ganado
    val tinta = paleta.tinta
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val p = parte()
        val eje = size.width * (-minimo / rango).toFloat()
        // Nunca menos que un punto: un cambio pequeño también se ve
        val largo = max(abs(p) * size.width, min(size.height / 2, size.width))
        val radio = CornerRadius(largo.coerceAtMost(size.height) / 2)
        if (valor >= 0) drawRoundRect(sube, Offset(eje.coerceAtMost(size.width - largo), 0f), Size(largo, size.height), radio)
        else {
            val trazo = 1.4.dp.toPx()
            drawRoundRect(
                tinta, Offset((eje - largo).coerceAtLeast(0f) + trazo / 2, trazo / 2),
                Size((largo - trazo).coerceAtLeast(0.5f), size.height - trazo), radio, style = Stroke(trazo)
            )
        }
    }
}

/** Un escalón de [Escalones]: de dónde a dónde va, su color (null: hueco) y lo que dice debajo. */
@Immutable
data class Escalon(val desde: Double, val hasta: Double, val color: Color?, val etiqueta: String, val importe: String)

/**
 * De un saldo a otro, escalón a escalón: cada columna empieza donde acabó la anterior,
 * así se ve qué parte del cambio es dinero puesto y cuál es ganancia.
 */
@Composable
fun Escalones(escalones: List<Escalon>, modifier: Modifier = Modifier, alto: Dp = 128.dp) {
    val maximo = escalones.maxOf { maxOf(it.desde, it.hasta) }.takeIf { it > 0 } ?: 1.0
    val avance = avanceEntrada(duracion = 1500, espera = 150)
    val tinta = paleta.tinta
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(alto)) {
            val hueco = 8.dp.toPx()
            val ancho = (size.width - hueco * (escalones.size - 1)) / escalones.size
            fun y(v: Double) = size.height * (1f - (v / maximo).toFloat())
            escalones.forEachIndexed { i, e ->
                val p = Frenada.transform((avance() * escalones.size - i).coerceIn(0f, 1f))
                if (p <= 0f) return@forEachIndexed
                val x = i * (ancho + hueco)
                val a = y(e.desde)
                val b = a + (y(e.hasta) - a) * p
                val arriba = min(a, b)
                val altura = max(abs(a - b), 9.dp.toPx())
                val esquina = CornerRadius(min(12.dp.toPx(), altura / 2))
                if (e.color != null) drawRoundRect(e.color, Offset(x, arriba.coerceAtMost(size.height - altura)), Size(ancho, altura), esquina)
                else drawRoundRect(
                    tinta, Offset(x + 1.dp.toPx(), arriba), Size(ancho - 2.dp.toPx(), altura), esquina,
                    style = Stroke(1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                )
                // El hilo que une el final de un escalón con el principio del siguiente
                if (i < escalones.lastIndex && p >= 1f) drawLine(tinta.copy(alpha = 0.45f), Offset(x + ancho, b), Offset(x + ancho + hueco, b), 1.4.dp.toPx())
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            escalones.forEach { e ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    TextoAjustado(e.etiqueta, EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextoAjustado(e.importe, EstilosMonera.valorPar.copy(fontSize = 14.sp))
                }
            }
        }
    }
}

/** Cuánto falta para que salte una alerta: el punto es el precio de ahora y la meta, el borde derecho. */
@Composable
fun PistaCercania(cercania: Float, modifier: Modifier = Modifier) {
    val avance = parteAnimada(cercania.coerceIn(0.04f, 1f))
    val carril = colorCarril()
    val color = paleta.puesto
    val tinta = paleta.tinta
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val r = size.height / 2
        val x = r + (size.width - 4 * r) * avance()
        drawRoundRect(carril, Offset(0f, r / 2), Size(size.width, r), CornerRadius(r))
        drawRoundRect(color, Offset(0f, r / 2), Size(x, r), CornerRadius(r))
        drawCircle(tinta, r * 0.62f, Offset(size.width - r, r), style = Stroke(1.6.dp.toPx()))
        drawCircle(tinta, r * 0.85f, Offset(x, r))
    }
}

/** Mosaico con un dato grande que lleva a su pantalla. */
@Composable
fun Mosaico(
    etiqueta: String,
    valor: String,
    icono: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fondo: Color = colorPanel(),
    /** Lo que lee el lector de pantalla cuando [extra] añade algo a la cifra. */
    descripcion: String? = null,
    extra: (@Composable () -> Unit)? = null
) {
    val toque = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .hundir(toque)
            .clip(RoundedCornerShape(Medidas.radioPanel))
            .background(fondo)
            .clickable(toque, null, onClick = onClick)
            .then(if (descripcion != null) Modifier.clearAndSetSemantics { contentDescription = descripcion } else Modifier.semantics(mergeDescendants = true) {})
            .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(valor, style = EstilosMonera.cifraMedia.copy(fontSize = 34.sp, lineHeight = 38.sp), maxLines = 1, modifier = Modifier.weight(1f))
            if (extra != null) extra() else Icon(icono, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        TextoAjustado(etiqueta, EstilosMonera.nombre.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Color de lo que se pulsa: tinta en claro y el brillo del tema en oscuro, igual en móvil y en ordenador. */
@Composable
@ReadOnlyComposable
fun colorBoton(): Color = paleta.boton

@Composable
@ReadOnlyComposable
fun sobreColorBoton(): Color = paleta.sobreBoton

/** Colores de los interruptores: encendido, del color del botón principal. */
@Composable
fun coloresInterruptor(): SwitchColors = SwitchDefaults.colors(
    checkedTrackColor = colorBoton(),
    checkedThumbColor = sobreColorBoton(),
    checkedBorderColor = colorBoton()
)

/** Pantalla sin nada todavía: una moneda, un titular corto y, si hace falta, el paso siguiente. */
@Composable
fun VacioConMoneda(titulo: String, modifier: Modifier = Modifier, nota: String? = null, ganada: Boolean = false, accion: (@Composable () -> Unit)? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 34.dp)) {
        MonedaLanzada(118.dp, ganada = ganada)
        Text(titulo, style = EstilosMonera.titulo, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp))
        if (nota != null) Text(nota, style = EstilosMonera.sub.copy(fontSize = 14.sp, lineHeight = 19.sp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        if (accion != null) {
            Spacer(Modifier.height(18.dp))
            accion()
        }
    }
}
