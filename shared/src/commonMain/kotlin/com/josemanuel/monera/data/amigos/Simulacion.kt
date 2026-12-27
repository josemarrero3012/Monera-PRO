package com.josemanuel.monera.data.amigos

import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.entre
import com.josemanuel.monera.data.DECIMAL_CERO
import com.josemanuel.monera.data.Decimal
import com.josemanuel.monera.data.doble
import com.josemanuel.monera.data.plus
import com.josemanuel.monera.data.times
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
    val porcentajeAmigo: Double get() = MotorFinanciero.porcentaje(MotorFinanciero.suma(conAmigo, -base), base) ?: 0.0
    val porcentajeTuyo: Double get() = MotorFinanciero.porcentaje(MotorFinanciero.suma(conTuReparto, -base), base) ?: 0.0
    val diferencia: Double get() = MotorFinanciero.suma(conAmigo, -conTuReparto)
}

private fun unidadesEn(operaciones: List<OperacionEntity>, instante: Long): Map<Criptomoneda, Double> =
    operaciones.filter { it.fecha <= instante }
        .groupBy { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }
        .mapNotNull { (cripto, ops) ->
            val unidades = MotorFinanciero.unidadesQueQuedan(ops)
            if (cripto == null || unidades <= 0) null else cripto to unidades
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
    ahora: Long
): ResultadoSimulacion? {
    val inicio = ahora - periodo.dias * 24L * 60 * 60 * 1000
    fun precioHoy(c: Criptomoneda) = monedas.find { it.id == c.idCoinGecko }?.precioActual?.takeIf { it > 0 && it.isFinite() }
    val preciosInicio = mutableMapOf<Criptomoneda, Double?>()
    suspend fun precioInicio(c: Criptomoneda) = preciosInicio.getOrPut(c) { precioEnFecha(c.idCoinGecko, inicio)?.takeIf { it > 0 && it.isFinite() } }

    // Tu reparto: el que tenías al empezar el periodo o, si aún no tenías nada, el de hoy
    val entonces = unidadesEn(operaciones, inicio)
    val repartoDeEntonces = entonces.isNotEmpty()
    val cartera = if (repartoDeEntonces) entonces else unidadesEn(operaciones, ahora)
    var base: Decimal = DECIMAL_CERO
    var propio: Decimal = DECIMAL_CERO
    for ((c, unidades) in cartera) {
        val pi = precioInicio(c)?.decimal() ?: return null
        val ph = precioHoy(c)?.decimal() ?: return null
        val inicial = unidades.decimal() * (if (repartoDeEntonces) pi else ph)
        base += inicial
        propio += (inicial * ph).entre(pi)
    }
    if (cartera.isEmpty()) {
        base = 1000L.decimal()
        propio = base
    }
    var amigo: Decimal = DECIMAL_CERO
    val peso = composicionAmigo.sumOf { it.porcentaje }.takeIf { it > 0 }?.toLong()?.decimal() ?: return null
    for (p in composicionAmigo) {
        val c = p.criptomoneda ?: return null
        val pi = precioInicio(c)?.decimal() ?: return null
        val ph = precioHoy(c)?.decimal() ?: return null
        amigo += (base * p.porcentaje.toLong().decimal() * ph).entre(peso * pi)
    }
    return ResultadoSimulacion(base.doble(), amigo.doble(), propio.doble(), repartoDeEntonces, cartera.isEmpty())
}
