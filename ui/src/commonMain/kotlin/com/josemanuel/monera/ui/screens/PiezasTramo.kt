package com.josemanuel.monera.ui.screens

import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeOut
import com.josemanuel.monera.ui.components.Frenada
import androidx.compose.animation.expandVertically
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import com.josemanuel.monera.ui.components.movimientoReducido
import androidx.compose.runtime.SideEffect
import com.josemanuel.monera.ui.components.tenias
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.DIA_MS
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.ui.components.DatoDelDia
import com.josemanuel.monera.ui.components.GraficaCuenta
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LocalCambiarImportesOcultos
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.PilaMonedas
import com.josemanuel.monera.ui.components.TextoAjustado
import com.josemanuel.monera.ui.components.altoPila
import com.josemanuel.monera.ui.components.letraGrande
import com.josemanuel.monera.ui.components.pantallaEstrecha
import com.josemanuel.monera.ui.components.partesPila
import com.josemanuel.monera.ui.components.porHoras
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Una parte de la cuenta: su disco, su nombre y su importe. La pila, los renglones y las cifras dicen lo mismo. */
internal class ParteCuenta(val color: Color?, val etiqueta: String, val importe: Double, val nota: String?, val leer: String)

/** De arriba abajo, como en la pila: lo ganado, lo puesto y lo que ya tenías (si había algo). */
@Composable
internal fun partesDe(palabras: PalabrasCuenta, desglose: DesgloseVariacion): List<ParteCuenta> {
    val p = paleta
    val d = desglose.alCentimo()
    return listOfNotNull(
        ParteCuenta(if (d.resultado < 0) null else p.ganado, palabras.ganado, abs(d.resultado), textoRentabilidad(desglose.rentabilidad, palabras.total), palabras.ganado),
        ParteCuenta(p.puesto, palabras.puesto, abs(d.aportacion), null, palabras.puesto),
        palabras.inicio?.let { ParteCuenta(p.tenias, it, d.inicial, null, "$it tenías") }
    )
}

@Composable
internal fun importeOculto(v: Double): String = if (LocalImportesOcultos.current) "$OCULTO €" else formatearEuros(v)

/** «Tienes» o «El 30 abr 2026 tenías», con el ojo que oculta los importes. */
@Composable
fun TituloConOjo(texto: String, estilo: TextStyle = EstilosMonera.antetitulo, modifier: Modifier = Modifier) {
    val ocultos = LocalImportesOcultos.current
    val cambiar = LocalCambiarImportesOcultos.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(Medidas.radioPieza))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClickLabel = if (ocultos) "Mostrar importes" else "Ocultar importes", onClick = cambiar)
            // VoiceOver y TalkBack dicen además si los importes están ocultos ahora
            .clearAndSetSemantics {
                contentDescription = "$texto, ${if (ocultos) "mostrar" else "ocultar"} importes"
                stateDescription = if (ocultos) "Importes ocultos" else "Importes visibles"
            }
            .heightIn(min = 32.dp)
    ) {
        Text(texto, style = estilo)
        Icon(if (ocultos) IconosMonera.OjoTachado else IconosMonera.Ojo, contentDescription = null, modifier = Modifier.size(17.dp))
    }
}

/** La cuenta en el móvil: renglones a la izquierda y, a la derecha, las mismas partes en monedas a escala. */
@Composable
fun CuentaConPila(palabras: PalabrasCuenta, d: DesgloseVariacion, alInstante: Boolean, modifier: Modifier = Modifier) {
    val partes = partesDe(palabras, d).reversed()
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).padding(bottom = 4.dp)) {
            // Si antes no tenías nada no hay cifra que dar, solo desde cuándo se cuenta
            if (palabras.inicio == null) Text(palabras.tramo, style = EstilosMonera.sub.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            partes.forEach { Renglon(it) }
        }
        PilaMonedas(
            puesto = d.aportacion, ganado = d.resultado, tenias = d.inicial,
            ancho = if (pantallaEstrecha()) 74.dp else 88.dp, monedas = 6, alInstante = alInstante
        )
    }
}

