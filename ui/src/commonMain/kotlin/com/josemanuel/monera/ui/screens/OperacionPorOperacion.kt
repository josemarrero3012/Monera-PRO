package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.LineaTramo
import com.josemanuel.monera.data.TipoLinea
import com.josemanuel.monera.data.instanteDePrecio
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.ui.components.OCULTO
import kotlin.math.roundToInt

/** Una operación contada en palabras: «Compra», «100,75 €», «25 dic 2026», «77.141,74 €» y «queda el 60 %». */
data class TextoLinea(
    val que: String,
    /** Lo pagado o cobrado; null si no se sabe. */
    val importe: String?,
    val cuando: String,
    /** A cuánto se compró o se vendió cada unidad, o cuántas se movieron al staking. */
    val precio: String?,
    val unidades: String?,
    /** Solo si se ha vendido una parte de esa compra dentro del tramo. */
    val queda: String?,
    val nota: String?
)

fun textoDeLinea(l: LineaTramo, cripto: Criptomoneda, inicial: Double, ocultos: Boolean): TextoLinea {
    fun euros(v: Double) = if (ocultos) "$OCULTO €" else formatearEuros(v)
    fun unidades(v: Double, simbolo: String) = if (ocultos) "$OCULTO $simbolo" else "${formatearUnidades(v)} $simbolo"
    val op = l.operacion
    val s = l.staking
    val queda = if (l.queda < 0.995 && op?.esVenta != true) "queda el ${(l.queda * 100).roundToInt()} %" else null
    // Lo que ya tenías se cuenta justo antes de que empiece el tramo, pero su día es el del tramo
    val fecha = if (l.tipo == TipoLinea.ANTES) instanteDePrecio(l.fecha) else l.fecha
    val cuando = if (op?.sinFecha() == true) "Sin fecha" else formatearFechaPatron(fecha, "d MMM yyyy")
    return when (l.tipo) {
        TipoLinea.ANTES -> TextoLinea("Lo que ya tenías", euros(inicial).takeIf { inicial >= 0.005 }, cuando, null, null, queda, null)
        TipoLinea.STAKING, TipoLinea.RECOMPENSA -> {
            val simbolo = if (s?.tipo == TipoStaking.SUBNET) cripto.simbolo else s?.simbolo ?: cripto.simbolo
            val cuantas = if (s?.tipo == TipoStaking.SUBNET) s.taoAportados ?: s.salidaCartera else s?.cantidad
            TextoLinea(
                when {
                    l.tipo == TipoLinea.RECOMPENSA -> "Recompensa de staking"
                    s?.tipo == TipoStaking.SUBNET -> "Staking en ${s.nombre}"
                    else -> "Staking"
                },
                null, cuando, null, cuantas?.takeIf { it > 0 && l.tipo == TipoLinea.STAKING }?.let { unidades(it, simbolo) }, null, null
            )
        }
        else -> TextoLinea(
            when (l.tipo) { TipoLinea.VENTA -> "Venta"; TipoLinea.SALDO_INICIAL -> "Saldo inicial"; else -> "Compra" },
            op?.importeTotal()?.takeIf { it > 0 }?.let(::euros), cuando,
            op?.precioUnidad?.takeIf { it > 0 }?.let { formatearPrecio(it) }, op?.let { unidades(it.totalUnidades, cripto.simbolo) },
            queda, op?.nota?.takeIf { it.isNotBlank() }
        )
    }
}

/** Las operaciones de un año, o lo que ya se tenía antes del tramo, con lo que han dado entre todas. */
class GrupoLineas(val titulo: String, val lineas: List<LineaTramo>) {
    val ganado: Double get() = lineas.sumOf { it.ganado }
}

/** Lo más reciente primero, por años; lo que ya se tenía, al final. */
fun gruposDe(lineas: List<LineaTramo>): List<GrupoLineas> {
    val (antes, resto) = lineas.partition { it.tipo == TipoLinea.ANTES }
    return resto.sortedByDescending { it.fecha }
        .groupBy { if (it.operacion?.sinFecha() == true) "Sin fecha" else formatearFechaPatron(it.fecha, "yyyy") }
        .map { (titulo, l) -> GrupoLineas(titulo, l) } + listOfNotNull(antes.takeIf { it.isNotEmpty() }?.let { GrupoLineas("Antes del tramo", it) })
}
