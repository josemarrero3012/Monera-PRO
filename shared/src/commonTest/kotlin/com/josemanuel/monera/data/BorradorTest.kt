package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

/** B2: lo revisado es lo que se guarda. Casos del plan: coma, punto, cambio de cripto, fecha anterior, venta total, nota. */
class BorradorTest {
    private val dia = 24L * 60 * 60 * 1000
    private val finDeHoy = 20 * dia - 1
    private val ahora = finDeHoy - 3_600_000

    private fun compra(cantidad: Double?, precio: Double? = 50_000.0, manual: Boolean = true, fecha: Long? = null, enUnidades: Boolean = false) =
        EntradaOperacion("BITCOIN", TipoEntrada.COMPRA, cantidad, enUnidades, precio, manual, fecha)

    private fun lista(r: Revision): BorradorOperacion = assertIs<Revision.Lista>(r).borrador

    @Test
    fun coma_y_punto_se_leen_igual_y_lo_ambiguo_se_avisa() {
        assertEquals(2000.5, EntradaDecimal.leer("2.000,5"))
        assertEquals(0.25, EntradaDecimal.leer("0.25"))
        assertEquals(0.25, EntradaDecimal.leer("0,25"))
        assertEquals(1500.0, EntradaDecimal.leer("1.500"))
        assertNull(EntradaDecimal.leer("NaN"))
        assertNull(EntradaDecimal.leer("1e5"))
        assertNull(EntradaDecimal.leer("-3"))
        assertTrue(EntradaDecimal.esAmbiguo("1.500"))
        assertFalse(EntradaDecimal.esAmbiguo("1.500,00"))
        assertFalse(EntradaDecimal.esAmbiguo("0.250"))
        val b = lista(revisar(compra(100.0).copy(textos = listOf("1.500")), "9", ahora, finDeHoy))
        assertTrue(AvisoRevision.LECTURA_AMBIGUA in b.avisos)
    }

    @Test
    fun el_borrador_lleva_un_id_estable_y_la_fecha_de_hoy_congelada() {
        val b = lista(revisar(compra(100.0), "9", ahora, finDeHoy)).operacion
        assertEquals("9", b.id)
        assertEquals(ahora, b.fecha)
        assertEquals(0.002, b.totalUnidades)
        // Mismo id en el segundo toque: Firestore escribe el mismo documento, no dos
        assertEquals(b, lista(revisar(compra(100.0), "9", ahora, finDeHoy)).operacion)
    }

    @Test
    fun editar_solo_la_nota_no_recalcula_las_unidades() {
        val original = OperacionEntity("5", "BITCOIN", 100.0, 41_234.56, 3 * dia, false, 0.002425151783)
        val entrada = compra(100.0, precio = 41_234.56, fecha = 3 * dia).copy(nota = "  Binance ")
        val b = lista(revisar(entrada, "9", ahora, finDeHoy, original, cifrasTocadas = false)).operacion
        assertEquals(original.copy(nota = "Binance"), b)
        // Si se tocan las cifras sí se recalculan
        val tocada = lista(revisar(entrada, "9", ahora, finDeHoy, original, cifrasTocadas = true)).operacion
        assertEquals("5", tocada.id)
        assertEquals(MotorFinanciero.unidades(100.0, 41_234.56), tocada.totalUnidades)
    }

    @Test
    fun en_unidades_se_guardan_las_unidades_escritas() {
        val b = lista(revisar(compra(0.123456789, precio = 1000.0, enUnidades = true), "9", ahora, finDeHoy)).operacion
        assertEquals(0.123456789, b.totalUnidades)
        assertEquals(123.456789, b.importeEuros)
    }

    @Test
    fun no_se_aceptan_fechas_futuras() {
        val r = revisar(compra(100.0, fecha = finDeHoy + 1), "9", ahora, finDeHoy)
        assertEquals(listOf("La fecha no puede ser futura"), assertIs<Revision.Errores>(r).errores)
    }

    @Test
    fun un_precio_automatico_en_una_fecha_pasada_se_marca() {
        val pasada = lista(revisar(compra(100.0, manual = false, fecha = 10 * dia), "9", ahora, finDeHoy))
        assertTrue(AvisoRevision.PRECIO_DE_HOY in pasada.avisos)
        // El mismo aviso sale al vender: no puede hablar solo de lo que se pagó
        assertTrue("compra o venta" in AvisoRevision.PRECIO_DE_HOY.texto)
        val hoy = lista(revisar(compra(100.0, manual = false, fecha = finDeHoy - 60_000), "9", ahora, finDeHoy))
        assertFalse(AvisoRevision.PRECIO_DE_HOY in hoy.avisos)
        val manual = lista(revisar(compra(100.0, manual = true, fecha = 10 * dia), "9", ahora, finDeHoy))
        assertFalse(AvisoRevision.PRECIO_DE_HOY in manual.avisos)
    }

    @Test
    fun la_venta_se_compara_con_lo_que_habia_en_su_fecha() {
        val compraTardia = OperacionEntity("1", "BITCOIN", 100.0, 100.0, 15 * dia, false, 1.0)
        val ventaAntes = EntradaOperacion("BITCOIN", TipoEntrada.VENTA, 1.0, true, 100.0, true, 12 * dia)
        assertTrue(AvisoRevision.VENTA_SIN_ORIGEN in lista(revisar(ventaAntes, "9", ahora, finDeHoy, mismasCripto = listOf(compraTardia))).avisos)
        val ventaTotal = ventaAntes.copy(fecha = 16 * dia)
        assertFalse(AvisoRevision.VENTA_SIN_ORIGEN in lista(revisar(ventaTotal, "9", ahora, finDeHoy, mismasCripto = listOf(compraTardia))).avisos)
    }

    @Test
    fun la_comision_de_una_venta_no_puede_superar_el_importe() {
        val venta = EntradaOperacion("BITCOIN", TipoEntrada.VENTA, 10.0, false, 100.0, true, null, comision = 11.0)
        assertEquals(listOf("Revisa la comisión"), assertIs<Revision.Errores>(revisar(venta, "9", ahora, finDeHoy)).errores)
        assertIs<Revision.Errores>(revisar(venta.copy(comision = null), "9", ahora, finDeHoy))
    }

    @Test
    fun saldo_inicial_sin_precio_toma_el_de_hoy_y_lo_dice() {
        val saldo = EntradaOperacion("SOLANA", TipoEntrada.SALDO_INICIAL, 2.0, false, null, false, null, precioMercado = 150.0)
        val b = lista(revisar(saldo, "9", ahora, finDeHoy))
        assertEquals(FECHA_DESCONOCIDA, b.operacion.fecha)
        assertEquals(300.0, b.operacion.importeEuros)
        assertFalse(b.operacion.precioMedioConocido)
        assertTrue(AvisoRevision.SALDO_SIN_PRECIO in b.avisos)
    }
}
