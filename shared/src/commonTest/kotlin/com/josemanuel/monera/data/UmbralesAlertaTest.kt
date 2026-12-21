package com.josemanuel.monera.data

import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DireccionAlerta
import com.josemanuel.monera.data.alertas.TipoAlerta
import com.josemanuel.monera.data.alertas.UmbralesAlerta
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Los umbrales de las alertas, iguales en Android (BigDecimal) y en iOS (NSDecimalNumber). */
class UmbralesAlertaTest {
    private fun d(texto: String) = decimalDeTexto(texto)!!

    @Test
    fun caida_y_subida_del_5() {
        assertEquals(0, UmbralesAlerta.variacion(d("1368"), d("5"), DireccionAlerta.ABAJO).compareTo(d("1299.60")))
        assertEquals(0, UmbralesAlerta.variacion(d("1368"), d("5"), DireccionAlerta.ARRIBA).compareTo(d("1436.40")))
    }

    @Test
    fun precios_pequenos_con_8_cifras() {
        assertEquals(0, UmbralesAlerta.redondear(d("0.000123456789")).compareTo(d("0.00012345679")))
    }

    @Test
    fun texto_invalido() {
        assertNull(decimalDeTexto("12abc"))
        assertNull(decimalDeTexto(""))
    }

    @Test
    fun lee_lo_que_escribe() {
        val a = Alerta(tipo = TipoAlerta.PRECIO, direccion = DireccionAlerta.ARRIBA, umbral = d("60000"), moneda = "bitcoin", nombre = "Bitcoin")
        val leida = Alerta.desdeMapa("x", a.aMapa())!!
        assertEquals(0, leida.umbral.compareTo(a.umbral))
        assertEquals("bitcoin", leida.moneda)
    }
}
