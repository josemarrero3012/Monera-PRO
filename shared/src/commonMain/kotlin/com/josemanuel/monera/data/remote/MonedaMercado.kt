package com.josemanuel.monera.data.remote

data class MonedaMercado (
    val id: String,
    val simbolo: String,
    val nombre: String,
    val imagen: String,
    val precioActual: Double,
    /** null si CoinGecko no lo da: un dato desconocido no se enseña como 0 % (C16). */
    val porcentajeCambio24h: Double?,
    val capitalizacion: Double? = null,
    val ranking: Int? = null,
    val volumen24h: Double? = null,
    val maximo24h: Double? = null,
    val minimo24h: Double? = null,
    val maximoHistorico: Double? = null,
    val suministroCirculante: Double? = null,
    /** Precios horarios de los últimos 7 días (del más antiguo al más reciente). */
    val evolucion7d: List<Double> = emptyList()
)
