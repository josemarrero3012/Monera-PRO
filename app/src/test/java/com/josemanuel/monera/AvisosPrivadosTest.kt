package com.josemanuel.monera

import com.josemanuel.monera.avisos.textoAviso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A4 del plan maestro: un aviso solo se enseña a la cuenta a la que va, y sin importes si están ocultos. */
class AvisosPrivadosTest {

    private val titulo = "Bitcoin ha superado los 60.000 €"
    private val cuerpo = "Ahora está a 60.120 €. Toca para ver el detalle."

    @Test
    fun elAvisoDeLaCuentaConSesionSeEnsenaTalCual() {
        assertEquals(titulo to cuerpo, textoAviso(titulo, cuerpo, destino = "ana", sesion = "ana", ocultos = false))
    }

    @Test
    fun elAvisoDeOtraCuentaNoSeEnsena() {
        assertNull(textoAviso(titulo, cuerpo, destino = "ana", sesion = "berto", ocultos = false))
    }

    @Test
    fun sinSesionNoSeEnsenaNada() {
        assertNull(textoAviso(titulo, cuerpo, destino = "ana", sesion = null, ocultos = false))
        assertNull(textoAviso(titulo, cuerpo, destino = null, sesion = null, ocultos = false))
    }

    @Test
    fun conImportesOcultosElTextoEsGenerico() {
        val (t, c) = textoAviso(titulo, cuerpo, destino = "ana", sesion = "ana", ocultos = true)!!
        assertTrue(!t.contains("€") && !c.contains("€") && !t.contains("Bitcoin"))
    }

    @Test
    fun unAvisoAntiguoSinDestinoSeEnsenaSoloConSesion() {
        assertEquals(titulo to cuerpo, textoAviso(titulo, cuerpo, destino = null, sesion = "ana", ocultos = false))
    }
}
