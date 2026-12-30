package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.ganadoAlCentimo
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import androidx.compose.foundation.Canvas
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.data.cuentaDesdeSiempre
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.ui.components.largoBarra
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.cuentaDeCripto
import com.josemanuel.monera.data.posicionesConEarn
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.posicionConEarn
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.viewmodel.EstadoHistorico
import kotlin.math.abs

/** Una criptomoneda en Cartera, con lo que ha hecho en el tramo que se mira. Lo que está en staking va dentro. */
@Immutable
data class FilaCuenta(
    val cripto: Criptomoneda?,
    val nombre: String,
    /** «0,1812 BTC», y «+ subnets» si parte está en ellas. Vacío en un tramo ya terminado. */
    val cantidad: String,
    val precio: Double,
    /** Lo que vale todo lo que tienes de ella al terminar el tramo: ahora, si llega hasta hoy. */
    val tienes: Double,
    val peso: Double,
    /** Lo que valía al empezar el periodo, lo que pusiste y lo que ganaste desde entonces; null si aún no se sabe. */
    val tenias: Double?,
    val pusiste: Double?,
    val ganaste: Double?,
    val rentabilidad: Double?,
    /** Cuántas operaciones hubo en el tramo; null si se mira la cuenta entera. */
    val movimientos: Int? = null
) {
    val clave: String get() = cripto?.name ?: nombre

    /** Lo que mide su barra: con la mayor de todas se saca la escala. */
    val largo: Double get() = largoBarra(tenias ?: 0.0, pusiste ?: 0.0, ganaste ?: 0.0)
    val vendida: Boolean get() = tienes < 0.005 && precio > 0
}

/** Las criptomonedas de la cartera de más a menos valor, y al final las que ya no se tienen pero dieron o quitaron algo. */
fun filasDeCuenta(
    valoracion: ValoracionCartera,
    grafica: GraficaCartera,
    /** Se mira la cuenta entera, desde la primera operación hasta ahora. */
    total: Boolean,
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    precios: PreciosEarn,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico>
): List<FilaCuenta> {
    val todas = posicionesConEarn(valoracion, stakings, precios)
    val porCripto = grafica.porActivo.associateBy { it.cripto }
    fun fila(cripto: Criptomoneda?, nombre: String, tienes: Double, precio: Double, unidades: Double): FilaCuenta {
        val delPeriodo = cripto?.let { porCripto[it] }
        // Mientras llega el histórico, lo de siempre se puede calcular con las operaciones
        val desdeSiempre = if (cripto != null && delPeriodo == null && total)
            cuentaDeCripto(cripto, operaciones, stakings, precios, precios.monedas, actualizado, historicos) else null
        val subnets = cripto != null && stakings.any { it.activo && it.criptoCartera == cripto && it.tipo == TipoStaking.SUBNET }
        return FilaCuenta(
            cripto, nombre,
            cantidad = listOfNotNull(
                "${formatearCantidad(unidades)} ${cripto?.simbolo.orEmpty()}".trim().takeIf { unidades > 0 || !subnets },
                "subnets".takeIf { subnets }
            ).joinToString(" + "),
            precio = precio, tienes = tienes,
            peso = if (valoracion.total > 0) tienes / valoracion.total * 100 else 0.0,
            tenias = delPeriodo?.inicial ?: desdeSiempre?.let { 0.0 },
            pusiste = delPeriodo?.aportacion ?: desdeSiempre?.puesto,
            ganaste = delPeriodo?.let { ganadoAlCentimo(it.inicial, it.aportacion, it.valor) } ?: desdeSiempre?.ganado,
            rentabilidad = delPeriodo?.rentabilidad ?: desdeSiempre?.rentabilidad
        )
    }
    val actuales = todas.map { p ->
        fila(p.cripto, p.cripto?.nombre ?: p.nombreGuardado, p.valor, p.precio, p.cripto?.let { posicionConEarn(it, operaciones, stakings).total } ?: p.unidades)
    }.sortedByDescending { it.tienes }
    val tenidas = actuales.mapNotNull { it.cripto }.toSet()
    // Sin precios no se sabe si una cripto se vendió entera o si le falta el suyo: solo las que constan en las operaciones
    val vendidas = (operaciones.mapNotNull { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) } + stakings.mapNotNull { it.criptoCartera })
        .distinct().filter { it !in tenidas }
        .map { c -> fila(c, c.nombre, 0.0, precios.monedas.find { it.id == c.idCoinGecko }?.precioActual ?: 0.0, 0.0) }
        .filter { it.vendida && (it.ganaste ?: 0.0).let { g -> abs(g) >= 0.005 } }
        .sortedByDescending { abs(it.ganaste ?: 0.0) }
    return actuales + vendidas
}

