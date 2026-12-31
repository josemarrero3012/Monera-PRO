package com.josemanuel.monera.data

import kotlin.math.round

/** Un punto de la evolución del patrimonio. */
data class PuntoEvolucion(val instante: Long, val valor: Double)

/**
 * Cómo se explica el cambio del patrimonio en un periodo: lo que había, lo que aportaste (neto)
 * y el resultado de mercado. La rentabilidad se calcula sobre lo que ya tenías más lo que compraste, la misma cuenta
 * que «de lo comprado» desde el principio: se puede comprobar con las cifras que se ven y nunca baja del −100 %.
 */
data class DesgloseVariacion(
    val inicial: Double,
    val final: Double,
    val aportacion: Double,
    val desde: Long,
    val hasta: Long,
    private val base: Double
) {
    val variacion: Double get() = MotorFinanciero.suma(final, -inicial)
    val resultado: Double get() = MotorFinanciero.suma(variacion, -aportacion)

    /** Rentabilidad del periodo en %, o null si no había nada con lo que compararla. */
    val rentabilidad: Double? get() = MotorFinanciero.porcentaje(resultado, base)

    /** Con los importes ya redondeados: lo que se lee suma exactamente, sin un céntimo de más ni de menos. */
    fun alCentimo() = copy(inicial = centimos(inicial), final = centimos(final), aportacion = centimos(aportacion))
}

/** Lo ganado que cuadra con los otros tres importes tal como se leen. */
fun ganadoAlCentimo(inicial: Double, aportacion: Double, final: Double): Double =
    MotorFinanciero.suma(MotorFinanciero.suma(centimos(final), -centimos(inicial)), -centimos(aportacion))

private fun centimos(v: Double) = round(v * 100) / 100

fun desgloseVariacion(serie: List<PuntoEvolucion>, flujos: List<Pair<Long, Double>>): DesgloseVariacion? =
    MotorFinanciero.variacion(serie, flujos)

/**
 * Desde la primera operación: antes no había nada, así que la primera compra es una aportación y no un saldo que ya
 * se tenía. El porcentaje es sobre todo lo puesto, como el rendimiento total.
 */
fun desgloseDesdeCero(serie: List<PuntoEvolucion>, flujos: List<Pair<Long, Double>>): DesgloseVariacion? {
    if (serie.size < 2) return null
    val entradas = flujos.map { it.second }.filter { it > 0 }
    return DesgloseVariacion(0.0, serie.last().valor, flujos.sumaDecimal { it.second }, serie.first().instante, serie.last().instante,
        entradas.sumaDecimal { it })
}
