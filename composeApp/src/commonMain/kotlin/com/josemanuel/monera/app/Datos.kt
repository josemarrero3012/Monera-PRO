package com.josemanuel.monera.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.screens.RecargaMercado
import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.EstadoPreciosDia
import com.josemanuel.monera.viewmodel.MercadoUiState
import com.josemanuel.monera.viewmodel.claveHistorico
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Lo que comparten las pantallas del iPhone (el papel de los ViewModel de Android):
 * operaciones y Earn de Firestore, precios cada minuto, subnets cada 3 minutos e históricos bajo demanda.
 */
internal const val ACTUALIZANDO = "Actualizando"

class DatosMonera internal constructor(private val mercado: Mercado) {
    var operaciones by mutableStateOf<List<OperacionEntity>?>(null)
        internal set
    var stakings by mutableStateOf(emptyList<Staking>())
        internal set
    /** true cuando ya se sabe qué stakings tienes (del servidor, o de la copia si no está vacía). */
    var stakingsCargados by mutableStateOf(false)
        internal set
    var estado by mutableStateOf<MercadoUiState>(MercadoUiState.Cargando)
        internal set
    var subnets by mutableStateOf(emptyList<SubnetMercado>())
        internal set
    var alphaEnTao by mutableStateOf(emptyMap<Int, Double>())
        internal set
    var historicos by mutableStateOf(emptyMap<String, EstadoHistorico>())
        private set
    /** Precios exactos de los extremos de los tramos, por su instante. Los de un día pasado ya no cambian. */
    var preciosDia by mutableStateOf(emptyMap<Long, EstadoPreciosDia>())
        private set
    private val pedidasDia = mutableMapOf<Long, Set<String>>()
    var revision by mutableIntStateOf(0)
        private set

    // Mientras llegan los precios nuevos se ven los últimos, con su hora
    init {
        leerPrecios(textoPreciosGuardados())?.let {
            estado = MercadoUiState.Exito(it.monedas, it.cuando, aviso = ACTUALIZANDO)
            subnets = it.subnets
            alphaEnTao = it.alphaEnTao
        }
    }

    private fun guardarPrecios() {
        val exito = (estado as? MercadoUiState.Exito)?.takeIf { it.aviso == null } ?: return
        guardarTextoPrecios(PreciosGuardados(exito.monedas, subnets, alphaEnTao, exito.actualizado).aTexto())
    }

    val monedas: List<MonedaMercado> get() = (estado as? MercadoUiState.Exito)?.monedas.orEmpty()
    val actualizado: Long get() = (estado as? MercadoUiState.Exito)?.actualizado ?: ahoraMs()
    val preciosEarn: PreciosEarn get() = PreciosEarn(monedas, subnets, alphaEnTao)

    val recarga: RecargaMercado
        get() = RecargaMercado(
            revision = revision,
            avisoVisible = estado is MercadoUiState.Error || (estado as? MercadoUiState.Exito)?.aviso != null,
            reintentar = ::reintentar
        )

    /** Precio en euros de una cripto un día concreto (para el «¿Y si…?»). */
    suspend fun precioEnFecha(idCoinGecko: String, fecha: Long): Double? = mercado.precioEnFecha(idCoinGecko, fecha)

    fun reintentar() {
        revision++
    }

    /** Como MercadoViewModel.cargarHistoricos: marca Cargando lo que falta y publica cada serie al llegar. */
    suspend fun cargarHistoricos(ids: Collection<String>, dias: Int) {
        val claves = ids.distinct().associateWith { claveHistorico(it, dias) }
        historicos = historicos + claves.values
            .filter { historicos[it] !is EstadoHistorico.Listo }.associateWith { EstadoHistorico.Cargando }
        // Lo ya cargado no se vuelve a pedir: son varias criptos seguidas y CoinGecko corta (429)
        for ((id, clave) in claves.filter { (_, clave) -> historicos[clave] !is EstadoHistorico.Listo }) {
            val nuevo = try {
                EstadoHistorico.Listo(mercado.grafica(id, dias))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) { // en el navegador, un corte de red llega como Error y no como Exception
                // Un fallo no borra un histórico bueno que ya hubiera
                historicos[clave] as? EstadoHistorico.Listo ?: EstadoHistorico.Error
            }
            historicos = historicos + (clave to nuevo)
        }
    }

    /** Como MercadoViewModel.cargarPreciosDia: una petición por instante, con todas las criptos. */
    suspend fun cargarPreciosDia(ids: Set<String>, instantes: Collection<Long>) {
        for (t in instantes) {
            if (preciosDia[t] is EstadoPreciosDia.Listo && pedidasDia[t].orEmpty().containsAll(ids)) continue
            if (preciosDia[t] !is EstadoPreciosDia.Listo) preciosDia = preciosDia + (t to EstadoPreciosDia.Cargando)
            val nuevo = try {
                EstadoPreciosDia.Listo(mercado.preciosEn(ids, t)).also { pedidasDia[t] = ids }
            } catch (e: CancellationException) {
                if (preciosDia[t] == EstadoPreciosDia.Cargando) preciosDia = preciosDia - t
                throw e
            } catch (_: Throwable) {
                preciosDia[t] as? EstadoPreciosDia.Listo ?: EstadoPreciosDia.Error
            }
            preciosDia = preciosDia + (t to nuevo)
        }
    }

    internal suspend fun refrescarPrecios() {
        while (true) {
            try {
                estado = MercadoUiState.Exito(mercado.monedas(), ahoraMs())
                guardarPrecios()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                estado = (estado as? MercadoUiState.Exito)?.copy(aviso = "Sin conexión con el mercado")
                    ?: MercadoUiState.Error("No se han podido cargar los precios")
            }
            delay(60_000)
        }
    }

    internal suspend fun refrescarSubnets() {
        while (true) {
            runCatching { mercado.subnets() }.onSuccess { if (it.isNotEmpty()) { subnets = it; guardarPrecios() } }
            delay(if (subnets.isEmpty()) 30_000L else 180_000L)
        }
    }

    /** Subnets en staking que CoinGecko no cotiza: su precio en TAO se lee del nodo de Bittensor. */
    internal suspend fun leerAlphas(netuids: Set<Int>) {
        netuids.forEach { netuid -> mercado.alphaEnTao(netuid)?.let { alphaEnTao = alphaEnTao + (netuid to it) } }
        guardarPrecios()
    }
}

@Composable
fun rememberDatosMonera(uid: String): DatosMonera {
    val datos = remember(uid) { DatosMonera(Mercado()) }
    LaunchedEffect(datos) { operacionesDe(uid).collect { datos.operaciones = it } }
    LaunchedEffect(datos) { stakingsDe(uid).collect { datos.stakings = it; datos.stakingsCargados = true } }

    LaunchedEffect(datos, datos.revision) { datos.refrescarPrecios() }
    LaunchedEffect(datos, datos.revision) { datos.refrescarSubnets() }
    val sinCotizar = datos.stakings.filter { it.tipo == TipoStaking.SUBNET }.mapNotNull { it.netuid }.toSet() -
        datos.subnets.map { it.netuid }.toSet()
    LaunchedEffect(sinCotizar, datos.revision) { datos.leerAlphas(sinCotizar) }
    return datos
}
