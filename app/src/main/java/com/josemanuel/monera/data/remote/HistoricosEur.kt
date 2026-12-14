package com.josemanuel.monera.data.remote

import com.josemanuel.monera.data.DIA_MS
import com.josemanuel.monera.data.PeriodoGrafica
import kotlinx.coroutines.CancellationException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.*

internal data class MuestraUsd(val timestamp: Long, val price: Double)
internal data class ActivoUsd(val prices: List<MuestraUsd>)
internal data class RespuestaUsd(val coins: Map<String, ActivoUsd>)
internal data class CambiosDto(val rates: Map<String, Map<String, Double>>)
internal data class CambioDiario(val dia: Long, val euros: Double)

internal interface HistoricosApi {
    @GET("https://api.frankfurter.dev/v1/{inicio}..?base=USD&symbols=EUR")
    suspend fun cambios(@Path("inicio") inicio: String): CambiosDto

    @GET("chart/coingecko:{id}")
    suspend fun precios(@Path("id") id: String, @Query("span") muestras: Int, @Query("period") intervalo: String): RespuestaUsd
}

private val api by lazy {
    Retrofit.Builder().baseUrl("https://coins.llama.fi/")
        .addConverterFactory(GsonConverterFactory.create()).build().create(HistoricosApi::class.java)
}

internal class CambioEur(tasas: Array<CambioDiario>) {
    private val dias = tasas.asList()
    // El fin de semana se usa la última publicación anterior, nunca un cambio futuro.
    fun convertir(usd: Double, instante: Long): Double? {
        val dia = instante / DIA_MS
        val indice = dias.binarySearchBy(dia) { it.dia }
        val cambio = dias.getOrNull(if (indice >= 0) indice else -indice - 2) ?: return null
        if (dia - cambio.dia > 7 || !usd.isFinite() || usd <= 0) return null
        return usd * cambio.euros
    }

    // CoinGecko devuelve la sparkline en USD incluso con vs_currency=eur.
    // Se conserva la separación entre muestras y el precio actual en EUR se trata por separado.
    fun semana(usd: List<Double>, fecha: Long): List<Double> {
        if (usd.size < 2) return emptyList()
        return usd.mapIndexed { i, precio ->
            convertir(precio, fecha - (usd.lastIndex - i) * 7 * DIA_MS / usd.lastIndex)
                ?: return emptyList()
        }
    }
}

internal suspend fun CacheMercado.cambioEur(largo: Boolean = false): CambioEur {
    val dias = if (largo) 1840 else 16
    val tasas = consultar("usd-eur:$dias", DIA_MS / 4, Array<CambioDiario>::class.java) {
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val inicio = formato.format(Date(System.currentTimeMillis() - dias * DIA_MS))
        api.cambios(inicio).rates.mapNotNull { (fecha, tasas) ->
            val euros = tasas["EUR"]?.takeIf { it.isFinite() && it > 0 } ?: return@mapNotNull null
            CambioDiario(requireNotNull(formato.parse(fecha)).time / DIA_MS, euros)
        }.sortedBy { it.dia }.also { require(it.isNotEmpty()) }.toTypedArray()
    }
    return CambioEur(tasas.datos)
}

internal suspend fun CacheMercado.cambioSemana(): CambioEur = try {
    cambioEur()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    // El precio puntual ya viene en EUR y sigue siendo utilizable.
    CambioEur(emptyArray())
}

internal suspend fun CacheMercado.historicoAlternativo(id: String, dias: Int): GraficaDto {
    val (cantidad, intervalo) = when (dias) {
        PeriodoGrafica.CINCO_ANOS.dias -> 262 to "7d"
        365 -> 366 to "1d"
        30 -> 241 to "3h"
        else -> error("Periodo no admitido")
    }
    val cambio = cambioEur(largo = true)
    val precios = api.precios(id, cantidad, intervalo).coins["coingecko:$id"]?.prices.orEmpty()
    val puntos = precios.sortedBy { it.timestamp }.distinctBy { it.timestamp }.mapNotNull {
        val ms = it.timestamp * 1000L
        val eur = cambio.convertir(it.price, ms) ?: return@mapNotNull null
        listOf(ms.toDouble(), eur)
    }
    require(puntos.size >= 2 && puntos.last()[0] >= System.currentTimeMillis() - 8 * DIA_MS)
    return GraficaDto(puntos)
}
