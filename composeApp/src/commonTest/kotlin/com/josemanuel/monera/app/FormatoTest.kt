package com.josemanuel.monera.app

import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.OperacionEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatoTest {
    @Test
    fun euros_con_formato_espanol() {
        assertEquals("1.234,50 €", formatearEuros(1234.5))
        assertEquals("0,00 €", formatearEuros(0.0))
        assertEquals("-12,30 €", formatearEuros(-12.3))
        assertEquals("1.000.000,00 €", formatearEuros(1_000_000.0))
    }

    @Test
    fun unidades_sin_ceros_de_mas() {
        assertEquals("0,00242515", formatearUnidades(0.00242515))
        assertEquals("1.500", formatearUnidades(1500.0))
    }

    @Test
    fun la_cartera_de_ios_valora_como_android() {
        val ops = listOf(OperacionEntity("1", "BITCOIN", 900.0, 90000.0, 1L, false, 0.01))
        val v = valorar(ops, mapOf("bitcoin" to 100000.0))
        assertEquals(1000.0, v.total, 1e-9)
        assertEquals(EstadoValoracion.COMPLETA, v.estado)
        assertEquals(EstadoValoracion.PARCIAL, valorar(ops, emptyMap()).estado)
    }
}
