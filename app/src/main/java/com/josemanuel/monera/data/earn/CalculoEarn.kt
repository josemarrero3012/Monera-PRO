package com.josemanuel.monera.data.earn

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.SIETE_DIAS_MS
import com.josemanuel.monera.data.remote.MonedaMercado
import kotlin.math.roundToInt

/** Precios que hacen falta para valorar los stakings: los de la cartera, los de las subnets y los leídos de la red. */
data class PreciosEarn(
    val monedas: List<MonedaMercado> = emptyList(),
    val subnets: List<SubnetMercado> = emptyList(),
    /** Precio en TAO de los tokens alpha que no están en CoinGecko, por número de subnet. */
    val alphaEnTao: Map<Int, Double> = emptyMap()
) {
    fun subnet(staking: Staking): SubnetMercado? =
        subnets.find { it.idCoinGecko == staking.idCoinGecko } ?: subnets.find { it.netuid == staking.netuid }

    /** Precio actual en euros de una unidad en staking (una SOL, un SN51…). null si aún no se sabe. */
    fun precio(staking: Staking): Double? = when (staking.tipo) {
        TipoStaking.NORMAL -> monedas.find { it.id == staking.criptomoneda?.idCoinGecko }?.precioActual
        TipoStaking.SUBNET -> subnet(staking)?.precio ?: staking.netuid?.let { alphaEnTao[it] }?.let { tao ->
            monedas.find { it.id == Criptomoneda.BITTENSOR.idCoinGecko }?.precioActual?.let { tao * it }
        }
    }

    fun valor(staking: Staking): Double? = precio(staking)?.let { it * staking.cantidad }

    /** Precios de los últimos 7 días, para la gráfica del patrimonio. */
    fun serie(staking: Staking): List<Double> = when (staking.tipo) {
        TipoStaking.NORMAL -> monedas.find { it.id == staking.criptomoneda?.idCoinGecko }?.evolucion7d.orEmpty()
        TipoStaking.SUBNET -> subnet(staking)?.evolucion7d.orEmpty()
    }
}

/** Valor de todo lo que sigue en staking (lo que no tiene precio todavía no suma). */
fun valorEnStaking(stakings: List<Staking>, precios: PreciosEarn): Double =
    stakings.filter { it.activo }.sumOf { precios.valor(it) ?: 0.0 }

/**
 * Movimientos de la cartera que provoca el staking, como operaciones que no se guardan:
 * al hacer stake salen de la cartera las unidades que el usuario marcó, y al retirarlo
 * vuelve lo recibido si eligió devolverlo. Sin precio, para que no cuenten como dinero invertido.
 */
fun ajustesCartera(stakings: List<Staking>): List<OperacionEntity> = stakings.flatMap { s ->
    val cripto = s.criptoCartera ?: return@flatMap emptyList()
    buildList {
        if (s.salidaCartera > 0) {
            add(movimiento(cripto, s.salidaCartera, s.fechaInicio, esVenta = true))
        }
        val retiro = s.fechaRetiro
        if (retiro != null && s.devueltoACartera) {
            val recibido = s.cantidadRecibida
                ?: if (s.tipo == TipoStaking.NORMAL) s.cantidad else s.salidaCartera
            if (recibido > 0) add(movimiento(cripto, recibido, retiro, esVenta = false))
        }
    }
}

private fun movimiento(cripto: Criptomoneda, unidades: Double, fecha: Long, esVenta: Boolean) = OperacionEntity(
    nombreCriptomoneda = cripto.name,
    importeEuros = 0.0,
    precioUnidad = 0.0,
    fecha = fecha,
    esVenta = esVenta,
    totalUnidades = unidades
)

/** Valor de los stakings que estaban activos en un instante, con el precio más cercano de los últimos 7 días. */
fun valorEnStakingEn(
    stakings: List<Staking>,
    precios: PreciosEarn,
    instante: Long,
    ahora: Long,
    esUltimo: Boolean
): Double = stakings.sumOf { s ->
    val activo = s.fechaInicio <= instante && (s.fechaRetiro == null || instante < s.fechaRetiro)
    if (!activo) return@sumOf 0.0
    val actual = precios.precio(s) ?: return@sumOf 0.0
    val serie = precios.serie(s)
    val precio = if (esUltimo || serie.isEmpty()) {
        actual
    } else {
        val posicion = (instante - (ahora - SIETE_DIAS_MS)).toDouble() / SIETE_DIAS_MS
        serie[(posicion * (serie.size - 1)).roundToInt().coerceIn(0, serie.size - 1)]
    }
    s.cantidad * precio
}
