package com.josemanuel.monera

import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DireccionAlerta
import com.josemanuel.monera.data.alertas.EstadoAlerta
import com.josemanuel.monera.data.alertas.TipoAlerta
import com.josemanuel.monera.data.alertas.UmbralesAlerta
import com.josemanuel.monera.data.alertas.alertasARecalcular
import com.josemanuel.monera.ui.screens.detalleAlerta
import com.josemanuel.monera.ui.screens.formatearUmbral
import com.josemanuel.monera.ui.screens.tituloAlerta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class AlertasTest {

    private fun d(texto: String) = BigDecimal(texto)

    @Test
    fun variacionSeCuentaDesdeElPrecioDeAhora() {
        assertEquals(d("1299.60"), UmbralesAlerta.variacion(d("1368"), d("5"), DireccionAlerta.ABAJO))
        assertEquals(d("1436.40"), UmbralesAlerta.variacion(d("1368"), d("5"), DireccionAlerta.ARRIBA))
    }

    @Test
    fun stakingDivideElObjetivoEntreLasUnidades() {
        // 500 € con 27,36 alpha: avisa cuando 1 alpha valga 18,27 €
        assertEquals(d("18.27"), UmbralesAlerta.staking(d("500"), d("27.36")))
        assertNull(UmbralesAlerta.staking(d("500"), BigDecimal.ZERO))
    }

    @Test
    fun preciosPequenosGuardanOchoCifras() {
        assertEquals(d("0.0012345679"), UmbralesAlerta.redondear(d("0.00123456789")))
    }

    @Test
    fun direccionSegunElPrecioDeAhora() {
        assertEquals(DireccionAlerta.ARRIBA, UmbralesAlerta.direccionHacia(d("0.81"), d("0.73")))
        assertEquals(DireccionAlerta.ABAJO, UmbralesAlerta.direccionHacia(d("0.81"), d("0.95")))
    }

    @Test
    fun ida_y_vuelta_por_firestore() {
        val alerta = Alerta(
            id = "a1", tipo = TipoAlerta.CARTERA, direccion = DireccionAlerta.ARRIBA, umbral = d("20000"),
            nombre = "Tu cartera", objetivo = d("20000"), posiciones = mapOf("bitcoin" to d("0.05")), creada = 7
        )
        val mapa = alerta.aMapa()
        assertEquals("20000", mapa["umbral"])
        assertEquals(20000.0, mapa["umbralNum"])
        assertEquals(alerta, Alerta.desdeMapa("a1", mapa))
    }

    @Test
    fun recalculaPrecioMedioYPausaStakingRetirado() {
        val medio = Alerta(id = "m", tipo = TipoAlerta.PRECIO_MEDIO, direccion = DireccionAlerta.ARRIBA, umbral = d("0.81"), moneda = "ripple")
        val staking = Alerta(id = "s", tipo = TipoAlerta.STAKING, direccion = DireccionAlerta.ARRIBA, umbral = d("18.27"),
            moneda = "celium", objetivo = d("500"), stakingId = "st1")
        val precio = Alerta(id = "p", tipo = TipoAlerta.PRECIO, direccion = DireccionAlerta.ARRIBA, umbral = d("60000"), moneda = "bitcoin")

        val cambios = alertasARecalcular(
            alertas = listOf(medio, staking, precio),
            precioMedio = { if (it == "ripple") d("0.7512") else null },
            unidadesStaking = { null },
            posicionesCartera = emptyMap()
        ).associateBy { it.id }

        assertEquals(d("0.7512"), cambios["m"]?.umbral)
        assertEquals(EstadoAlerta.PAUSADA, cambios["s"]?.estado)
        assertNull(cambios["p"])
    }

    @Test
    fun sinCambiosNoSeReescribe() {
        val medio = Alerta(id = "m", tipo = TipoAlerta.PRECIO_MEDIO, direccion = DireccionAlerta.ARRIBA, umbral = d("0.81"), moneda = "ripple")
        val cambios = alertasARecalcular(listOf(medio), { d("0.81") }, { null }, emptyMap())
        assertTrue(cambios.isEmpty())
    }

    @Test
    fun textosComoEnLasMaquetas() {
        val btc = Alerta(tipo = TipoAlerta.PRECIO, direccion = DireccionAlerta.ARRIBA, umbral = d("60000"), moneda = "bitcoin", nombre = "Bitcoin")
        assertEquals("Bitcoin supera 60.000 €", tituloAlerta(btc))
        val eth = Alerta(tipo = TipoAlerta.VARIACION, direccion = DireccionAlerta.ABAJO, umbral = d("1299.60"), nombre = "Ethereum", porcentaje = d("5"))
        assertEquals("Ethereum cae un 5 %", tituloAlerta(eth))
        assertEquals("Ahora 54.210,00 € · faltan 10,7 %", detalleAlerta(btc, 54210.0))
        assertNotNull(formatearUmbral(d("0.81")))
    }
}
