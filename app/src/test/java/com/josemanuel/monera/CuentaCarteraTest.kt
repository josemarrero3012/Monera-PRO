package com.josemanuel.monera

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.cuentaDesdeSiempre
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.ui.escritorio.lineaAportado
import com.josemanuel.monera.ui.screens.calcularGraficaCartera
import com.josemanuel.monera.ui.screens.contiene
import com.josemanuel.monera.ui.screens.filasDeCuenta
import com.josemanuel.monera.ui.screens.importeTotal
import com.josemanuel.monera.ui.screens.verboGanado
import com.josemanuel.monera.ui.screens.verboPuesto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La lista de Cartera: lo que ha dado cada criptomoneda, con ventas y comisiones dentro, y sumando lo mismo que el total. */
class CuentaCarteraTest {
    private val dia = 86_400_000L
    private val ahora = 1_790_000_000_000L
    private val monedas = listOf(
        MonedaMercado("bitcoin", "btc", "Bitcoin", "", 60_000.0, 1.0),
        MonedaMercado("ethereum", "eth", "Ethereum", "", 2_000.0, -1.0),
        MonedaMercado("solana", "sol", "Solana", "", 100.0, 0.0)
    )
    private val precios = PreciosEarn(monedas)

    private fun op(id: Int, c: Criptomoneda, unidades: Double, precio: Double, hace: Int, venta: Boolean = false, comision: Double = 0.0, nota: String? = null) =
        OperacionEntity(id.toString(), c.name, unidades * precio, precio, ahora - hace * dia, venta, unidades, comisionEuros = comision, nota = nota)

    private val operaciones = listOf(
        op(1, Criptomoneda.BITCOIN, 0.1, 40_000.0, 300, comision = 10.0, nota = "Compra de enero"),
        op(2, Criptomoneda.BITCOIN, 0.02, 50_000.0, 100, venta = true, comision = 5.0),
        op(3, Criptomoneda.ETHEREUM, 1.0, 2_500.0, 90),
        // Vendida entera, con ganancia: ya no se tiene, pero lo que dio sigue contando
        op(4, Criptomoneda.SOLANA, 5.0, 80.0, 60),
        op(5, Criptomoneda.SOLANA, 5.0, 120.0, 30, venta = true)
    )

    private val filas = run {
        val valoracion = valorarCartera(operaciones, emptyList(), monedas, precios)
        val grafica = calcularGraficaCartera(operaciones, emptyList(), precios, monedas, ahora, emptyMap(), PeriodoGrafica.TODO, ahora = ahora)
        filasDeCuenta(valoracion, grafica, PeriodoGrafica.TODO, operaciones, emptyList(), precios, ahora, emptyMap())
    }

    @Test
    fun cada_cripto_lleva_sus_ventas_y_comisiones_dentro() {
        val bitcoin = filas.first { it.cripto == Criptomoneda.BITCOIN }
        // 4.010 de la compra menos 995 de la venta; quedan 0,08 a 60.000
        assertEquals(3_015.0, bitcoin.pusiste!!, 1e-6)
        assertEquals(4_800.0, bitcoin.tienes, 1e-6)
        assertEquals(1_785.0, bitcoin.ganaste!!, 1e-6)
        assertEquals(-500.0, filas.first { it.cripto == Criptomoneda.ETHEREUM }.ganaste!!, 1e-6)
    }

    @Test
    fun lo_vendido_va_al_final_y_sigue_contando() {
        assertEquals(listOf(Criptomoneda.BITCOIN, Criptomoneda.ETHEREUM, Criptomoneda.SOLANA), filas.map { it.cripto })
        val solana = filas.last()
        assertTrue(solana.vendida)
        assertEquals(200.0, solana.ganaste!!, 1e-6)
        assertFalse(filas.first().vendida)
    }

    @Test
    fun las_filas_suman_lo_mismo_que_la_cuenta() {
        val total = cuentaDesdeSiempre(operaciones, emptyList(), precios, monedas, ahora) { _, _ -> null }!!
        assertEquals(total.puesto, filas.sumOf { it.pusiste!! }, 1e-6)
        assertEquals(total.ganado, filas.sumOf { it.ganaste!! }, 1e-6)
        assertEquals(total.tienes, filas.sumOf { it.tienes }, 1e-6)
    }

    @Test
    fun una_compra_se_escribe_con_su_comision() {
        assertEquals(4_010.0, operaciones[0].importeTotal(), 1e-9)
        assertEquals(995.0, operaciones[1].importeTotal(), 1e-9)
    }

    @Test
    fun el_buscador_mira_nombre_simbolo_y_nota() {
        assertTrue(operaciones[0].contiene(" bitc "))
        assertTrue(operaciones[0].contiene("BTC"))
        assertTrue(operaciones[0].contiene("enero"))
        assertTrue(operaciones[0].contiene(""))
        assertFalse(operaciones[2].contiene("enero"))
    }

    @Test
    fun los_verbos_siguen_el_signo() {
        assertEquals("Has puesto", verboPuesto(0.0, total = true))
        assertEquals("Sacaste", verboPuesto(-1.0, total = false))
        assertEquals("Has perdido", verboGanado(-1.0, total = true))
        assertEquals("Ganaste", verboGanado(1.0, total = false))
    }

    @Test
    fun lo_puesto_sube_cuando_se_compra() {
        val puntos = listOf(PuntoEvolucion(10L, 100.0), PuntoEvolucion(20L, 150.0), PuntoEvolucion(30L, 160.0))
        assertEquals(listOf(100.0, 140.0, 120.0), lineaAportado(puntos, 100.0, listOf(20L to 40.0, 25L to -20.0)))
    }

    @Test
    fun `el buscador de operaciones no distingue tildes ni mayusculas`() {
        val o = op(1, Criptomoneda.BITCOIN, 0.1, 40_000.0, 300, nota = "Para la matrícula")
        for (texto in listOf("matri", "MATRÍ", "bitcoin", "btc", " ")) assertTrue(texto, o.contiene(texto))
        assertFalse(o.contiene("ether"))
    }
}
