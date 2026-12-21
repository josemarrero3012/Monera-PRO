package com.josemanuel.monera.data.remote

import com.josemanuel.monera.data.DIA_MS

/** Cambio de 1 USD en euros publicado un día (días desde 1970). */
data class CambioDiario(val dia: Long, val euros: Double)

/** Tipos de cambio USD→EUR diarios (BCE vía Frankfurter), para pasar a euros los precios que llegan en dólares. */
class CambioEur(tasas: Array<CambioDiario>) {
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
