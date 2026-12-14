package com.josemanuel.monera.data.alertas

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.calcularCoste
import com.josemanuel.monera.data.calcularPosiciones
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.earn.valorEnStaking
import java.math.BigDecimal

/**
 * Lo que las pantallas de alertas necesitan de tu cartera ahora mismo: precios, precio medio de cada cripto,
 * tus stakings activos y el valor total (con Earn), además de las unidades que vigilan las alertas de cartera.
 */
class DatosAlertas(
    val operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    val precios: PreciosEarn
) {
    val stakings: List<Staking> = stakings.filter { it.activo }

    private val posiciones = calcularPosiciones(operaciones + ajustesCartera(stakings), precios.monedas)

    /** Valor total de la cartera con Earn incluido, como en Inicio. */
    val valorCartera: Double = MotorFinanciero.patrimonio(posiciones, valorEnStaking(stakings, precios))

    /**
     * Unidades de cada moneda (por id de CoinGecko) con lo que está en staking. Las subnets que CoinGecko no cotiza
     * no entran: el backend no tendría su precio.
     */
    val posicionesCartera: Map<String, BigDecimal> = buildMap {
        fun sumar(id: String?, unidades: Double) {
            if (id == null || unidades <= 0) return
            put(id, (get(id) ?: BigDecimal.ZERO) + BigDecimal.valueOf(unidades))
        }
        posiciones.forEach { sumar(it.cripto?.idCoinGecko, it.unidades) }
        this@DatosAlertas.stakings.forEach { s ->
            sumar(if (s.tipo == TipoStaking.SUBNET) s.idCoinGecko else s.criptomoneda?.idCoinGecko, s.cantidad)
        }
    }

    /** Precio de una moneda por su id de CoinGecko (también los tokens alpha de las subnets). */
    fun precio(idCoinGecko: String?): Double? = idCoinGecko?.let { id ->
        precios.monedas.find { it.id == id }?.precioActual ?: precios.subnets.find { it.idCoinGecko == id }?.precio
    }

    /** Tu precio medio de compra de una cripto, si la tienes y se conoce. */
    fun precioMedio(cripto: Criptomoneda): Double? =
        calcularCoste(operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto }).costeMedio

    fun staking(id: String?): Staking? = stakings.find { it.id == id }

    /** Valor que vigila la alerta, ahora: precio de la moneda, valor del staking o de la cartera. */
    fun valorActual(alerta: Alerta): Double? = when (alerta.tipo) {
        TipoAlerta.CARTERA -> valorCartera.takeIf { posiciones.isNotEmpty() || stakings.isNotEmpty() }
        TipoAlerta.STAKING -> staking(alerta.stakingId)?.let { precios.valor(it) }
        else -> precio(alerta.moneda) ?: staking(alerta.stakingId)?.let { precios.precio(it) }
    }

    /** Alertas que dependen de tus datos y han cambiado (precio medio nuevo, staking con más alpha…). */
    fun recalcular(alertas: List<Alerta>): List<Alerta> = alertasARecalcular(
        alertas = alertas,
        precioMedio = { id -> Criptomoneda.desdeIdCoinGecko(id)?.let(::precioMedio)?.let { BigDecimal.valueOf(it) } },
        unidadesStaking = { id -> staking(id)?.cantidad?.let { BigDecimal.valueOf(it) } },
        posicionesCartera = posicionesCartera
    )
}
