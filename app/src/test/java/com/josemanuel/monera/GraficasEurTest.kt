package com.josemanuel.monera

import com.josemanuel.monera.data.*
import com.josemanuel.monera.data.earn.*
import com.josemanuel.monera.data.remote.*
import com.josemanuel.monera.ui.screens.*
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.claveHistorico
import org.junit.Assert.*
import org.junit.Test

class GraficasEurTest {
    private val hoy = 20_000L * DIA_MS
    private val cambio = CambioEur(arrayOf(CambioDiario(19993, 0.9), CambioDiario(19998, 0.9)))
    private val btc = MonedaMercado("bitcoin", "BTC", "Bitcoin", "", 90.0, 0.0,
        evolucion7d = cambio.semana(List(168) { 100.0 }, hoy))
    private val compra = OperacionEntity(nombreCriptomoneda = "BITCOIN", totalUnidades = 1.0,
        importeEuros = 50.0, precioUnidad = 50.0, fecha = hoy - 2000 * DIA_MS, esVenta = false)

    @Test fun conservaElCambioDelViernesSinUsarDatosFuturos() {
        val fx = CambioEur(arrayOf(CambioDiario(1, 0.90), CambioDiario(4, 0.95)))
        assertNull(fx.convertir(100.0, 0L))
        assertEquals(90.0, fx.convertir(100.0, 3 * DIA_MS)!!, 1e-8)
        assertEquals(95.0, fx.convertir(100.0, 4 * DIA_MS)!!, 1e-8)
        assertTrue(fx.semana(listOf(100.0, 100.0), hoy).isEmpty())
    }

    @Test fun noHayCaidaPorDivisaEnCarteraConSubnet() {
        val subnet = SubnetMercado(1, "alpha", "Alpha", 9.0, cambio.semana(List(168) { 10.0 }, hoy))
        val stake = Staking(tipo = TipoStaking.SUBNET, netuid = 1, cantidad = 2.0, fechaInicio = compra.fecha)
        val precios = PreciosEarn(listOf(btc), listOf(subnet))
        for (periodo in listOf(PeriodoGrafica.DIA, PeriodoGrafica.SEMANA)) {
            val grafica = calcularGraficaCartera(listOf(compra), listOf(stake), precios, listOf(btc),
                hoy, emptyMap(), periodo, hoy)
            assertEquals(120, grafica.puntos.size)
            grafica.puntos.forEach { assertEquals(108.0, it.valor, 1e-8) }
            assertEquals(0.0, grafica.desglose!!.resultado, 1e-8)
        }
    }

    @Test fun elUltimoPuntoConservaUnaCaidaReal() {
        val grafica = calcularGraficaCartera(listOf(compra), emptyList(), PreciosEarn(),
            listOf(btc.copy(precioActual = 81.0)), hoy, emptyMap(), PeriodoGrafica.DIA, hoy)
        assertEquals(-10.0, grafica.desglose!!.rentabilidad!!, 1e-8)
    }

    @Test fun cincoAnosSeAcotanPorFechaDeCompraYDisponibilidad() {
        val periodo = PeriodoGrafica.CINCO_ANOS
        val inicio = periodo.inicio(hoy)
        assertTrue((hoy - inicio) / DIA_MS in 1826L..1827L)
        fun calcular(fecha: Long, primerPrecio: Long): GraficaCartera {
            val serie = SeriePrecios(listOf(primerPrecio to 40.0, hoy to 90.0))
            return calcularGraficaCartera(listOf(compra.copy(fecha = fecha)), emptyList(), PreciosEarn(),
                listOf(btc), hoy, mapOf(claveHistorico("bitcoin", periodo.dias) to EstadoHistorico.Listo(serie)), periodo, hoy)
        }
        assertEquals(inicio, calcular(compra.fecha, inicio).puntos.first().instante)
        assertEquals(inicio + DIA_MS, calcular(inicio + DIA_MS, inicio).puntos.first().instante)
        assertEquals(EstadoGrafica.PARCIAL, calcular(compra.fecha, inicio + DIA_MS).estado)
    }
}
