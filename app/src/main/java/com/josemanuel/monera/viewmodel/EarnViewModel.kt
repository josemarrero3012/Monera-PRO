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
import kotlinx.coroutines.CancellationException
import com.josemanuel.monera.data.remote.Cotizacion
import com.josemanuel.monera.data.remote.mensajeMercado
import kotlinx.coroutines.launch

/** Precios de las subnets de Bittensor para Earn: la lista de CoinGecko y los leídos de la red. */
class EarnViewModel(private val repositorio: SubnetRepository) : ViewModel() {

    private val _subnets = MutableStateFlow<List<SubnetMercado>>(emptyList())
    val subnets: StateFlow<List<SubnetMercado>> = _subnets.asStateFlow()

    private val _alphaEnTao = MutableStateFlow<Map<Int, Double>>(emptyMap())
    val alphaEnTao: StateFlow<Map<Int, Double>> = _alphaEnTao.asStateFlow()

    /** Subnets sin precio en CoinGecko cuyo precio hay que leer de la red. */
    private var pendientesRed: Set<Int> = emptySet()

    val aviso = MutableStateFlow<String?>(null)
    private val atrasados = mutableSetOf<Int>()

    suspend fun actualizarMientrasVisible() {
        while (true) {
            fun publicar(c: Cotizacion<Array<SubnetMercado>>) {
                _subnets.value = c.datos.toList()
                aviso.value = c.aviso
            }
            try {
                publicar(repositorio.obtenerSubnets(::publicar))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aviso.value = mensajeMercado(e)
            }
            actualizarRed()
            delay(if (_subnets.value.isEmpty()) 30_000L else 180_000L)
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
        atrasados.retainAll(faltan)
        faltan.forEach { netuid ->
            try {
                val precio = repositorio.precioAlphaEnTao(netuid)
                _alphaEnTao.value += netuid to precio.datos
                if (precio.aviso == null) atrasados.remove(netuid) else atrasados.add(netuid)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                atrasados.add(netuid)
            }
        }
        if (atrasados.isNotEmpty() && aviso.value == null) aviso.value = "Precio de red no disponible"
    }
}

class EarnViewModelFactory(private val repositorio: SubnetRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = EarnViewModel(repositorio) as T
}
