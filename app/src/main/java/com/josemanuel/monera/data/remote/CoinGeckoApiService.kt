package com.josemanuel.monera.data.remote

import com.josemanuel.monera.data.Criptomoneda
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface CoinGeckoApiService {
    @GET("coins/markets?vs_currency=eur")
    suspend fun obtenerMonedas(
        @Query("ids") ids: String = Criptomoneda.idsCoinGecko,
        @Query("sparkline") sparkline: Boolean = true
    ): List<MonedaMercadoDto>

    /** Tokens alpha de las subnets de Bittensor (lium SN51, Chutes SN64…), con su precio en euros. */
    @GET("coins/markets?vs_currency=eur&category=bittensor-subnets&per_page=250")
    suspend fun obtenerSubnets(
        @Query("sparkline") sparkline: Boolean = true
    ): List<MonedaMercadoDto>

    /**
     * Precios de una cripto en los últimos [dias] días: horarios hasta 90 días y diarios a partir de ahí.
     * La API gratuita permite como mucho 365 días.
     */
    @GET("coins/{id}/market_chart")
    suspend fun obtenerGrafica(
        @Path("id") id: String,
        @Query("days") dias: Int,
        @Query("vs_currency") moneda: String = "eur"
    ): GraficaDto

    /** Precio de una cripto en un día concreto (fecha en formato dd-MM-yyyy, como mucho hace un año). */
    @GET("coins/{id}/history")
    suspend fun obtenerHistorico(
        @Path("id") id: String,
        @Query("date") fecha: String,
        @Query("localization") localizacion: Boolean = false
    ): HistoricoDto
}

/** Respuesta de market_chart: cada precio es [instante en ms, precio]. */
data class GraficaDto(val prices: List<List<Double>>? = null)

data class HistoricoDto(
    @com.google.gson.annotations.SerializedName("market_data") val datosMercado: DatosHistoricoDto? = null
)

data class DatosHistoricoDto(
    @com.google.gson.annotations.SerializedName("current_price") val precio: Map<String, Double>? = null
)

object ApiClient {
    private const val BASE_URL = "https://api.coingecko.com/api/v3/"
    val apiService: CoinGeckoApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CoinGeckoApiService::class.java)
    }
}
