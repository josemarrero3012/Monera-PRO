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

    /** Precio de una cripto en un día concreto (fecha en formato dd-MM-yyyy, como mucho hace un año). */
    @GET("coins/{id}/history")
    suspend fun obtenerHistorico(
        @Path("id") id: String,
        @Query("date") fecha: String,
        @Query("localization") localizacion: Boolean = false
    ): HistoricoDto
}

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
