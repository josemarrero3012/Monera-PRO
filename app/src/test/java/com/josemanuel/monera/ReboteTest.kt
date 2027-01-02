package com.josemanuel.monera

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource.Companion.UserInput
import com.josemanuel.monera.ui.components.Rebote
import com.josemanuel.monera.ui.components.arrastreDeRebote
import com.josemanuel.monera.ui.components.rebote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReboteTest {
    private val tope = 56f

    @Test
    fun `por mucho que baje el dedo la pantalla no pasa del tope`() {
        var anterior = 0f
        for (dedo in listOf(1f, 20f, 100f, 400f, 900f, 5_000f, 1_000_000f)) {
            val hueco = rebote(dedo, tope)
            assertTrue("$dedo deja $hueco", hueco > anterior && hueco <= tope)
            assertEquals(-hueco, rebote(-dedo, tope), 0f)
            anterior = hueco
        }
        assertEquals(0f, rebote(0f, tope), 0f)
    }

    @Test
    fun `el arrastre se recupera de lo que se ve`() {
        for (dedo in listOf(-700f, -3f, 0f, 12f, 250f)) assertEquals(dedo, arrastreDeRebote(rebote(dedo, tope), tope), 0.5f)
    }

    @Test
    fun `al volver el dedo primero se recoge el hueco y luego se mueve la lista`() {
        val efecto = Rebote(tope)
        var lista = 0f
        // La lista está al principio: solo puede avanzar (delta negativo)
        fun mover(dedo: Float) = efecto.applyToScroll(Offset(0f, dedo), UserInput) { d ->
            val usado = if (d.y < 0f) d.y else d.y.coerceAtMost(-lista)
            lista += usado
            Offset(0f, usado)
        }

        mover(300f)
        assertEquals(0f, lista, 0f)
        assertEquals(rebote(300f, tope), efecto.visto.y, 0.01f)
        assertTrue(efecto.isInProgress)

        mover(-200f)
        assertEquals(0f, lista, 0f)
        assertEquals(rebote(100f, tope), efecto.visto.y, 0.01f)

        mover(-150f)
        assertEquals(-50f, lista, 0.01f)
        assertFalse(efecto.isInProgress)

        // En un mismo movimiento, la lista llega a su borde y lo que sobra pasa al hueco
        mover(80f)
        assertEquals(0f, lista, 0.01f)
        assertEquals(rebote(30f, tope), efecto.visto.y, 0.01f)
    }
}
