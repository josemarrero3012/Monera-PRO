package com.josemanuel.monera.data

import com.josemanuel.monera.data.remote.MonedaMercado

/** Posición actual del usuario en una criptomoneda, calculada a partir de sus operaciones. */
data class Posicion(
    val cripto: Criptomoneda?,
    val nombreGuardado: String,
    val unidades: Double,
    val precio: Double
) {
    val valor: Double get() = MotorFinanciero.producto(unidades, precio)
}

private const val UNIDADES_MINIMAS = 0.0
const val SIETE_DIAS_MS = 7L * 24 * 60 * 60 * 1000

private fun unidadesNetas(operaciones: List<OperacionEntity>): Double =
    MotorFinanciero.unidadesNetas(operaciones)

/**
 * Agrupa las operaciones por criptomoneda y calcula las unidades que el usuario conserva.
 * El valor se calcula con el precio de mercado; si aún no ha llegado, con el precio de la última operación.
 */
fun calcularPosiciones(
    operaciones: List<OperacionEntity>,
    monedas: List<MonedaMercado>
): List<Posicion> =
    operaciones
        .groupBy { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda)?.name ?: it.nombreCriptomoneda.uppercase() }
        .mapNotNull { (nombre, ops) ->
            val unidades = unidadesNetas(ops)
            if (unidades <= UNIDADES_MINIMAS) return@mapNotNull null
            val cripto = Criptomoneda.desdeNombreGuardado(nombre)
            val precioMercado = monedas.find { it.id == cripto?.idCoinGecko }?.precioActual
            val precio = precioMercado ?: ops.filter { it.precioUnidad > 0 }.maxWithOrNull(compareBy({ it.fecha }, { it.id }))?.precioUnidad ?: 0.0
            Posicion(cripto = cripto, nombreGuardado = nombre, unidades = unidades, precio = precio)
        }
        .sortedByDescending { it.valor }

/**
 * Coste de una posición por el método del coste medio: lo que te han costado las unidades que conservas,
 * y lo que ganaste o perdiste en las ventas (ganancia realizada). Las comisiones cuentan como coste.
 */
data class CostePosicion(
    val unidades: Double,
    val coste: Double,
    val gananciaRealizada: Double,
    val hayVentas: Boolean,
    val baseConocida: Boolean = true,
    val ventasCompletas: Boolean = true
) {
    val costeMedio: Double? get() = if (baseConocida && unidades > UNIDADES_MINIMAS && coste > 0) coste.decimal().entre(unidades.decimal()).toDouble() else null

    /** Ganancia o pérdida latente (sin vender) al precio dado. null si no se conoce el coste. */
    fun gananciaLatente(precio: Double): Double? = if (costeMedio == null) null else (unidades.decimal() * precio.decimal() - coste.decimal()).toDouble()
}

/** Calcula el coste de las operaciones de una sola cripto (sin los movimientos internos de Earn). */
fun calcularCoste(operaciones: List<OperacionEntity>): CostePosicion = MotorFinanciero.coste(operaciones)
