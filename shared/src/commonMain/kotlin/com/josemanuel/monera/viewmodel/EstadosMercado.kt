package com.josemanuel.monera.viewmodel

import com.josemanuel.monera.data.SeriePrecios
import com.josemanuel.monera.data.remote.MonedaMercado

/** Estado del histórico de precios de una cripto para un periodo largo. */
sealed interface EstadoHistorico {
    data object Cargando : EstadoHistorico
    data class Listo(val serie: SeriePrecios, val copia: Long? = null) : EstadoHistorico
    data object Error : EstadoHistorico
}

/** Clave de un histórico en [MercadoViewModel.historicos]. */
fun claveHistorico(idCoinGecko: String, dias: Int) = "$idCoinGecko@$dias"

/** Los precios de un instante concreto: hacen falta en los extremos de un tramo cuando el histórico es de uno por semana. */
sealed interface EstadoPreciosDia {
    data object Cargando : EstadoPreciosDia
    /** Precio en euros de cada cripto, por su id de CoinGecko. Puede faltar alguna. */
    data class Listo(val precios: Map<String, Double>) : EstadoPreciosDia
    data object Error : EstadoPreciosDia
}

sealed interface MercadoUiState {
    object Cargando : MercadoUiState
    data class Exito(val monedas: List<MonedaMercado>, val actualizado: Long, val aviso: String? = null) : MercadoUiState
    data class Error(val mensaje: String) : MercadoUiState
}
