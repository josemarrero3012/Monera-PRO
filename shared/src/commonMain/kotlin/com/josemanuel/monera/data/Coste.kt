package com.josemanuel.monera.data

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
    val ventasCompletas: Boolean = true,
    /** Unidades vendidas de las que no consta ninguna compra anterior: falta apuntarla. No cuentan como ganancia. */
    val unidadesSinCompra: Double = 0.0,
    /** Fecha de la primera venta sin compra: solo una compra de ese día o anterior la cubre. */
    val ventaSinCompra: Long? = null
) {
    val costeMedio: Double? get() = if (baseConocida && unidades > 0.0 && coste > 0) coste.decimal().entre(unidades.decimal()).doble() else null

    /** Ganancia o pérdida latente (sin vender) al precio dado. null si no se conoce el coste. */
    fun gananciaLatente(precio: Double): Double? = if (costeMedio == null) null else (unidades.decimal() * precio.decimal() - coste.decimal()).doble()
}

/** Calcula el coste de las operaciones de una sola cripto (sin los movimientos internos de Earn). */
fun calcularCoste(operaciones: List<OperacionEntity>): CostePosicion = MotorFinanciero.coste(operaciones)
