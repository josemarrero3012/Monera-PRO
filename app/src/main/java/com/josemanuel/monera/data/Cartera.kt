package com.josemanuel.monera.data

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
): List<Posicion> =
    valorarPosiciones(
        operaciones,
        claveDe = { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda)?.name ?: it.nombreCriptomoneda.uppercase() },
        precioMercado = { clave ->
            val cripto = Criptomoneda.desdeNombreGuardado(clave)
            monedas.find { it.id == cripto?.idCoinGecko }?.precioActual
        }
    ).map { Posicion(cripto = Criptomoneda.desdeNombreGuardado(it.clave), nombreGuardado = it.clave, unidades = it.unidades, precio = it.precio) }
