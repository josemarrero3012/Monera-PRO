package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** El Decimal del navegador da lo mismo que BigDecimal en Android (valores calculados con DECIMAL128). */
class DecimalWebTest {
    private fun d(texto: String) = decimalDeTexto(texto)!!

    @Test
    fun la_division_tiene_34_cifras_y_redondea_al_par() {
        assertEquals("0.3333333333333333333333333333333333", d("1").entre(d("3")).textoPlano())
        assertEquals("0.6666666666666666666666666666666667", d("2").entre(d("3")).textoPlano())
        assertEquals("-15241.57875019052", d("-123456.7878765432120").entre(d("8.1")).textoPlano().take(18))
        assertEquals("1000000000000000000000000000000000", d("9999999999999999999999999999999999.5").entre(d("10")).textoPlano())
        assertEquals("4", d("12").entre(d("3")).textoPlano())
        assertFailsWith<ArithmeticException> { d("1").entre(DECIMAL_CERO) }
        assertFailsWith<ArithmeticException> { DECIMAL_CERO.entre(DECIMAL_CERO, 2) }
    }

    @Test
    fun los_dos_redondeos() {
        assertEquals("0.12", d("0.125").redondear(2).textoExacto())
        assertEquals("0.13", d("0.125").redondearArriba(2).textoExacto())
        assertEquals("-0.14", d("-0.135").redondear(2).textoExacto())
        assertEquals("-0.13", d("-0.125").redondearArriba(2).textoExacto())
        assertEquals("1200", d("1250").redondear(-2).textoPlano())
        assertEquals("1.10", d("1.1").redondear(2).textoExacto())
        assertEquals("0.00012345679", d("0.000123456789").cifrasSignificativas(8).textoPlano())
        assertEquals("1000", d("999.96").cifrasSignificativas(4).textoPlano())
    }

    @Test
    fun ida_y_vuelta_con_double_y_texto() {
        assertEquals("0.1", 0.1.decimal().textoPlano())
        assertEquals("0.00000001", 1e-8.decimal().textoPlano())
        assertEquals("1000000000000000000000000", 1e24.decimal().textoPlano())
        assertEquals(0.3, (0.1.decimal() + 0.2.decimal()).doble())
        assertEquals(-4, d("60000").decimalesUsados())
        assertEquals("-9223372036854775808", Long.MIN_VALUE.decimal().textoPlano())
        listOf("", ".", "1,5", "12abc", "1e", "--1", "0x10", " ").forEach { assertNull(decimalDeTexto(it), it) }
        assertEquals(d("1.50"), d("1.5"))
    }
}
