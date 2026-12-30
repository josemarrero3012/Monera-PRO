package com.josemanuel.monera.data.earn

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.SIETE_DIAS_MS
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.doble
import com.josemanuel.monera.data.entre
import com.josemanuel.monera.data.minus
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.sumaDecimal
import com.josemanuel.monera.data.times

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
            monedas.find { it.id == Criptomoneda.BITTENSOR.idCoinGecko }?.precioActual?.let { MotorFinanciero.producto(tao, it) }
        }
    }

    fun valor(staking: Staking): Double? = precio(staking)?.let { MotorFinanciero.producto(it, staking.cantidad) }

    /** Precios de los últimos 7 días, para la gráfica del patrimonio. */
    fun serie(staking: Staking): List<Double> = when (staking.tipo) {
        TipoStaking.NORMAL -> monedas.find { it.id == staking.criptomoneda?.idCoinGecko }?.evolucion7d.orEmpty()
        TipoStaking.SUBNET -> subnet(staking)?.evolucion7d.orEmpty()
    }
}

/** Valor de todo lo que sigue en staking (lo que no tiene precio todavía no suma). */
fun valorEnStaking(stakings: List<Staking>, precios: PreciosEarn): Double =
    stakings.filter { it.activo }.sumaDecimal { precios.valor(it) ?: 0.0 }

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

/** Las unidades que se quieren poner en staking y no están en la cartera. Por debajo de una milmillonésima es redondeo. */
fun unidadesQueFaltan(salen: Double, enCartera: Double): Double =
    (salen.decimal() - enCartera.coerceAtLeast(0.0).decimal()).doble().takeIf { it > 1e-9 } ?: 0.0

private fun movimiento(cripto: Criptomoneda, unidades: Double, fecha: Long, esVenta: Boolean) = OperacionEntity(
    nombreCriptomoneda = cripto.name,
    importeEuros = 0.0,
    precioUnidad = 0.0,
    fecha = fecha,
    esVenta = esVenta,
    totalUnidades = unidades
)

/**
 * Precio de una unidad en staking en un instante, con la mejor serie disponible: la de la cripto
 * o la de 7 días de la subnet. Sin histórico se devuelve null.
 */
fun precioStakingEn(
    staking: Staking,
    precios: PreciosEarn,
    instante: Long,
    actualizado: Long,
    /**
     * Si no hay precio de la subnet en ese instante, valorarla por los TAO que se pusieron en ella.
     * Es una estimación y quien la use tiene que decirlo.
     */
    estimar: Boolean = false,
    precioEn: (idCoinGecko: String, instante: Long) -> Double?
): Double? {
    return when (staking.tipo) {
        TipoStaking.NORMAL -> staking.criptomoneda?.let { precioEn(it.idCoinGecko, instante) }
        // Primero el histórico del token alpha con la hora de cada precio, si se ha cargado; si no, su serie de 7 días
        TipoStaking.SUBNET -> staking.idCoinGecko?.let { precioEn(it, instante) }
            ?: precios.subnet(staking)?.evolucion7d?.takeIf { it.size >= 2 }?.let { serie ->
            val inicio = actualizado - SIETE_DIAS_MS
            val paso = SIETE_DIAS_MS.toDouble() / (serie.size - 1)
            com.josemanuel.monera.data.SeriePrecios(serie.mapIndexed { i, p -> (inicio + (i * paso).toLong()) to p }).precioEn(instante)
        } ?: if (estimar) staking.taoPuestos?.let { tao ->
            precioEn(Criptomoneda.BITTENSOR.idCoinGecko, instante)?.let { (tao.decimal() * it.decimal()).entre(staking.cantidad.decimal()).doble() }
        } else null
    }
}

/** TAO que se pusieron en la subnet, si se sabe. */
val Staking.taoPuestos: Double?
    get() = (taoAportados ?: salidaCartera).takeIf { tipo == TipoStaking.SUBNET && it > 0 && cantidad > 0 }

/**
 * Valor de lo que estaba en staking en un instante (el último punto, con el precio actual).
 * null si falta el precio de alguno: un precio ausente no es cero (B3).
 */
fun valorEnStakingEnInstante(
    stakings: List<Staking>,
    precios: PreciosEarn,
    instante: Long,
    esUltimo: Boolean,
    actualizado: Long,
    estimar: Boolean = false,
    precioEn: (idCoinGecko: String, instante: Long) -> Double?
): Double? = stakings.sumaDecimal { s ->
    val activo = s.fechaInicio <= instante && (s.fechaRetiro == null || instante < s.fechaRetiro)
    if (!activo) return@sumaDecimal 0.0
    val precio = if (esUltimo) precios.precio(s) else precioStakingEn(s, precios, instante, actualizado, estimar, precioEn)
    MotorFinanciero.producto(s.cantidad, precio ?: return null)
}

/**
 * Entradas y salidas de valor que provoca Earn y que no son rentabilidad:
 * un staking que no salió de la cartera (unidades que llegan de fuera) es una aportación,
 * y uno retirado sin devolverlo a la cartera es una retirada. Pasar de la cartera a Earn no cuenta.
 */
fun flujosStaking(
    stakings: List<Staking>,
    precios: PreciosEarn,
    desde: Long,
    hasta: Long,
    actualizado: Long,
    estimar: Boolean = false,
    /** Se llama por cada entrada o salida que no se puede contar porque falta su precio. */
    alFaltar: () -> Unit = {},
    precioEn: (idCoinGecko: String, instante: Long) -> Double?
): List<Pair<Long, Double>> = stakings.flatMap { s ->
    buildList {
        if (s.fechaInicio in (desde + 1)..hasta) {
            val principal = if (s.tipo == TipoStaking.NORMAL) s.cantidad else s.taoAportados
            val externo = when {
                s.salidaCartera <= 0 -> s.cantidad
                principal == null || principal <= s.salidaCartera -> 0.0
                else -> (s.cantidad.decimal() * (principal.decimal() - s.salidaCartera.decimal()))
                    .entre(principal.decimal()).doble()
            }
            if (externo > 0) {
                val precio = precioStakingEn(s, precios, s.fechaInicio, actualizado, estimar, precioEn)
                if (precio == null) alFaltar() else add(s.fechaInicio to MotorFinanciero.producto(externo, precio))
            }
        }
        val retiro = s.fechaRetiro
        if (retiro != null && !s.devueltoACartera && retiro in (desde + 1)..hasta) {
            val recibido = s.cantidadRecibida
            val moneda = s.criptoCartera
            if (recibido != null && moneda != null) {
                val precio = precioEn(moneda.idCoinGecko, retiro)
                if (precio == null) alFaltar() else add(retiro to -MotorFinanciero.producto(recibido, precio))
            } else {
                val precio = precioStakingEn(s, precios, retiro, actualizado, estimar, precioEn)
                if (precio == null) alFaltar() else add(retiro to -MotorFinanciero.producto(s.cantidad, precio))
            }
        }
    }
}

/** En subnets se compara TAO con TAO, nunca alpha con TAO. */
fun Staking.resultadoRetiro(): Pair<Double, Double?>? {
    if (activo) return null
    val recibido = cantidadRecibida ?: return null
    val inicial = if (tipo == TipoStaking.NORMAL) cantidad else taoAportados ?: salidaCartera
    if (inicial <= 0.0) return null
    val diferencia = MotorFinanciero.suma(recibido, -inicial)
    return diferencia to MotorFinanciero.porcentaje(diferencia, inicial)
}
