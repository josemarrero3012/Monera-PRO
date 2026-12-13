package com.josemanuel.monera

import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.data.SeriePrecios
import com.josemanuel.monera.data.calcularCoste
import com.josemanuel.monera.data.desgloseVariacion
import com.josemanuel.monera.data.flujosDeCaja
import com.josemanuel.monera.ui.screens.leerNumero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de los cálculos del rediseño: coste medio, flujos de caja y desglose aportación / resultado. */
class CalculosFinancierosTest {

    private fun compra(importe: Double, precio: Double, fecha: Long, comision: Double = 0.0) = OperacionEntity(
        nombreCriptomoneda = "BITCOIN", importeEuros = importe, precioUnidad = precio, fecha = fecha,
        esVenta = false, totalUnidades = importe / precio, comisionEuros = comision
    )

    private fun venta(importe: Double, precio: Double, fecha: Long, comision: Double = 0.0) = OperacionEntity(
        nombreCriptomoneda = "BITCOIN", importeEuros = importe, precioUnidad = precio, fecha = fecha,
        esVenta = true, totalUnidades = importe / precio, comisionEuros = comision
    )

    @Test
    fun costeMedioIncluyeComisiones() {
        val coste = calcularCoste(listOf(compra(100.0, 50.0, 1, comision = 2.0), compra(100.0, 100.0, 2)))
        assertEquals(3.0, coste.unidades, 1e-9)
        assertEquals(202.0, coste.coste, 1e-9)
        assertEquals(202.0 / 3, coste.costeMedio!!, 1e-9)
        assertEquals(3 * 80.0 - 202.0, coste.gananciaLatente(80.0)!!, 1e-9)
        assertFalse(coste.hayVentas)
    }

    @Test
    fun ventaRealizaGananciaConCosteMedio() {
        // 2 unidades a 50 € (coste 100), vende 1 a 80 € con 1 € de comisión
        val coste = calcularCoste(listOf(compra(100.0, 50.0, 1), venta(80.0, 80.0, 2, comision = 1.0)))
        assertEquals(1.0, coste.unidades, 1e-9)
        assertEquals(50.0, coste.coste, 1e-9)
        assertEquals(80.0 - 1.0 - 50.0, coste.gananciaRealizada, 1e-9)
        assertTrue(coste.hayVentas)
    }

    @Test
    fun venderMasDeLoRegistradoNoInventaGanancia() {
        // Tiene 1 unidad (coste 50) y vende 2 a 60 €: solo cuenta la unidad conocida
        val coste = calcularCoste(listOf(compra(50.0, 50.0, 1), venta(120.0, 60.0, 2)))
        assertEquals(0.0, coste.unidades, 1e-9)
        assertEquals(60.0 - 50.0, coste.gananciaRealizada, 1e-9)
        assertNull(coste.costeMedio)
    }

    @Test
    fun flujosSeparanCompraVentaYMovimientosInternos() {
        val ops = listOf(
            compra(100.0, 50.0, 10, comision = 1.0),
            venta(40.0, 40.0, 20, comision = 0.5),
            // Movimiento interno de Earn: importe 0, no es flujo
            OperacionEntity(nombreCriptomoneda = "BITCOIN", importeEuros = 0.0, precioUnidad = 0.0, fecha = 30, esVenta = true, totalUnidades = 0.5)
        )
        val flujos = flujosDeCaja(ops, desde = 0, hasta = 100)
        assertEquals(listOf(10L to 101.0, 20L to -39.5), flujos)
    }

    @Test
    fun saldoInicialSeValoraAlPrecioDeEseDia() {
        val saldo = OperacionEntity(
            nombreCriptomoneda = "BITCOIN", importeEuros = 500.0, precioUnidad = 50.0, fecha = 10,
            esVenta = false, totalUnidades = 10.0, esSaldoInicial = true
        )
        val flujos = flujosDeCaja(listOf(saldo), 0, 100) { _, _ -> 70.0 }
        assertEquals(700.0, flujos.single().second, 1e-9)
    }

    @Test
    fun unaAportacionNoEsGanancia() {
        // Empieza con 1000 €, aporta 500 € a mitad y termina con 1500 €: resultado 0
        val serie = listOf(PuntoEvolucion(0, 1000.0), PuntoEvolucion(50, 1500.0), PuntoEvolucion(100, 1500.0))
        val d = desgloseVariacion(serie, listOf(50L to 500.0))
        assertNotNull(d)
        assertEquals(500.0, d!!.variacion, 1e-9)
        assertEquals(500.0, d.aportacion, 1e-9)
        assertEquals(0.0, d.resultado, 1e-9)
        assertEquals(0.0, d.rentabilidad!!, 1e-9)
    }

    @Test
    fun rentabilidadDietzModificado() {
        // 1000 € al inicio, +500 € a mitad, final 1650 €: resultado 150 sobre base 1000 + 500 · 0,5 = 1250
        val serie = listOf(PuntoEvolucion(0, 1000.0), PuntoEvolucion(100, 1650.0))
        val d = desgloseVariacion(serie, listOf(50L to 500.0))!!
        assertEquals(150.0, d.resultado, 1e-9)
        assertEquals(150.0 / 1250.0 * 100, d.rentabilidad!!, 1e-9)
    }

    @Test
    fun sinNadaInvertidoNoHayRentabilidad() {
        val serie = listOf(PuntoEvolucion(0, 0.0), PuntoEvolucion(100, 0.0))
        assertNull(desgloseVariacion(serie, emptyList())!!.rentabilidad)
    }

    @Test
    fun seriePreciosNoInventaFueraDeSuRango() {
        val hora = 3_600_000L
        val serie = SeriePrecios(listOf(100 * hora to 10.0, 100 * hora + 1_000_000L to 20.0))
        // Más de 3 horas antes del primer dato: no hay precio
        assertNull(serie.precioEn(90 * hora))
        assertEquals(10.0, serie.precioEn(100 * hora + 100_000L)!!, 1e-9)
        assertEquals(20.0, serie.precioEn(100 * hora + 900_000L)!!, 1e-9)
    }

    @Test
    fun leerNumeroAdmiteFormatoEspanol() {
        assertEquals(2000.5, leerNumero("2.000,5")!!, 1e-9)
        assertEquals(1500.0, leerNumero("1.500")!!, 1e-9)
        assertEquals(0.25, leerNumero("0.25")!!, 1e-9)
        assertNull(leerNumero(""))
    }
}
