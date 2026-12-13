package com.josemanuel.monera.data.remote

import com.josemanuel.monera.data.SeriePrecios
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MercadoRepository(private val apiService: CoinGeckoApiService) {

    private val historico = mutableMapOf<String, Double?>()

    /** Gráficas de 30 y 365 días ya descargadas, con la hora en que se pidieron. */
    private val graficas = mutableMapOf<String, Pair<Long, SeriePrecios>>()

    /** Las peticiones de gráficas van de una en una: la API gratuita limita las llamadas por minuto. */
    private val turno = Mutex()

    /**
     * Precios de una cripto en los últimos [dias] días. Se guardan en memoria: 30 minutos la de un mes
     * y 6 horas la de un año (es diaria), para no repetir llamadas al cambiar de periodo o de pantalla.
     */
    suspend fun grafica(idCoinGecko: String, dias: Int): SeriePrecios = turno.withLock {
        val clave = "$idCoinGecko@$dias"
        val vigencia = if (dias > 90) 6 * 60 * 60 * 1000L else 30 * 60 * 1000L
        graficas[clave]?.let { (cuando, serie) ->
            if (System.currentTimeMillis() - cuando < vigencia) return@withLock serie
        }
        var serie: SeriePrecios? = null
        for (intento in 0 until 3) {
            try {
                val puntos = apiService.obtenerGrafica(idCoinGecko, dias).prices.orEmpty()
                    .mapNotNull { p -> if (p.size >= 2) p[0].toLong() to p[1] else null }
                serie = SeriePrecios(puntos)
                break
            } catch (e: Exception) {
                if (intento == 2) throw e
                kotlinx.coroutines.delay(2_500L * (intento + 1))
            }
        }
        val resultado = serie ?: SeriePrecios(emptyList())
        graficas[clave] = System.currentTimeMillis() to resultado
        resultado
    }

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
