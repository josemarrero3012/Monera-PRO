package com.josemanuel.monera

import com.josemanuel.monera.data.CambioOperacion
import com.josemanuel.monera.data.CodecCambios
import com.josemanuel.monera.data.EstadoCambio
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.TipoCambio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** B1: los cambios sin resolver sobreviven al cierre de la app tal cual se escribieron. */
class CambiosGuardadosTest {
    private val compra = OperacionEntity("7", "BITCOIN", 100.0, 50000.0, 1_000, false, 0.002, comisionEuros = 0.5, nota = "DCA")

    @Test
    fun ida_y_vuelta_sin_perder_nada() {
        val cambios = listOf(
            CambioOperacion(TipoCambio.GUARDAR, compra, instante = 1),
            CambioOperacion(TipoCambio.BORRAR, compra.copy(id = "8", nota = null), anterior = compra.copy(id = "8", nota = null),
                estado = EstadoCambio.RECHAZADO, motivo = "El servidor no lo ha aceptado", instante = 2)
        )
        assertEquals(cambios, CodecCambios.decodificar(CodecCambios.codificar(cambios)))
    }

    @Test
    fun un_texto_danado_no_rompe_la_app() {
        assertTrue(CodecCambios.decodificar("{no es json").isEmpty())
        assertTrue(CodecCambios.decodificar(null).isEmpty())
        assertTrue(CodecCambios.decodificar("[{\"tipo\":\"GUARDAR\"}]").isEmpty())
    }
}
