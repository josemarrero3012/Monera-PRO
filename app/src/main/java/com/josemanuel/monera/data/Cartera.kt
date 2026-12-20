package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.remote.MonedaMercado

/** Posición actual del usuario en una criptomoneda, calculada a partir de sus operaciones. */
data class Posicion(
    val cripto: Criptomoneda?,
    val nombreGuardado: String,
    override val unidades: Double,
    override val precio: Double
) : ConValor {
    val valor: Double get() = MotorFinanciero.producto(unidades, precio)
}

const val SIETE_DIAS_MS = 7L * 24 * 60 * 60 * 1000

/**
 * Agrupa las operaciones por criptomoneda y calcula las unidades que el usuario conserva.
 * El valor se calcula con el precio de mercado; si aún no ha llegado, con el precio de la última operación.
 * El cálculo está en el módulo compartido (valorarPosiciones); aquí solo se traduce a Criptomoneda.
 */
fun calcularPosiciones(
    operaciones: List<OperacionEntity>,
    monedas: List<MonedaMercado>
): List<Posicion> = valorarPosiciones(operaciones, ::claveCartera, precioMercadoDe(monedas)).map(::comoPosicion)

private fun claveCartera(op: OperacionEntity): String =
    Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)?.name ?: op.nombreCriptomoneda.uppercase()

private fun precioMercadoDe(monedas: List<MonedaMercado>): (String) -> Double? = { clave ->
    val cripto = Criptomoneda.desdeNombreGuardado(clave)
    monedas.find { it.id == cripto?.idCoinGecko }?.precioActual
}

private fun comoPosicion(p: PosicionValorada) =
    Posicion(cripto = Criptomoneda.desdeNombreGuardado(p.clave), nombreGuardado = p.clave, unidades = p.unidades, precio = p.precio)

/** Lo disponible en la cartera, como [Posicion] para las pantallas. */
val ValoracionCartera.posiciones: List<Posicion> get() = disponibles.map(::comoPosicion)

/**
 * La valoración única de la app (B3): cartera sin lo que está en staking, más Earn con su precio
 * (o sin él, y entonces la valoración es parcial). La usan Cartera, Earn y Alertas.
 */
fun valorarCartera(
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    monedas: List<MonedaMercado>,
    precios: PreciosEarn
): ValoracionCartera = valorarCartera(
    operaciones = operaciones + ajustesCartera(stakings),
    claveDe = ::claveCartera,
    precioMercado = precioMercadoDe(monedas),
    earn = stakings.filter { it.activo }.map { ActivoEarn(clave = it.simbolo, unidades = it.cantidad, precio = precios.precio(it)) }
)

/**
 * Lo que tienes de cada cripto contando Earn, para lo que compartes con tus amigos (reparto, meses, rendimiento):
 * el staking suma su valor a la cripto de la que sale (una subnet, a TAO). Solo importa el valor, así que las
 * unidades se expresan al precio de esa cripto. Lo que está en Earn sin precio no suma (ver [ValoracionCartera.earnCompleto]).
 */
fun posicionesConEarn(valoracion: ValoracionCartera, stakings: List<Staking>, precios: PreciosEarn): List<Posicion> {
    val valorEarn = stakings.filter { it.activo }.mapNotNull { s -> s.criptoCartera?.let { c -> precios.valor(s)?.let { c to it } } }
        .groupBy({ it.first }, { it.second })
    val disponibles = valoracion.posiciones
    val juntas = disponibles.map { p ->
        val extra = p.cripto?.let { valorEarn[it] }.orEmpty().sumaDecimal { it }
        if (extra <= 0 || p.precio <= 0) p else p.copy(unidades = MotorFinanciero.suma(p.valor, extra) / p.precio)
    }
    val soloEnEarn = valorEarn.filterKeys { c -> disponibles.none { it.cripto == c } }.mapNotNull { (cripto, valores) ->
        val precio = precios.monedas.find { it.id == cripto.idCoinGecko }?.precioActual?.takeIf { it > 0 } ?: return@mapNotNull null
        Posicion(cripto, cripto.name, valores.sumaDecimal { it } / precio, precio)
    }
    return juntas + soloEnEarn
}
