package com.josemanuel.monera.data.remote

import com.josemanuel.monera.data.SeriePrecios
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MercadoRepository(private val apiService: CoinGeckoApiService, private val cache: CacheMercado) {
    private val turno = Mutex()

    suspend fun grafica(
        idCoinGecko: String, dias: Int, alLeer: (Cotizacion<SeriePrecios>) -> Unit
    ): Cotizacion<SeriePrecios> = turno.withLock {
        fun Cotizacion<GraficaDto>.serie() = Cotizacion(
            SeriePrecios(datos.prices.orEmpty().map { it[0].toLong() to it[1] }), fecha, aviso
        )
        val vigencia = if (dias > 90) 6 * 3_600_000L else 1_800_000L
        val resultado = cache.consultar("grafica:$idCoinGecko@$dias", vigencia, GraficaDto::class.java,
            alLeer = { alLeer(it.serie()) }) {
            val puntos = apiService.obtenerGrafica(idCoinGecko, dias).prices.orEmpty()
                .filter { it.size >= 2 && it[0] > 0 && it[1] > 0 && it[1].isFinite() }
            require(puntos.size >= 2)
            GraficaDto(puntos)
        }
        resultado.serie()
    }

    suspend fun obtenerMonedas(alLeer: (Cotizacion<Array<MonedaMercado>>) -> Unit) =
        cache.consultar("mercado", 60_000L, Array<MonedaMercado>::class.java, alLeer) {
            val monedas = apiService.obtenerMonedas().map { it.toDomain() }
                .filter { it.precioActual > 0 && it.precioActual.isFinite() }
            require(monedas.isNotEmpty())
            monedas.toTypedArray()
        }

    suspend fun precioEnFecha(idCoinGecko: String, fecha: Long): Double? {
        val formato = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val dia = formato.format(Date(fecha))
        val hoy = dia == formato.format(Date())
        val vigencia = if (hoy) 60_000L else CacheMercado.RETENCION
        return try {
            cache.consultar("diario:$idCoinGecko@$dia:$hoy", vigencia, Double::class.javaObjectType) {
                val precio = apiService.obtenerHistorico(idCoinGecko, dia).datosMercado?.precio?.get("eur")
                precio?.takeIf { it.isFinite() && it > 0 } ?: throw SinPrecio()
            }.datos
        } catch (_: SinPrecio) { null }
    }

    private class SinPrecio : Exception()
}
