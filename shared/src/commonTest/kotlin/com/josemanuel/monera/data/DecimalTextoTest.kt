package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Texto editable de las cifras del formulario: igual en Android (BigDecimal) y en iOS (NSDecimalNumber). */
class DecimalTextoTest {
    @Test
    fun texto_sin_ceros_ni_exponente() {
        assertEquals("1500", 1500.0.decimal().textoPlano())
        assertEquals("0.00001", 0.00001.decimal().textoPlano())
        assertEquals("0.0000001", 1e-7.decimal().textoPlano())
        assertEquals("969.0056415478615", 969.0056415478615.decimal().textoPlano())
        assertEquals("0", 0.0.decimal().textoPlano())
    }

    @Test
    fun redondeo_al_par() {
        assertEquals("0.12", 0.125.decimal().redondear(2).textoPlano())
        assertEquals("0.14", 0.135.decimal().redondear(2).textoPlano())
        assertEquals(0.333333333333333333, (1L.decimal().entre(3L.decimal())).redondear(18).doble(), 0.0)
    }
}
