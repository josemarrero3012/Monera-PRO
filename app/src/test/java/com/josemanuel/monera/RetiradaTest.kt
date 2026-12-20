package com.josemanuel.monera.data.amigos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A2: al restringir lo que ven los amigos se sabe qué retirar sin recalcular la cartera ni tener precios. */
class RetiradaTest {

    private val visible = ConfigAmigos(nivel = NivelPrivacidad.VISIBLE, mostrarRendimiento = true, mostrarWatchlist = true)

    @Test
    fun pasarAPrivadoRetiraTodoMenosElNivel() {
        val retirar = Retirada.camposARetirar(visible, visible.copy(nivel = NivelPrivacidad.PRIVADO))
        assertTrue("composicion" in retirar)
        assertTrue("rendimiento" in retirar)
        assertTrue("watchlist" in retirar)
        assertTrue("novedades" in retirar)
        assertTrue("nivel" !in retirar)
    }

    @Test
    fun pasarASoloComposicionConservaElReparto() {
        val retirar = Retirada.camposARetirar(visible, visible.copy(nivel = NivelPrivacidad.COMPOSICION))
        assertTrue("composicion" !in retirar)
        assertTrue("estilo" in retirar)
        assertTrue("tesis" in retirar)
    }

    @Test
    fun ocultarRendimientoOWatchlistRetiraSoloEso() {
        assertEquals(setOf("rendimiento"), Retirada.camposARetirar(visible, visible.copy(mostrarRendimiento = false)))
        assertEquals(setOf("watchlist", "novedades"), Retirada.camposARetirar(visible, visible.copy(mostrarWatchlist = false)))
    }

    @Test
    fun quitarUnaTesisRetiraTesisYNovedades() {
        val conTesis = visible.copy(tesis = mapOf("Bitcoin" to "Reserva de valor"))
        assertEquals(setOf("tesis", "novedades"), Retirada.camposARetirar(conTesis, conTesis.copy(tesis = emptyMap())))
    }

    @Test
    fun abrirOEditarSinRestringirNoRetiraNada() {
        val privado = visible.copy(nivel = NivelPrivacidad.PRIVADO)
        assertTrue(Retirada.camposARetirar(privado, visible).isEmpty())
        assertTrue(Retirada.camposARetirar(visible, visible.copy(watchlist = listOf("bitcoin"))).isEmpty())
        assertTrue(Retirada.camposARetirar(visible, visible.copy(tesis = mapOf("Bitcoin" to "Nueva"))).isEmpty())
    }
}
