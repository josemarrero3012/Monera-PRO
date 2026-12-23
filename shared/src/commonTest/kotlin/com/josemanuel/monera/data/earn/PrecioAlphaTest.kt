package com.josemanuel.monera.data.earn

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PrecioAlphaTest {

    @Test
    fun siempre_divide_por_mil_millones_tambien_cerca_de_1000() {
        assertEquals(0.000000999, alphaEnTaoDesdeRao(999.0)!!, 1e-18)
        assertEquals(0.000001, alphaEnTaoDesdeRao(1_000.0)!!, 1e-18)
        assertEquals(0.000001001, alphaEnTaoDesdeRao(1_001.0)!!, 1e-18)
        assertEquals(0.0000005, alphaEnTaoDesdeRao(500.0)!!, 1e-18)
        assertEquals(1.0, alphaEnTaoDesdeRao(1_000_000_000.0)!!, 1e-12)
    }

    @Test
    fun cero_negativo_nulo_o_no_finito_no_son_precio() {
        assertNull(alphaEnTaoDesdeRao(null))
        assertNull(alphaEnTaoDesdeRao(0.0))
        assertNull(alphaEnTaoDesdeRao(-3.0))
        assertNull(alphaEnTaoDesdeRao(Double.NaN))
        assertNull(alphaEnTaoDesdeRao(Double.POSITIVE_INFINITY))
    }
}
