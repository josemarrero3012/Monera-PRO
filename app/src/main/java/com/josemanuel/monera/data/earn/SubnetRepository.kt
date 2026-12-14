package com.josemanuel.monera.data.earn

import com.google.gson.JsonElement
import com.josemanuel.monera.data.remote.cambioSemana
import com.josemanuel.monera.data.remote.CacheMercado
import com.josemanuel.monera.data.remote.Cotizacion
import com.josemanuel.monera.data.remote.CoinGeckoApiService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

/** Token alpha de una subnet de Bittensor con su precio de mercado en euros. */
data class SubnetMercado(
    val netuid: Int,
    val idCoinGecko: String,
    val nombre: String,
    val precio: Double,
    /** Precios horarios de los últimos 7 días, del más antiguo al más reciente. */
    val evolucion7d: List<Double> = emptyList()
)

/** Petición JSON-RPC a un nodo de Bittensor. */
data class PeticionRpc(val method: String, val params: List<Any>, val id: Int = 1, val jsonrpc: String = "2.0")

data class RespuestaRpc(val result: JsonElement? = null, val error: JsonElement? = null)

interface BittensorRpcService {
    @POST(".")
    suspend fun llamar(@Body peticion: PeticionRpc): RespuestaRpc
}

/**
 * Precios de los tokens alpha de las subnets.
 * 1. CoinGecko (categoría «Bittensor Subnets»): da nombre, precio en euros y la gráfica de 7 días.
 * 2. Si una subnet no está en CoinGecko, se lee su precio en TAO de la propia red de Bittensor
 *    (swap_currentAlphaPrice) y se multiplica por el precio del TAO.
 */
class SubnetRepository(
    private val coinGecko: CoinGeckoApiService,
    private val cache: CacheMercado,
    private val rpc: BittensorRpcService = Retrofit.Builder()
        .baseUrl(NODO_BITTENSOR)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(BittensorRpcService::class.java)
) {
    suspend fun obtenerSubnets(alLeer: (Cotizacion<Array<SubnetMercado>>) -> Unit): Cotizacion<Array<SubnetMercado>> {
        val cambio = cache.cambioSemana()
        fun Cotizacion<Array<SubnetMercado>>.euros() = copy(datos = datos.map {
            it.copy(evolucion7d = cambio.semana(it.evolucion7d, fecha))
        }.toTypedArray())
        return cache.consultar("subnets", 180_000L, Array<SubnetMercado>::class.java, { alLeer(it.euros()) }) {
            descargarSubnets().filter { it.precio > 0 && it.precio.isFinite() }
                .also { require(it.isNotEmpty()) }.toTypedArray()
        }.euros()
    }

    private suspend fun descargarSubnets(): List<SubnetMercado> =
        coinGecko.obtenerSubnets().mapNotNull { dto ->
            val netuid = Regex("""^SN(\d+)$""").find(dto.symbol.uppercase())?.groupValues?.get(1)?.toIntOrNull()
                ?: return@mapNotNull null
            SubnetMercado(
                netuid = netuid,
                idCoinGecko = dto.id,
                nombre = dto.name,
                precio = dto.current_price ?: return@mapNotNull null,
                evolucion7d = dto.sparkline_in_7d?.price.orEmpty()
            )
        }.distinctBy { it.netuid }.sortedBy { it.netuid }

    /** Precio de un token alpha en TAO, leído de la red de Bittensor. null si el nodo no responde. */
    suspend fun precioAlphaEnTao(netuid: Int) =
        cache.consultar("alpha:$netuid", 180_000L, Double::class.javaObjectType) {
            requireNotNull(descargarAlpha(netuid))
        }

    private suspend fun descargarAlpha(netuid: Int): Double? {
        val respuesta = rpc.llamar(PeticionRpc("swap_currentAlphaPrice", listOf(netuid)))
        val valor = runCatching { respuesta?.result?.takeIf { it.isJsonPrimitive }?.asDouble }.getOrNull() ?: return null
        // El nodo da el precio en rao (milmillonésimas de TAO) por alpha
        val enTao = if (valor > 1_000) valor / 1e9 else valor
        return enTao.takeIf { it > 0 && it.isFinite() }
    }

    private companion object {
        /** Nodo público de la red principal de Bittensor (Finney), mantenido por la Opentensor Foundation. */
        const val NODO_BITTENSOR = "https://entrypoint-finney.opentensor.ai/"
    }
}
