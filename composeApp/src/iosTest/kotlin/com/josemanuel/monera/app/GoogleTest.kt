package com.josemanuel.monera.app

import kotlin.test.Test
import kotlin.test.assertEquals

class GoogleTest {
    /** El ejemplo del apéndice B del RFC 7636 (PKCE). */
    @Test
    fun el_reto_de_pkce_es_el_del_estandar() =
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", sha256("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
}
