package com.josemanuel.monera.data.remote

data class MonedaMercadoDto (
    val id: String,
    val symbol: String,
    val name: String,
    val image: String,
    val current_price: Double?,
    val price_change_percentage_24h: Double?,
    val market_cap: Double?,
    val market_cap_rank: Int?,
    val total_volume: Double?,
    val high_24h: Double?,
    val low_24h: Double?,
    val ath: Double?,
    val circulating_supply: Double?,
    val sparkline_in_7d: SparklineDto?
)

data class SparklineDto(
    val price: List<Double>?
)

fun MonedaMercadoDto.toDomain() = MonedaMercado(
    id = id,
    simbolo = symbol.uppercase(),
    nombre = name,
    imagen = image,
    precioActual = current_price ?: 0.0,
    porcentajeCambio24h = price_change_percentage_24h ?: 0.0,
    capitalizacion = market_cap,
    ranking = market_cap_rank,
    volumen24h = total_volume,
    maximo24h = high_24h,
    minimo24h = low_24h,
    maximoHistorico = ath,
    suministroCirculante = circulating_supply,
    evolucion7d = sparkline_in_7d?.price.orEmpty()
)
