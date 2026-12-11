package com.josemanuel.monera.data.remote

import com.josemanuel.monera.data.Criptomoneda
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface CoinGeckoApiService {
    @GET("coins/markets?vs_currency=eur")
    suspend fun obtenerMonedas(
        @Query("ids") ids: String = Criptomoneda.idsCoinGecko,
        @Query("sparkline") sparkline: Boolean = true
    ): List<MonedaMercadoDto>
}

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