@Composable
private fun Renglon(parte: ParteCuenta) {
    val importe = importeOculto(parte.importe)
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val nota: @Composable () -> Unit = {
        if (parte.nota != null) Text(parte.nota, style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave, maxLines = if (letraGrande()) 2 else 1)
    }
    val leido = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = listOfNotNull(parte.leer, importe, parte.nota).joinToString(", ") }
    if (letraGrande()) Column(leido) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Punto(parte.color)
            Text(parte.etiqueta, style = EstilosMonera.sub.copy(fontSize = 14.sp))
        }
        TextoAjustado(importe, EstilosMonera.valorPar)
        nota()
    } else Column(leido, horizontalAlignment = Alignment.End) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Punto(parte.color)
            Text(parte.etiqueta, style = EstilosMonera.sub.copy(fontSize = 14.sp, lineHeight = 20.sp), maxLines = 1, softWrap = false)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { TextoAjustado(importe, EstilosMonera.valorPar) }
        }
        nota()
    }
}

/**
 * La cuenta en el ordenador: una pila grande y cada cifra unida con un hilo a su parte. No hace falta leyenda.
 */
@Composable
fun PilaConCifras(palabras: PalabrasCuenta, d: DesgloseVariacion, alInstante: Boolean, modifier: Modifier = Modifier, ancho: Dp = 134.dp, monedas: Int = 9) {
    val partes = partesDe(palabras, d)
    val pila = partesPila(d.inicial, d.aportacion, d.resultado, monedas)
    val alto = altoPila(ancho, monedas)
    val paso = (altoPila(ancho, monedas) - altoPila(ancho, 0)) / monedas
    val cara = altoPila(ancho, 0)
    // A qué altura de la pila está el centro de cada parte, contando desde el suelo
    val centros = listOfNotNull(
        if (d.resultado < 0) (pila.cima + pila.antes) / 2 else (pila.base + pila.cima) / 2,
        if (d.aportacion < 0) pila.blancas * 0.8f else (pila.blancas + pila.base) / 2,
        (pila.blancas / 2).takeIf { palabras.inicio != null }
    ).map { alto - cara / 2 - paso * it }
    val tinta = paleta.tinta
    val xCifras = ancho + 44.dp
    // De la altura de cada parte a la de su cifra: se sabe al medir y se dibuja después
    val hilos = remember { mutableStateOf(emptyList<Offset>()) }
    Layout(
        modifier = modifier.fillMaxWidth().drawBehind {
            val x0 = (ancho + 5.dp).toPx()
            hilos.value.forEach { (enPila, enCifra) ->
                val hilo = Path().apply { moveTo(x0, enPila); lineTo(x0 + 12.dp.toPx(), enPila); lineTo(x0 + 26.dp.toPx(), enCifra); lineTo(x0 + 34.dp.toPx(), enCifra) }
                drawPath(hilo, tinta.copy(alpha = 0.75f), style = Stroke(1.2.dp.toPx()))
            }
        },
        content = {
            PilaMonedas(puesto = d.aportacion, ganado = d.resultado, tenias = d.inicial, ancho = ancho, monedas = monedas, alInstante = alInstante)
            partes.forEach { parte ->
                val importe = importeOculto(parte.importe)
                Column(Modifier.clearAndSetSemantics { contentDescription = listOfNotNull(parte.leer, importe, parte.nota).joinToString(", ") }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Punto(parte.color)
                        Text(parte.etiqueta, style = EstilosMonera.sub.copy(fontSize = 14.sp), maxLines = 1)
                    }
                    TextoAjustado(importe, EstilosMonera.cifraMedia.copy(fontSize = 25.sp, lineHeight = 30.sp))
                    if (parte.nota != null) Text(parte.nota, style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"))
                }
            }
        }
    ) { medibles, r ->
        val moneda = medibles[0].measure(Constraints())
        val libre = Constraints(maxWidth = max(0, r.maxWidth - xCifras.roundToPx()))
        val cifras = medibles.drop(1).map { it.measure(libre) }
        val hueco = 14.dp.roundToPx()
        val total = max(moneda.height, cifras.sumOf { it.height } + hueco * (cifras.size - 1))
        val sobre = total - moneda.height
        // Cada cifra a la altura de su parte, sin pisar a la de encima ni salirse por abajo
        val y = IntArray(cifras.size)
        cifras.forEachIndexed { i, c -> y[i] = max((centros[i].toPx() + sobre - c.height / 2f).roundToInt(), if (i == 0) 0 else y[i - 1] + cifras[i - 1].height + hueco) }
        var tope = total
        for (i in cifras.indices.reversed()) { y[i] = min(y[i], tope - cifras[i].height); tope = y[i] - hueco }
        hilos.value = cifras.mapIndexed { i, c -> Offset(centros[i].toPx() + sobre, y[i] + c.height / 2f) }
        layout(r.maxWidth, total) {
            moneda.place(0, sobre)
            cifras.forEachIndexed { i, c -> c.place(xCifras.roundToPx(), y[i]) }
        }
    }
}

