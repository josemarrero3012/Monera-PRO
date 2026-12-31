package com.josemanuel.monera.app

import com.josemanuel.monera.data.earn.alphaEnTaoDesdeRao
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DIA_MS
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.SeriePrecios
import com.josemanuel.monera.data.diaDesdeIsoUtc
import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.fechaIsoUtc
import com.josemanuel.monera.data.remote.CambioDiario
import com.josemanuel.monera.data.remote.CambioEur
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.screens.ahoraMs
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable
private data class MonedaDto(
    val id: String,
    val symbol: String,
    val name: String,
    val image: String = "",
    @SerialName("current_price") val precio: Double? = null,
    @SerialName("price_change_percentage_24h") val cambio24h: Double? = null,
    @SerialName("market_cap") val capitalizacion: Double? = null,
    @SerialName("market_cap_rank") val ranking: Int? = null,
    @SerialName("total_volume") val volumen: Double? = null,
    @SerialName("high_24h") val maximo: Double? = null,
    @SerialName("low_24h") val minimo: Double? = null,
    val ath: Double? = null,
    @SerialName("circulating_supply") val circulante: Double? = null,
    @SerialName("sparkline_in_7d") val sparkline: SparklineDto? = null
)

@Serializable
private data class SparklineDto(val price: List<Double>? = null)

@Serializable
private data class HistoricoDiaDto(@SerialName("market_data") val mercado: MercadoDiaDto? = null)

@Serializable
private data class MercadoDiaDto(@SerialName("current_price") val precio: Map<String, Double> = emptyMap())

@Serializable
private data class GraficaDto(val prices: List<List<Double>>? = null)

@Serializable
private data class CambiosDto(val rates: Map<String, Map<String, Double>> = emptyMap())

@Serializable
private data class MuestraUsd(val timestamp: Long, val price: Double)

@Serializable
private data class ActivoUsd(val prices: List<MuestraUsd> = emptyList())

@Serializable
private data class RespuestaUsd(val coins: Map<String, ActivoUsd> = emptyMap())

@Serializable
private data class PreciosDiaUsd(val coins: Map<String, MuestraUsd> = emptyMap())

@Serializable
private data class PeticionRpc(val method: String, val params: List<Int>, val id: Int = 1, val jsonrpc: String = "2.0")

@Serializable
private data class RespuestaRpc(val result: JsonElement? = null)

/**
 * El mercado para la app de iPhone, con las mismas fuentes y conversiones que Android:
 * CoinGecko (precios, 7 días y subnets), Frankfurter (USD→EUR del BCE), DefiLlama (5 años)
 * y un nodo de Bittensor para los tokens alpha que CoinGecko no cotiza.
 */
