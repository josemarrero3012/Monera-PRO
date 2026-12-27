package com.josemanuel.monera.app

import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.screens.formatearCantidad
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearUnidades
import com.josemanuel.monera.ui.screens.formatearValor
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatoTest {
    @Test
    fun euros_con_formato_espanol() {
        assertEquals("1.234,50 €", formatearEuros(1234.5))
        assertEquals("0,00 €", formatearEuros(0.0))
        assertEquals("-12,30 €", formatearEuros(-12.3))
        assertEquals("1.000.000,00 €", formatearEuros(1_000_000.0))
        // Redondeo bancario, como BigDecimal.HALF_EVEN en Android
        assertEquals("0,12 €", formatearEuros(0.125))
    }

    @Test
    fun menos_de_un_centimo_no_parece_cero() {
        assertEquals("< 0,01 €", formatearValor(0.0000259))
        assertEquals("0,00 €", formatearValor(0.0))
        assertEquals("0,01 €", formatearValor(0.01))
    }

    @Test
    fun porcentajes_con_signo_tipografico() {
        assertEquals("+3,19 %", porcentajeConSigno(3.19))
        assertEquals("−4,04 %", porcentajeConSigno(-4.04))
        // Lo que se redondea a cero, sin signo (USDC −0,004 %)
        assertEquals("0,00 %", porcentajeConSigno(-0.004))
        assertEquals("969,0056", formatearCantidad(969.0056415478615))
        assertEquals("0,01234568", formatearCantidad(0.0123456789))
        assertEquals("12.345,68", formatearCantidad(12345.6789))
    }

    @Test
    fun unidades_sin_ceros_de_mas() {
        assertEquals("0,00242515", formatearUnidades(0.00242515))
        assertEquals("1.500", formatearUnidades(1500.0))
        assertEquals("969,00564155", formatearUnidades(969.00564155))
        // Ocho decimales como mucho; por debajo de una millonésima, los que hagan falta para no quedar en cero
        assertEquals("969,00564155", formatearUnidades(969.0056415478615))
        assertEquals("1.117,79764342", formatearUnidades(1117.7976434245365))
        assertEquals("0,00000001234", formatearUnidades(0.00000001234))
        assertEquals("0,00001", formatearUnidades(0.00001))
        assertEquals("-2,5", formatearUnidades(-2.5))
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
