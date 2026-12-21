package com.josemanuel.monera.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Precio en euros de una cripto y su variación en 24 h (en %), si CoinGecko la da. */
data class Cotizacion(val precio: Double, val cambio24h: Double?)

/** Precios en euros de CoinGecko, por id («bitcoin» → 90.000). */
class Mercado(
    private val cliente: HttpClient = HttpClient {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }
) {
    /** Los que CoinGecko no devuelve se quedan fuera: la valoración los marca como faltantes, no como cero. */
    suspend fun cotizacionesEur(ids: Collection<String>): Map<String, Cotizacion> {
        if (ids.isEmpty()) return emptyMap()
        val respuesta: Map<String, Map<String, Double?>> = cliente.get("https://api.coingecko.com/api/v3/simple/price") {
            parameter("ids", ids.sorted().joinToString(","))
            parameter("vs_currencies", "eur")
            parameter("include_24hr_change", "true")
        }.body()
        return respuesta.mapNotNull { (id, datos) ->
            datos["eur"]?.takeIf { it > 0 }?.let { id to Cotizacion(it, datos["eur_24h_change"]) }
        }.toMap()
    }
}