class Mercado(
    private val cliente: HttpClient = HttpClient {
        expectSuccess = true
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true; coerceInputValues = true }) }
    }
) {
    private var cambioCorto: Pair<Long, CambioEur>? = null
    private var cambioLargo: Pair<Long, CambioEur>? = null

    /** Las criptos del catálogo con precio, variación y los 7 días (en euros). */
    suspend fun monedas(): List<MonedaMercado> {
        val cambio = runCatching { cambioEur(largo = false) }.getOrElse { CambioEur(emptyArray()) }
        val ahora = ahoraMs()
        val dtos: List<MonedaDto> = cliente.get("$COINGECKO/coins/markets") {
            parameter("vs_currency", "eur")
            parameter("ids", Criptomoneda.idsCoinGecko)
            parameter("sparkline", "true")
        }.body()
        return dtos.mapNotNull { it.aMoneda() }
            .filter { it.precioActual > 0 && it.precioActual.isFinite() }
            .map { it.copy(evolucion7d = cambio.semana(it.evolucion7d, ahora)) }
            .also { require(it.isNotEmpty()) }
    }

    /** Tokens alpha de las subnets de Bittensor que cotiza CoinGecko. */
    suspend fun subnets(): List<SubnetMercado> {
        val cambio = runCatching { cambioEur(largo = false) }.getOrElse { CambioEur(emptyArray()) }
        val ahora = ahoraMs()
        val dtos: List<MonedaDto> = cliente.get("$COINGECKO/coins/markets") {
            parameter("vs_currency", "eur")
            parameter("category", "bittensor-subnets")
            parameter("per_page", 250)
            parameter("sparkline", "true")
        }.body()
        return dtos.mapNotNull { dto ->
            val netuid = Regex("""^SN(\d+)$""").find(dto.symbol.uppercase())?.groupValues?.get(1)?.toIntOrNull()
                ?: return@mapNotNull null
            val precio = dto.precio?.takeIf { it > 0 && it.isFinite() } ?: return@mapNotNull null
            SubnetMercado(netuid, dto.id, dto.name, precio, cambio.semana(dto.sparkline?.price.orEmpty(), ahora))
        }.distinctBy { it.netuid }.sortedBy { it.netuid }
    }

    /** Precio de un token alpha en TAO leído de la red de Bittensor; null si el nodo no responde. */
    suspend fun alphaEnTao(netuid: Int): Double? = runCatching {
        val respuesta: RespuestaRpc = cliente.post(NODO_BITTENSOR) {
            contentType(ContentType.Application.Json)
            setBody(PeticionRpc("swap_currentAlphaPrice", listOf(netuid)))
        }.body()
        // El nodo da el precio en rao (milmillonésimas de TAO) por alpha
        alphaEnTaoDesdeRao((respuesta.result as? JsonPrimitive)?.doubleOrNull)
    }.getOrNull()

    private val preciosDia = mutableMapOf<String, Double?>()

    /**
     * Precio en euros de una cripto un día concreto (UTC), como MercadoRepository.precioEnFecha de Android.
     * null si CoinGecko no lo tiene. Se guarda en memoria lo que dura la app (el de hoy, solo un minuto).
     */
    suspend fun precioEnFecha(idCoinGecko: String, fecha: Long): Double? {
        val (ano, mes, dia) = fechaIsoUtc(fecha).split("-")
        val clave = "$idCoinGecko@$dia-$mes-$ano"
        val hoy = fechaIsoUtc(fecha) == fechaIsoUtc(ahoraMs())
        if (!hoy && clave in preciosDia) return preciosDia[clave]
        val dto: HistoricoDiaDto = cliente.get("$COINGECKO/coins/$idCoinGecko/history") {
            parameter("date", "$dia-$mes-$ano")
            parameter("localization", "false")
        }.body()
        val precio = dto.mercado?.precio?.get("eur")?.takeIf { it.isFinite() && it > 0 }
        if (!hoy) preciosDia[clave] = precio
        return precio
    }

    /** Histórico de precios en euros de una cripto para un periodo largo (como MercadoRepository.grafica). */
    suspend fun grafica(idCoinGecko: String, dias: Int): SeriePrecios {
        val puntos = if (dias == PeriodoGrafica.CINCO_ANOS.dias) {
            historicoAlternativo(idCoinGecko, dias)
        } else try {
            val dto: GraficaDto = cliente.get("$COINGECKO/coins/$idCoinGecko/market_chart") {
                parameter("vs_currency", "eur")
                parameter("days", dias)
            }.body()
            dto.prices.orEmpty()
        } catch (e: ClientRequestException) {
            if (e.response.status.value !in listOf(401, 403, 429)) throw e
            historicoAlternativo(idCoinGecko, dias)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // En el navegador, un corte por exceso de peticiones puede llegar como error de red, sin su código
            historicoAlternativo(idCoinGecko, dias)
        }
        val validos = puntos.filter { it.size >= 2 && it[0] > 0 && it[1] > 0 && it[1].isFinite() }
        require(validos.size >= 2)
        return SeriePrecios(validos.map { it[0].toLong() to it[1] })
    }

    /**
     * Precio en euros de varias criptos en un instante, en una sola petición: los extremos de un tramo. Las que
     * DefiLlama no tenga ese día no vienen en el mapa.
     */
    suspend fun preciosEn(ids: Collection<String>, instante: Long): Map<String, Double> {
        val cambio = cambioEur(largo = true)
        val respuesta: PreciosDiaUsd = cliente.get("https://coins.llama.fi/prices/historical/${instante / 1000}/" + ids.joinToString(",") { "coingecko:$it" }) {
            parameter("searchWidth", "4h")
        }.body()
        return ids.mapNotNull { id -> respuesta.coins["coingecko:$id"]?.let { cambio.convertir(it.price, instante) }?.let { id to it } }.toMap()
    }

    private suspend fun historicoAlternativo(id: String, dias: Int): List<List<Double>> {
        val (cantidad, intervalo) = when (dias) {
            PeriodoGrafica.CINCO_ANOS.dias -> 262 to "7d"
            365 -> 366 to "1d"
            30 -> 241 to "3h"
            // Precios horarios con su hora, si CoinGecko corta por exceso de peticiones
            7 -> 169 to "1h"
            else -> error("Periodo no admitido")
        }
        val cambio = cambioEur(largo = true)
        val respuesta: RespuestaUsd = cliente.get("https://coins.llama.fi/chart/coingecko:$id") {
            parameter("span", cantidad)
            parameter("period", intervalo)
        }.body()
        val puntos = respuesta.coins["coingecko:$id"]?.prices.orEmpty()
            .sortedBy { it.timestamp }.distinctBy { it.timestamp }
            .mapNotNull {
                val ms = it.timestamp * 1000L
                val eur = cambio.convertir(it.price, ms) ?: return@mapNotNull null
                listOf(ms.toDouble(), eur)
            }
        require(puntos.size >= 2 && puntos.last()[0] >= ahoraMs() - 8 * DIA_MS)
        return puntos
    }

    /** USD→EUR de los últimos 16 días (o 5 años para los históricos), guardado 6 horas. */
    private suspend fun cambioEur(largo: Boolean): CambioEur {
        val ahora = ahoraMs()
        val guardado = if (largo) cambioLargo else cambioCorto
        if (guardado != null && ahora - guardado.first < DIA_MS / 4) return guardado.second
        val dias = if (largo) 1840 else 16
        val inicio = fechaIsoUtc(ahora - dias * DIA_MS)
        val dto: CambiosDto = cliente.get("https://api.frankfurter.dev/v1/$inicio..") {
            parameter("base", "USD")
            parameter("symbols", "EUR")
        }.body()
        val tasas = dto.rates.mapNotNull { (fecha, tasas) ->
            val euros = tasas["EUR"]?.takeIf { it.isFinite() && it > 0 } ?: return@mapNotNull null
            CambioDiario(diaDesdeIsoUtc(fecha) ?: return@mapNotNull null, euros)
        }.sortedBy { it.dia }
        require(tasas.isNotEmpty())
        val cambio = CambioEur(tasas.toTypedArray())
        if (largo) cambioLargo = ahora to cambio else cambioCorto = ahora to cambio
        return cambio
    }

    private companion object {
        const val COINGECKO = "https://api.coingecko.com/api/v3"
        /** Nodo público de la red principal de Bittensor (Finney), mantenido por la Opentensor Foundation. */
        const val NODO_BITTENSOR = "https://entrypoint-finney.opentensor.ai/"
    }
}

private fun MonedaDto.aMoneda(): MonedaMercado? = MonedaMercado(
    id = id,
    simbolo = symbol.uppercase(),
    nombre = name,
    imagen = image,
    precioActual = precio ?: return null,
    porcentajeCambio24h = cambio24h,
    capitalizacion = capitalizacion,
    ranking = ranking,
    volumen24h = volumen,
    maximo24h = maximo,
    minimo24h = minimo,
    maximoHistorico = ath,
    suministroCirculante = circulante,
    evolucion7d = sparkline?.price.orEmpty()
)
