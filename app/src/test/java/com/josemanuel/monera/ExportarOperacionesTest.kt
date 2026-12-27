package com.josemanuel.monera

import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.ui.screens.operacionesEnCsv
import java.util.GregorianCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportarOperacionesTest {
    private fun op(id: String, dia: Int, nota: String? = null, unidades: Double = 0.00000001) = OperacionEntity(
        id = id, nombreCriptomoneda = "BITCOIN", importeEuros = 1250.5, precioUnidad = 78125.0,
        fecha = GregorianCalendar(2026, 11, dia).timeInMillis, esVenta = dia == 2, totalUnidades = unidades, nota = nota
    )

    private fun lineas(vararg ops: OperacionEntity) = operacionesEnCsv(ops.toList()).removePrefix("\uFEFF").trimEnd().split("\r\n")

    @Test
    fun vaDeLaMasAntiguaALaMasRecienteConComaDecimalYSinNotacionCientifica() {
        val filas = lineas(op("b", 2), op("a", 1))
        assertEquals("01/12/2026;Compra;Bitcoin;BTC;0,00000001;78125;1250,5;0;", filas[1].replace(",0;", ";"))
        assertTrue(filas[2].startsWith("02/12/2026;Venta;"))
    }

    @Test
    fun unSaldoSinPrecioMedioDejaVaciosElPrecioYElImporte() {
        val saldo = op("a", 1, unidades = 2.0).copy(esSaldoInicial = true, precioMedioConocido = false, precioUnidad = 0.0, importeEuros = 0.0)
        assertTrue(lineas(saldo)[1].startsWith("01/12/2026;Saldo inicial;Bitcoin;BTC;2;;;"))
    }

    @Test
    fun lasNotasNoRompenLasColumnasNiSeEjecutanComoFormulas() {
        val filas = lineas(op("a", 1, "dice \"hola\"; adiós"), op("b", 3, "=1+1"))
        assertTrue(filas[1].endsWith(";\"dice \"\"hola\"\"; adiós\""))
        assertTrue(filas[2].endsWith(";'=1+1"))
    }
}
