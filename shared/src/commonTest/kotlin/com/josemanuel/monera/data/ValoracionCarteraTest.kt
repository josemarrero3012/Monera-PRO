package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Casos del plan maestro (B3): una sola valoración, con Earn y con precios que faltan. */
class ValoracionCarteraTest {

    private fun compra(id: Int, cripto: String, importe: Double, precio: Double, unidades: Double) =
        OperacionEntity(id.toString(), cripto, importe, precio, id.toLong(), false, unidades)

    /** Movimiento sin precio que generan los stakings: sale de la cartera hacia Earn. */
    private fun aEarn(id: Int, cripto: String, unidades: Double) =
        OperacionEntity(id.toString(), cripto, 0.0, 0.0, id.toLong(), true, unidades)

    private val clave: (OperacionEntity) -> String = { it.nombreCriptomoneda }

    @Test
    fun sol_entera_en_earn_cuenta_una_vez_y_no_es_cartera_vacia() {
        val ops = listOf(compra(1, "SOLANA", 100.0, 100.0, 1.0), aEarn(2, "SOLANA", 1.0))
        val v = valorarCartera(ops, clave, { 100.0 }, listOf(ActivoEarn("SOLANA", 1.0, 100.0)))

        assertTrue(v.disponibles.isEmpty())
        assertEquals(0.0, v.valorDisponible)
        assertEquals(100.0, v.valorEarn)
        assertEquals(100.0, v.total)
        assertEquals(EstadoValoracion.COMPLETA, v.estado)
        assertTrue(v.soloEarn)
    }

    @Test
    fun una_subnet_sin_precio_deja_la_valoracion_parcial_y_no_suma_cero_en_silencio() {
        val ops = listOf(compra(1, "BITCOIN", 900.0, 900.0, 1.0))
        val v = valorarCartera(ops, clave, { 900.0 }, listOf(ActivoEarn("SN51", 20.0, null)))

        assertEquals(900.0, v.total)
        assertEquals(EstadoValoracion.PARCIAL, v.estado)
        assertEquals(listOf("SN51"), v.faltantes)
        assertFalse(v.earnCompleto)
    }

    @Test
    fun con_el_precio_de_la_subnet_el_total_incluye_earn() {
        val ops = listOf(compra(1, "BITCOIN", 900.0, 900.0, 1.0))
        val v = valorarCartera(ops, clave, { 900.0 }, listOf(ActivoEarn("SN51", 20.0, 10.0)))

        assertEquals(1100.0, v.total)
        assertEquals(EstadoValoracion.COMPLETA, v.estado)
        assertTrue(v.faltantes.isEmpty())
    }

    @Test
    fun sin_precio_de_mercado_se_estima_con_la_ultima_operacion_y_se_marca() {
        val ops = listOf(compra(1, "BITCOIN", 100.0, 100.0, 1.0))
        val v = valorarCartera(ops, clave, { null }, emptyList())

        assertEquals(100.0, v.total)
        assertEquals(EstadoValoracion.PARCIAL, v.estado)
        assertEquals(listOf("BITCOIN"), v.faltantes)
    }

    @Test
    fun sin_nada_no_hay_activos() {
        val v = valorarCartera(emptyList(), clave, { null }, emptyList())
        assertEquals(EstadoValoracion.SIN_ACTIVOS, v.estado)
        assertEquals(0.0, v.total)
        assertFalse(v.soloEarn)
    }
}
