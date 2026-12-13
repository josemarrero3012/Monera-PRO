package com.josemanuel.monera.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.earn.SubnetRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Precios de las subnets de Bittensor para Earn: la lista de CoinGecko y los leídos de la red. */
class EarnViewModel(private val repositorio: SubnetRepository) : ViewModel() {

    private val _subnets = MutableStateFlow<List<SubnetMercado>>(emptyList())
    val subnets: StateFlow<List<SubnetMercado>> = _subnets.asStateFlow()

    private val _alphaEnTao = MutableStateFlow<Map<Int, Double>>(emptyMap())
    val alphaEnTao: StateFlow<Map<Int, Double>> = _alphaEnTao.asStateFlow()

    /** Subnets sin precio en CoinGecko cuyo precio hay que leer de la red. */
    private var pendientesRed: Set<Int> = emptySet()

    init {
        viewModelScope.launch {
            while (isActive) {
                runCatching { repositorio.obtenerSubnets() }.onSuccess { _subnets.value = it }
                actualizarRed()
                // CoinGecko limita las peticiones gratuitas: los precios de las subnets se refrescan cada 3 minutos
                delay(if (_subnets.value.isEmpty()) 30_000L else 180_000L)
            }
        }
    }

    /** Pide leer de la red el precio de estas subnets si CoinGecko no las cotiza. */
    fun vigilarSubnets(netuids: Collection<Int>) {
        val nuevas = netuids.toSet() - pendientesRed
        if (nuevas.isEmpty()) return
        pendientesRed = pendientesRed + nuevas
        viewModelScope.launch { actualizarRed() }
    }

    private suspend fun actualizarRed() {
        val cotizadas = _subnets.value.map { it.netuid }.toSet()
        val faltan = pendientesRed - cotizadas
        if (faltan.isEmpty()) return
        val precios = _alphaEnTao.value.toMutableMap()
        faltan.forEach { netuid -> repositorio.precioAlphaEnTao(netuid)?.let { precios[netuid] = it } }
        _alphaEnTao.value = precios
    }
}

class EarnViewModelFactory(private val repositorio: SubnetRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = EarnViewModel(repositorio) as T
}
