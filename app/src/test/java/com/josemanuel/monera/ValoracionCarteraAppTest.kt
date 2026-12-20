package com.josemanuel.monera

import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DatosAlertas
import com.josemanuel.monera.data.alertas.DireccionAlerta
import com.josemanuel.monera.data.alertas.TipoAlerta
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.valorEnStakingEnInstante
import com.josemanuel.monera.data.evolucionPatrimonio
import com.josemanuel.monera.data.posicionesConEarn
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.remote.MonedaMercado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** B3: Cartera, Earn y Alertas valoran igual, y una alerta de cartera nunca se vigila con la cartera a medias. */
class ValoracionCarteraAppTest {

    private val btc = MonedaMercado("bitcoin", "BTC", "Bitcoin", "", 90000.0, 0.0)
    private val compraBtc = OperacionEntity("1", "BITCOIN", 900.0, 90000.0, 1L, false, 0.01)
    private val subnetSinId = Staking(id = "s1", tipo = TipoStaking.SUBNET, netuid = 51, cantidad = 20.0, fechaInicio = 2L)
    private val alertaCartera = Alerta(tipo = TipoAlerta.CARTERA, direccion = DireccionAlerta.ABAJO, umbral = BigDecimal("1000"))

    @Test
    fun laSubnetSinIdDeCoinGeckoViajaAlServidorPorSuNumero() {
        val datos = DatosAlertas(listOf(compraBtc), listOf(subnetSinId), PreciosEarn(monedas = listOf(btc)))
        assertEquals(setOf("bitcoin", "subnet-51"), datos.posicionesCartera.keys)
        assertTrue(datos.servidorPuedeValorarla)
    }

    @Test
    fun sinElPrecioDeLaSubnetLaCarteraNoSeEnseñaComoValorVigilado() {
        val datos = DatosAlertas(listOf(compraBtc), listOf(subnetSinId), PreciosEarn(monedas = listOf(btc)))
        assertEquals(EstadoValoracion.PARCIAL, datos.valoracion.estado)
        assertNull(datos.valorActual(alertaCartera))
    }

    @Test
    fun conElPrecioDeLaSubnetValeLoMismoQueEnInicio() {
        val tao = MonedaMercado("bittensor", "TAO", "Bittensor", "", 100.0, 0.0)
        val precios = PreciosEarn(monedas = listOf(btc, tao), alphaEnTao = mapOf(51 to 0.1))
        val datos = DatosAlertas(listOf(compraBtc), listOf(subnetSinId), precios)
        assertEquals(1100.0, datos.valorActual(alertaCartera)!!, 1e-9)
    }

    @Test
    fun algoSinCotizacionImpideVigilarLaCartera() {
        val rara = OperacionEntity("2", "MONEDA_RARA", 10.0, 1.0, 3L, false, 10.0)
        val datos = DatosAlertas(listOf(compraBtc, rara), emptyList(), PreciosEarn(monedas = listOf(btc)))
        assertFalse(datos.servidorPuedeValorarla)
    }

    @Test
    fun unPrecioDeStakingQueFaltaNoCuentaComoCeroEnLaGrafica() {
        val sol = Staking(tipo = TipoStaking.NORMAL, cripto = "SOLANA", cantidad = 1.0, fechaInicio = 0L)
        val sinPrecio = valorEnStakingEnInstante(listOf(sol), PreciosEarn(), 10L, false, 10L) { _, _ -> null }
        assertNull(sinPrecio)
        val conPrecio = valorEnStakingEnInstante(listOf(sol), PreciosEarn(), 10L, false, 10L) { _, _ -> 100.0 }
        assertEquals(100.0, conPrecio!!, 1e-9)

        val puntos = evolucionPatrimonio(listOf(compraBtc), listOf(btc), { _, _ -> 90000.0 }, 0L, 100L, 5,
            valorExtra = { t, _ -> if (t >= 50L) null else 0.0 })
        assertTrue(puntos.isEmpty())
    }

    @Test
    fun loQueCompartesConAmigosSumaEarnASuCripto() {
        val tao = MonedaMercado("bittensor", "TAO", "Bittensor", "", 100.0, 0.0)
        val precios = PreciosEarn(monedas = listOf(btc, tao), alphaEnTao = mapOf(51 to 0.1))
        val stakings = listOf(subnetSinId)
        val v = valorarCartera(listOf(compraBtc), stakings, precios.monedas, precios)
        val posiciones = posicionesConEarn(v, stakings, precios)
        assertEquals(900.0, posiciones.first { it.cripto == Criptomoneda.BITCOIN }.valor, 1e-9)
        assertEquals(200.0, posiciones.first { it.cripto == Criptomoneda.BITTENSOR }.valor, 1e-9)
    }
}