/** Las criptomonedas de un tramo, de la que más ha dado (o quitado) a la que menos. */
fun filasDelTramo(cuenta: GraficaCartera, operaciones: List<OperacionEntity>, tramo: Tramo, ahora: Long): List<FilaCuenta> {
    val movimientos = operacionesEn(operaciones, tramo, ahora)
    val todo = cuenta.porActivo.sumOf { it.valor }
    return cuenta.porActivo
        .filter { a -> listOf(a.inicial, a.aportacion, a.resultado, a.valor).any { abs(it) >= 0.005 } || movimientos[a.cripto] != null }
        .map { a ->
            FilaCuenta(
                a.cripto, a.cripto?.nombre ?: a.nombre, cantidad = "", precio = 1.0, tienes = a.valor,
                peso = if (todo > 0) a.valor / todo * 100 else 0.0,
                tenias = a.inicial, pusiste = a.aportacion, ganaste = ganadoAlCentimo(a.inicial, a.aportacion, a.valor), rentabilidad = a.rentabilidad,
                movimientos = movimientos[a.cripto] ?: 0
            )
        }.sortedByDescending { abs(it.ganaste ?: 0.0) }
}

/**
 * La cuenta de siempre no necesita el histórico: se sabe con las operaciones y los precios de ahora. Así se ve mientras
 * llega la gráfica y también sin conexión.
 */
fun GraficaCartera.conCuentaDeSiempre(
    total: Boolean,
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    precios: PreciosEarn,
    actualizado: Long
): GraficaCartera {
    if (desglose != null || !total) return this
    val cuenta = cuentaDesdeSiempre(operaciones, stakings, precios, precios.monedas, actualizado) { _, _ -> null } ?: return this
    val primera = operaciones.filterNot { it.sinFecha() }.minOfOrNull { it.fecha } ?: stakings.minOfOrNull { it.fechaInicio } ?: return this
    return copy(desglose = cuenta.comoDesglose(primera, actualizado))
}

/** El color de lo ganado; hueco si se perdió. Nunca verde ni rojo: esos son para los precios del mercado. */
@Composable
fun PuntoResultado(resultado: Double, modifier: Modifier = Modifier) = Punto(if (resultado < 0) null else paleta.ganado, modifier)

@Composable
fun Punto(color: Color?, modifier: Modifier = Modifier) {
    val borde = paleta.tinta
    Canvas(modifier.size(10.dp)) {
        val trazo = 1.2.dp.toPx()
        val radio = (size.minDimension - trazo) / 2
        // Ocho trozos justos: lo que falta se dibuja a trazos, como el hueco de la pila
        val trozo = 2 * PI.toFloat() * radio / 16
        if (color != null) drawCircle(color, radio)
        drawCircle(borde, radio, style = Stroke(trazo, pathEffect = if (color == null) PathEffect.dashPathEffect(floatArrayOf(trozo, trozo)) else null))
    }
}

/** «● +2.983,67 €»: lo que ha dado una cripto o una operación, con su punto. */
@Composable
fun Resultado(resultado: Double?, modifier: Modifier = Modifier, estilo: TextStyle = EstilosMonera.valorPar) {
    if (resultado == null) {
        Text("—", style = estilo, modifier = modifier.semantics { contentDescription = "Ganancia sin calcular" })
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        PuntoResultado(resultado)
        Text(if (LocalImportesOcultos.current) "$OCULTO €" else eurosConSigno(resultado), style = estilo, maxLines = 1)
    }
}