/** «El saldo subió…, pero perdiste dinero.» y otros avisos de la cuenta. El lector de pantalla lo dice cuando aparece. */
@Composable
fun FraseDeLaCuenta(texto: String?, modifier: Modifier = Modifier, espera: Int = 0) {
    // La última sigue escrita mientras se cierra su hueco
    val ultima = remember { mutableStateOf(texto) }
    if (texto != null) SideEffect { ultima.value = texto }
    val quieto = movimientoReducido()
    // La que había al cambiar: un movimiento empezado no cambia de ritmo
    val pausa = remember(texto != null) { espera }
    // Se abre sitio poco a poco: de golpe, la gráfica saltaría bajo el dedo que la acaba de soltar
    AnimatedVisibility(
        texto != null,
        enter = if (quieto) EnterTransition.None else expandVertically(tween(280, pausa, Frenada)) + fadeIn(tween(280, pausa)),
        exit = if (quieto) ExitTransition.None else shrinkVertically(tween(220, easing = Frenada)) + fadeOut(tween(120))
    ) {
        Text(
            texto ?: ultima.value.orEmpty(), style = EstilosMonera.sub.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

/** Una acción sobre el tramo, con su icono: «Quitar tramo», «Ampliar», «Fechas». */
@Composable
fun AccionTramo(texto: String, icono: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 9.dp)
    ) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(17.dp))
        Text(texto, style = EstilosMonera.antetitulo, maxLines = 1, softWrap = false)
    }
}

/** La gráfica de Cartera, igual en el móvil y en el ordenador salvo por la altura, los márgenes y el eje de los euros. */
@Composable
fun GraficaDeCartera(vista: VistaCartera, estado: EstadoTramo, alto: Dp, margen: Dp, modifier: Modifier = Modifier, anchoEje: Dp = 0.dp) {
    val dibujo = vista.dibujo ?: return
    val calculo = vista.calculo
    val ahora = calculo.ahora
    val ocultos = LocalImportesOcultos.current
    val p = paleta
    val corto = porHoras(vista.desde, vista.hasta) || vista.b - vista.a < 9 * DIA_MS
    val esteAnio = formatearFechaPatron(ahora, "yyyy")
    // Si un extremo no es de este año, los dos llevan el suyo, como en el título
    val conAnio = listOf(vista.a, vista.b).any { formatearFechaPatron(it, "yyyy") != esteAnio }
    fun dia(t: Long, conHora: Boolean): String {
        val anio = if (conAnio || formatearFechaPatron(t, "yyyy") != esteAnio) " yyyy" else ""
        return formatearFechaPatron(t, "d MMM$anio" + if (conHora) ", HH:mm" else "")
    }
    GraficaCuenta(
        dibujo, vista.desde, vista.hasta, vista.a, vista.b,
        onTramo = { a, b, acabado -> estado.mover(a, b, acabado, vista.desde, vista.hasta, ahora) },
        alto = alto, margen = margen, modifier = modifier, quieta = vista.quieta || estado.moviendo, anchoEje = anchoEje, ocultos = ocultos,
        fecha = { t, principio ->
            when {
                !principio && t >= ahora -> "hoy"
                // La hora solo cuando el extremo no es un día entero
                else -> dia(t, corto && if (principio) instanteLocal(diaLocal(t)) != t else finDelDia(t) != t)
            }
        },
        // El importe es el de la cuenta que se ve; el de la gráfica, entre dos puntos, puede variar un poco
        descripcion = { t, principio, valor ->
            val importe = vista.cuenta.desglose?.let { if (principio) it.inicial else it.final } ?: valor
            "${formatearFechaPatron(t, "d MMMM yyyy")}, ${if (ocultos) "importe oculto" else formatearEuros(importe)}"
        },
        datos = { t ->
            // Desde la primera operación: es lo que se tenía ese día, no lo que se eligió
            val d = calculo.primera?.let { calculo.cuenta(Tramo(it, t)).desglose?.alCentimo() }
            if (d == null || ocultos) null
            else dia(t, porHoras(vista.desde, vista.hasta)) to listOf(
                DatoDelDia("Tenías", formatearEuros(d.final)),
                DatoDelDia(if (d.aportacion < 0) "Habías sacado" else "Habías puesto", formatearEuros(abs(d.aportacion)), p.puesto),
                DatoDelDia(if (d.resultado < 0) "Perdías" else "Ganabas", formatearEuros(abs(d.resultado)), p.ganado.takeIf { d.resultado >= 0 }, hueco = d.resultado < 0)
            )
        }
    )
}
