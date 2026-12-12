package com.josemanuel.monera.data.amigos

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.remote.MonedaMercado

/** Periodos del «¿Y si…?». CoinGecko solo da precios gratis de hasta hace un año. */
enum class PeriodoSimulacion(val etiqueta: String, val hace: String, val dias: Int) {
    UN_MES("1 mes", "un mes", 30),
    SEIS_MESES("6 meses", "6 meses", 182),
    UN_ANO("1 año", "un año", 364)
}

data class ResultadoSimulacion(
    /** Dinero con el que se compara: lo que valía tu cartera al empezar el periodo (o la de hoy si aún no tenías). */
    val base: Double,
    val conAmigo: Double,
    val conTuReparto: Double,
    /** false si hace ese tiempo aún no tenías criptos y se compara con tu reparto de hoy. */
    val repartoDeEntonces: Boolean,
    /** true si no tienes criptos: se simulan 1.000 € y se comparan con no haberlos invertido. */
    val sinCartera: Boolean = false
) {
    val porcentajeAmigo: Double get() = (conAmigo / base - 1) * 100
    val porcentajeTuyo: Double get() = (conTuReparto / base - 1) * 100
    val diferencia: Double get() = conAmigo - conTuReparto
}

private fun unidadesEn(operaciones: List<OperacionEntity>, instante: Long): Map<Criptomoneda, Double> =
    operaciones.filter { it.fecha <= instante }
        .groupBy { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }
        .mapNotNull { (cripto, ops) ->
            val unidades = ops.sumOf { if (it.esVenta) -it.totalUnidades else it.totalUnidades }
            if (cripto == null || unidades <= 1e-12) null else cripto to unidades
        }.toMap()

/**
 * Compara tu dinero repartido como tu amigo frente a tu propio reparto, comprando al inicio del periodo y sin tocar nada.
 * Solo usa los porcentajes del amigo: nunca sus importes.
 */
suspend fun simular(
    operaciones: List<OperacionEntity>,
    monedas: List<MonedaMercado>,
    composicionAmigo: List<PorcentajeCripto>,
    periodo: PeriodoSimulacion,
    precioEnFecha: suspend (String, Long) -> Double?,
    ahora: Long = System.currentTimeMillis()
): ResultadoSimulacion? {
    val inicio = ahora - periodo.dias * 24L * 60 * 60 * 1000
    fun precioHoy(c: Criptomoneda) = monedas.find { it.id == c.idCoinGecko }?.precioActual
    val preciosInicio = mutableMapOf<Criptomoneda, Double?>()
    suspend fun precioInicio(c: Criptomoneda) = preciosInicio.getOrPut(c) { precioEnFecha(c.idCoinGecko, inicio) }

    // Tu reparto: el que tenías al empezar el periodo o, si aún no tenías nada, el de hoy
    val entonces = unidadesEn(operaciones, inicio)
    var base = 0.0
    var conTuReparto = 0.0
    var repartoDeEntonces = false
    if (entonces.isNotEmpty()) {
        var completo = true
        entonces.forEach { (c, u) ->
            val pi = precioInicio(c); val ph = precioHoy(c)
            if (pi == null || ph == null) completo = false else { base += u * pi; conTuReparto += u * ph }
        }
        repartoDeEntonces = completo && base > 0
    }
    if (!repartoDeEntonces) {
        val hoy = unidadesEn(operaciones, ahora)
        val valores = hoy.mapNotNull { (c, u) -> precioHoy(c)?.let { c to u * it } }
        val total = valores.sumOf { it.second }
        base = if (total > 0) total else 1000.0
        conTuReparto = 0.0
        if (total > 0) {
            valores.forEach { (c, v) ->
                val pi = precioInicio(c) ?: return null
                val ph = precioHoy(c) ?: return null
                conTuReparto += base * (v / total) / pi * ph
            }
        } else conTuReparto = base
    }

    var conAmigo = 0.0
    val sumaPct = composicionAmigo.sumOf { it.porcentaje }.takeIf { it > 0 } ?: return null
    composicionAmigo.forEach { p ->
        val c = p.criptomoneda ?: return null
        val pi = precioInicio(c) ?: return null
        val ph = precioHoy(c) ?: return null
        conAmigo += base * p.porcentaje / sumaPct / pi * ph
    }
    val sinCartera = !repartoDeEntonces && unidadesEn(operaciones, ahora).isEmpty()
    return ResultadoSimulacion(base, conAmigo, conTuReparto, repartoDeEntonces, sinCartera)
}
