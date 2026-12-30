package com.josemanuel.monera.app

import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.remote.MonedaMercado
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PreciosGuardadosTest {
    private val bitcoin = MonedaMercado("bitcoin", "btc", "Bitcoin", "", 61_250.5, null, ranking = 1, evolucion7d = listOf(1.0, 2.0))

    @Test
    fun la_copia_vuelve_igual_salvo_las_series() {
        val copia = PreciosGuardados(listOf(bitcoin), listOf(SubnetMercado(51, "alfa", "SN51", 12.0, listOf(1.0))), mapOf(7 to 0.02), 1_000L)
        val leida = leerPrecios(copia.aTexto())
        assertEquals(
            copia.copy(monedas = listOf(bitcoin.copy(evolucion7d = emptyList())), subnets = listOf(SubnetMercado(51, "alfa", "SN51", 12.0))),
            leida
        )
    }

    @Test
    fun una_copia_rota_o_vacia_no_se_usa() {
        assertNull(leerPrecios(null))
        assertNull(leerPrecios("{ esto no es"))
        assertNull(leerPrecios("""{"cuando":5,"monedas":[]}"""))
        assertNull(leerPrecios("""{"cuando":5,"monedas":[{"id":"a","simbolo":"a","nombre":"A","precio":0.0}]}"""))
    }
}
