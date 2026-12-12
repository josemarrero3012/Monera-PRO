package com.josemanuel.monera.data.remote

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MercadoRepository(private val apiService: CoinGeckoApiService) {

    private val historico = mutableMapOf<String, Double?>()

    suspend fun obtenerMonedas(): List<MonedaMercado> {
        return apiService.obtenerMonedas().map { it.toDomain() }
    }

    /** Precio en euros de una cripto un día concreto. Se guarda en memoria para no repetir llamadas. */
    suspend fun precioEnFecha(idCoinGecko: String, fecha: Long): Double? {
        val dia = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(fecha))
        val clave = "$idCoinGecko@$dia"
        if (clave in historico) return historico[clave]
        val precio = apiService.obtenerHistorico(idCoinGecko, dia).datosMercado?.precio?.get("eur")
        historico[clave] = precio
        return precio
    }
}
