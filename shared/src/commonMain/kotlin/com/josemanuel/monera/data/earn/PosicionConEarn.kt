package com.josemanuel.monera.data.earn

import com.josemanuel.monera.data.CostePosicion
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.sumaDecimal

/**
 * Lo que tienes de una cripto, en la cartera y en staking, con lo que costó. Es la única cuenta de coste y ganancia
 * de la app: unidades, valor, coste y ganancia hablan siempre de las mismas unidades.
 */
data class PosicionConEarn(
    val coste: CostePosicion,
    val disponibles: Double,
    val enEarn: Double
) {
    val total: Double get() = MotorFinanciero.suma(disponibles, enEarn)

    /** false si no se sabe lo que costó alguna de las unidades. */
    val costeConocido: Boolean get() = coste.costeMedio != null && coste.unidades == total

    val costeMedio: Double? get() = if (costeConocido) coste.costeMedio else null

    /** Ganancia sin vender de todo lo que tienes, a [precio]. */
    fun gananciaLatente(precio: Double): Double? = if (costeConocido) coste.gananciaLatente(precio) else null

    /** Ganancia sin vender de lo que está en la cartera, sin lo que sigue en staking. */
    fun gananciaDisponible(precio: Double): Double? =
        costeMedio?.let { MotorFinanciero.producto(disponibles, MotorFinanciero.suma(precio, -it)) }
}

/** [operaciones] y [stakings] son los del usuario; aquí se eligen los de [cripto]. */
fun posicionConEarn(cripto: Criptomoneda, operaciones: List<OperacionEntity>, stakings: List<Staking>): PosicionConEarn {
    fun List<OperacionEntity>.suyas() = filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto }
    val propias = operaciones.suyas()
    val suyos = stakings.filter { it.criptoCartera == cripto }
    return PosicionConEarn(
        coste = MotorFinanciero.coste(propias, suyos),
        disponibles = MotorFinanciero.unidadesNetas(propias + ajustesCartera(suyos)).coerceAtLeast(0.0),
        enEarn = suyos.filter { it.activo && it.tipo == TipoStaking.NORMAL }.sumaDecimal { it.cantidad }
    )
}

/** Criptos de las que se han vendido más unidades de las apuntadas: a cada una le falta una compra. */
fun criptosSinCompra(operaciones: List<OperacionEntity>, stakings: List<Staking>): List<Pair<Criptomoneda, Double>> =
    operaciones.mapNotNull { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }.distinct()
        .map { it to posicionConEarn(it, operaciones, stakings).coste.unidadesSinCompra }
        .filter { it.second > 0 }
