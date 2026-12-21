package com.josemanuel.monera.data.alertas

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.calcularCoste
import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.Posicion
import com.josemanuel.monera.data.posiciones
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.Decimal
import com.josemanuel.monera.data.DECIMAL_CERO
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.plus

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

    /** La misma valoración que Cartera y Earn (B3). */
    val valoracion = valorarCartera(operaciones, stakings, precios.monedas, precios)

    private val posiciones = valoracion.posiciones

    /** Valor total de la cartera con Earn incluido, como en Inicio (estimado si falta algún precio). */
    val valorCartera: Double = valoracion.total

    /** true si falta el precio de algo: el total es una estimación y no se enseña como valor vigilado. */
    val carteraParcial: Boolean get() = valoracion.estado == EstadoValoracion.PARCIAL

    /**
     * Unidades de cada moneda que vigila el servidor en las alertas de cartera, con lo que está en staking.
     * Nada se queda fuera: lo que CoinGecko no cotiza va con una clave que el servidor sabe valorar por la cadena
     * («subnet-51») o que no puede valorar, y entonces no evalúa la alerta. Así nunca avisa con la cartera a medias.
     */
    val posicionesCartera: Map<String, Decimal> = posicionesParaServidor(posiciones, this.stakings)

    /** false si algo no tiene cotización en ningún sitio: el servidor no evaluará las alertas de cartera. */
    val servidorPuedeValorarla: Boolean = posicionesCartera.keys.none { it.startsWith(SIN_COTIZACION) }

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
        TipoAlerta.CARTERA -> valorCartera.takeIf { valoracion.estado == EstadoValoracion.COMPLETA }
        TipoAlerta.STAKING -> staking(alerta.stakingId)?.let { precios.valor(it) }
        else -> precio(alerta.moneda) ?: staking(alerta.stakingId)?.let { precios.precio(it) }
    }

    /** Alertas que dependen de tus datos y han cambiado (precio medio nuevo, staking con más alpha…). */
    fun recalcular(alertas: List<Alerta>): List<Alerta> = alertasARecalcular(
        alertas = alertas,
        precioMedio = { id -> Criptomoneda.desdeIdCoinGecko(id)?.let(::precioMedio)?.decimal() },
        unidadesStaking = { id -> staking(id)?.cantidad?.decimal() },
        posicionesCartera = posicionesCartera
    )
}

/** Clave con la que el servidor vigila cada activo de una alerta de cartera (ver [DatosAlertas.posicionesCartera]). */
fun posicionesParaServidor(posiciones: List<Posicion>, stakings: List<Staking>): Map<String, Decimal> = buildMap {
    fun sumar(id: String, unidades: Double) {
        if (unidades <= 0) return
        put(id, (get(id) ?: DECIMAL_CERO) + unidades.decimal())
    }
    posiciones.forEach { sumar(it.cripto?.idCoinGecko ?: "$SIN_COTIZACION${it.nombreGuardado.lowercase()}", it.unidades) }
    stakings.filter { it.activo }.forEach { s ->
        val id = when {
            s.tipo == TipoStaking.NORMAL -> s.criptomoneda?.idCoinGecko ?: "$SIN_COTIZACION${s.cripto.orEmpty().lowercase()}"
            else -> s.idCoinGecko ?: s.netuid?.let { "subnet-$it" } ?: "${SIN_COTIZACION}staking-${s.id}"
        }
        sumar(id, s.cantidad)
    }
}

private const val SIN_COTIZACION = "sin-cotizacion-"
