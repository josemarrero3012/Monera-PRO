package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Se ejecutan en Android (JVM) y en el simulador de iOS: los dos tienen que dar lo mismo. */
class ValoracionTest {

    private fun op(
        id: Int, cripto: String, importe: Double, precio: Double, unidades: Double,
        fecha: Long = id.toLong(), venta: Boolean = false, comision: Double = 0.0
    ) = OperacionEntity(id.toString(), cripto, importe, precio, fecha, venta, unidades, comisionEuros = comision)

    @Test
    fun los_decimales_no_arrastran_errores_de_coma_flotante() {
        assertEquals(0.3, MotorFinanciero.suma(0.1, 0.2))
        assertEquals(0.3, MotorFinanciero.producto(0.1, 3.0))
        assertEquals(listOf(0.1, 0.2, 0.3).sumaDecimal { it }, 0.6)
        assertEquals(1.0E-7, 1.0E-7.decimal().doble())
        assertEquals(12345678.9, 12345678.9.decimal().doble())
    }

    @Test
    fun la_division_redondea_igual_en_las_dos_plataformas() {
        assertEquals(33.333333333333336, MotorFinanciero.unidades(100.0, 3.0))
        assertEquals(0.000025, MotorFinanciero.unidades(1.0, 40000.0))
        assertEquals(50.0, MotorFinanciero.porcentaje(5.0, 10.0))
        assertNull(MotorFinanciero.porcentaje(5.0, 0.0))
        assertTrue(1.5.decimal() > 1.0.decimal())
        assertEquals(0, 1.0.decimal().compareTo(1L.decimal()))
        assertEquals(-1, (-2.0).decimal().signo())
    }

    @Test
    fun coste_medio_y_ganancia_realizada_con_comisiones() {
        val ops = listOf(
            op(1, "BITCOIN", 100.0, 100.0, 1.0, comision = 1.0),
            op(2, "BITCOIN", 200.0, 200.0, 1.0, comision = 1.0),
            op(3, "BITCOIN", 300.0, 300.0, 1.0, venta = true, comision = 2.0)
        )
        val coste = calcularCoste(ops)
        assertEquals(1.0, coste.unidades)
        assertEquals(151.0, coste.coste)
        assertEquals(147.0, coste.gananciaRealizada) // 298 recibidos − 151 de coste
        assertEquals(151.0, coste.costeMedio)
        assertEquals(99.0, coste.gananciaLatente(250.0))
        assertTrue(coste.ventasCompletas)
    }

    @Test
    fun vender_mas_de_lo_que_consta_deja_las_ventas_incompletas() {
        val coste = calcularCoste(listOf(op(1, "ETH", 10.0, 10.0, 1.0), op(2, "ETH", 40.0, 20.0, 2.0, venta = true)))
        assertFalse(coste.ventasCompletas)
        assertEquals(0.0, coste.unidades)
    }

    @Test
    fun valora_con_precio_de_mercado_y_si_falta_con_el_de_la_ultima_operacion() {
        val ops = listOf(
            op(1, "BITCOIN", 100.0, 100.0, 1.0),
            op(2, "ETHEREUM", 10.0, 10.0, 1.0),
            op(3, "ETHEREUM", 40.0, 20.0, 2.0),
            op(4, "SOLANA", 5.0, 5.0, 1.0),
            op(5, "SOLANA", 6.0, 6.0, 1.0, venta = true)
        )
        val posiciones = valorarPosiciones(ops, { it.nombreCriptomoneda }) { if (it == "BITCOIN") 250.0 else null }
        assertEquals(listOf("BITCOIN", "ETHEREUM"), posiciones.map { it.clave })
        assertEquals(250.0, posiciones[0].valor)
        assertTrue(posiciones[0].precioDeMercado)
        assertEquals(20.0, posiciones[1].precio)
        assertFalse(posiciones[1].precioDeMercado)
        assertEquals(310.0, MotorFinanciero.patrimonio(posiciones, earn = 0.0))
        assertEquals(320.0, MotorFinanciero.patrimonio(posiciones, earn = 10.0))
    }

    @Test
    fun rendimiento_total_cuenta_lo_recuperado_en_ventas() {
        val ops = listOf(
            op(1, "BITCOIN", 100.0, 100.0, 1.0),
            op(2, "BITCOIN", 200.0, 200.0, 1.0),
            op(3, "BITCOIN", 300.0, 300.0, 1.0, venta = true)
        )
        val posiciones = valorarPosiciones(ops, { it.nombreCriptomoneda }) { 250.0 }
        // (250 de valor + 300 recuperados − 300 invertidos) / 300
        assertEquals(83.33333333333333, rendimientoTotal(ops, posiciones)!!, 1e-12)
    }

    @Test
    fun la_rentabilidad_es_sobre_lo_que_habia_mas_lo_comprado() {
        val serie = listOf(PuntoEvolucion(0, 100.0), PuntoEvolucion(10, 210.0))
        val desglose = desgloseVariacion(serie, listOf(5L to 100.0))!!
        assertEquals(110.0, desglose.variacion)
        assertEquals(10.0, desglose.resultado)
        // 10 sobre los 100 que había y los 100 comprados
        assertEquals(5.0, desglose.rentabilidad!!, 1e-12)
        // Comprar tarde y caer nunca da una pérdida mayor que todo lo puesto, y vender no cambia sobre qué se calcula
        val tarde = desgloseVariacion(listOf(PuntoEvolucion(0, 0.0), PuntoEvolucion(100, 40.0)), listOf(90L to 100.0, 95L to -20.0))!!
        assertEquals(-40.0, tarde.rentabilidad!!, 1e-12)
        assertNull(desgloseVariacion(serie.take(1), emptyList()))
    }
}
