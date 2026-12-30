package com.josemanuel.monera.app

import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.remote.MonedaMercado
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Los últimos precios que se vieron, para abrir la cartera sin esperar y poder mirarla sin conexión, siempre con su
 * hora a la vista. Android hace lo mismo con su caché. Son precios de mercado: aquí no hay nada de tu cuenta.
 */
internal data class PreciosGuardados(
    val monedas: List<MonedaMercado>,
    val subnets: List<SubnetMercado>,
    val alphaEnTao: Map<Int, Double>,
    val cuando: Long
)

@Serializable
private data class CopiaPrecios(
    val cuando: Long = 0,
    val monedas: List<CopiaMoneda> = emptyList(),
    val subnets: List<CopiaSubnet> = emptyList(),
    val alphas: Map<Int, Double> = emptyMap()
)

@Serializable
private data class CopiaMoneda(
    val id: String,
    val simbolo: String,
    val nombre: String,
    val imagen: String = "",
    val precio: Double,
    val cambio24h: Double? = null,
    val capitalizacion: Double? = null,
    val ranking: Int? = null,
    val volumen24h: Double? = null,
    val maximo24h: Double? = null,
    val minimo24h: Double? = null,
    val maximoHistorico: Double? = null,
    val circulante: Double? = null
)

@Serializable
private data class CopiaSubnet(val netuid: Int, val id: String, val nombre: String, val precio: Double)

private val formato = Json { ignoreUnknownKeys = true }

/** Sin las series de siete días: pesan más que todo lo demás y sin conexión no hacen falta. */
internal fun PreciosGuardados.aTexto(): String = formato.encodeToString(
    CopiaPrecios.serializer(),
    CopiaPrecios(
        cuando = cuando,
        monedas = monedas.map {
            CopiaMoneda(
                it.id, it.simbolo, it.nombre, it.imagen, it.precioActual, it.porcentajeCambio24h, it.capitalizacion, it.ranking,
                it.volumen24h, it.maximo24h, it.minimo24h, it.maximoHistorico, it.suministroCirculante
            )
        },
        subnets = subnets.map { CopiaSubnet(it.netuid, it.idCoinGecko, it.nombre, it.precio) },
        alphas = alphaEnTao
    )
)

/** null si no hay copia o no se entiende: entonces se espera a los precios nuevos, como la primera vez. */
internal fun leerPrecios(texto: String?): PreciosGuardados? {
    val copia = texto?.let { runCatching { formato.decodeFromString(CopiaPrecios.serializer(), it) }.getOrNull() } ?: return null
    val monedas = copia.monedas.filter { it.precio > 0 && it.precio.isFinite() }
    if (monedas.isEmpty() || copia.cuando <= 0) return null
    return PreciosGuardados(
        monedas = monedas.map {
            MonedaMercado(
                id = it.id, simbolo = it.simbolo, nombre = it.nombre, imagen = it.imagen, precioActual = it.precio,
                porcentajeCambio24h = it.cambio24h, capitalizacion = it.capitalizacion, ranking = it.ranking,
                volumen24h = it.volumen24h, maximo24h = it.maximo24h, minimo24h = it.minimo24h,
                maximoHistorico = it.maximoHistorico, suministroCirculante = it.circulante
            )
        },
        subnets = copia.subnets.filter { it.precio > 0 && it.precio.isFinite() }.map { SubnetMercado(it.netuid, it.id, it.nombre, it.precio) },
        alphaEnTao = copia.alphas.filterValues { it > 0 && it.isFinite() },
        cuando = copia.cuando
    )
}
