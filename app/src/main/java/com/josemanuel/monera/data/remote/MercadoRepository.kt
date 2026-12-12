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
        // La API gratuita limita las llamadas por minuto: si falla, se reintenta con algo de espera
        var precio: Double? = null
        for (intento in 0 until 3) {
            try {
                precio = apiService.obtenerHistorico(idCoinGecko, dia).datosMercado?.precio?.get("eur")
                break
            } catch (e: Exception) {
                if (intento == 2) throw e
                kotlinx.coroutines.delay(2_000L * (intento + 1))
            }
        }
        historico[clave] = precio
        return precio
    }
}
