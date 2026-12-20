package com.josemanuel.monera.data

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** B4: los dos esquemas se leen igual, las altas no chocan y el orden con fechas iguales es estable. */
class OperacionCodecTest {

    private val antiguo = mapOf<String, Any?>(
        "nombreCriptomoneda" to "BITCOIN", "importeEuros" to 100.0, "precioUnidad" to 50000.0,
        "fecha" to 1_000L, "esVenta" to false, "totalUnidades" to 0.002
    )

    @Test
    fun un_documento_antiguo_con_id_numerico_se_lee_sin_migrar() {
        val op = OperacionCodec.decodificar("184467", antiguo)!!
        assertEquals("184467", op.id)
        assertEquals(0L, op.revision)
        assertEquals(0L, op.creada)
        assertEquals(0.0, op.comisionEuros)
        assertNull(op.nota)
    }

    @Test
    fun ida_y_vuelta_sin_perder_nada() {
        val op = OperacionEntity("aB3dE5fG7hI9jK1lM3nO", "ETHEREUM", 123.45, 2469.0, 5_000L, true, 0.05,
            comisionEuros = 0.99, nota = "Toma de beneficios", revision = 3, creada = 4_000L)
        assertEquals(op, OperacionCodec.decodificar(op.id, OperacionCodec.codificar(op)))
        assertEquals(OperacionCodec.VERSION, OperacionCodec.codificar(op)["version"])
    }

    @Test
    fun cifras_imposibles_o_campos_que_faltan_no_se_leen() {
        assertNull(OperacionCodec.decodificar("1", antiguo - "fecha"))
        assertNull(OperacionCodec.decodificar("1", antiguo + ("importeEuros" to -1.0)))
        assertNull(OperacionCodec.decodificar("1", antiguo + ("totalUnidades" to Double.NaN)))
        assertNull(OperacionCodec.decodificar("", antiguo))
    }

    @Test
    fun cada_guardado_pide_la_revision_siguiente() {
        val nueva = OperacionEntity("x", "BITCOIN", 1.0, 1.0, 1L, false, 1.0, creada = 900L)
        val alta = OperacionCodec.siguiente(nueva, actual = null, ahora = 1_000L)
        assertEquals(1L, alta.revision)
        assertEquals(900L, alta.creada)
        val edicion = OperacionCodec.siguiente(alta.copy(nota = "nota"), actual = alta, ahora = 2_000L)
        assertEquals(2L, edicion.revision)
        assertEquals(900L, edicion.creada)
        // Una operación antigua (revisión 0, sin fecha de alta) pasa a la 1 y no se inventa cuándo se creó
        val vieja = OperacionCodec.decodificar("7", antiguo)!!
        val editada = OperacionCodec.siguiente(vieja, vieja, 3_000L)
        assertEquals(1L, editada.revision)
        assertEquals(0L, editada.creada)
    }

    @Test
    fun los_ids_nuevos_no_chocan_en_diez_mil_altas() {
        val aleatorio = Random(42)
        val ids = List(10_000) { nuevoIdOperacion(aleatorio) }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.length == 20 && it.all(Char::isLetterOrDigit) })
    }

    @Test
    fun con_la_misma_fecha_el_orden_no_depende_de_como_llegan() {
        val a = OperacionEntity("9", "BITCOIN", 1.0, 1.0, 10L, false, 1.0)
        val b = OperacionEntity("10", "BITCOIN", 1.0, 1.0, 10L, false, 1.0)
        val c = OperacionEntity("Zz", "BITCOIN", 1.0, 1.0, 10L, false, 1.0, creada = 5L)
        val esperado = listOf(a, b, c) // ids antiguos por su número (9 antes que 10), después los nuevos
        assertEquals(esperado, listOf(c, b, a).sortedWith(ORDEN_CRONOLOGICO))
        assertEquals(esperado, listOf(b, c, a).sortedWith(ORDEN_CRONOLOGICO))
        assertNotEquals(a.id, b.id)
    }
}
