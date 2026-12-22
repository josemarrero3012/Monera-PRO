package com.josemanuel.monera.data

import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DireccionAlerta
import com.josemanuel.monera.data.alertas.EstadoAlerta
import com.josemanuel.monera.data.alertas.TipoAlerta
import com.josemanuel.monera.data.alertas.alertasARecalcular
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** C10: sin datos con los que vigilar, las alertas que dependen de tu cartera se pausan en vez de seguir con los de antes. */
class RecalculoAlertasTest {
    private fun d(texto: String) = decimalDeTexto(texto)!!

    private val cartera = Alerta(
        id = "c", tipo = TipoAlerta.CARTERA, direccion = DireccionAlerta.ABAJO, umbral = d("1000"),
        posiciones = mapOf("bitcoin" to d("0.01"))
    )
    private val medio = Alerta(id = "m", tipo = TipoAlerta.PRECIO_MEDIO, direccion = DireccionAlerta.ARRIBA, umbral = d("0.81"), moneda = "ripple")

    @Test
    fun cartera_vacia_y_sin_precio_medio_se_pausan() {
        val cambios = alertasARecalcular(listOf(cartera, medio), { null }, { null }, emptyMap()).associateBy { it.id }
        assertEquals(EstadoAlerta.PAUSADA, cambios["c"]?.estado)
        assertEquals(EstadoAlerta.PAUSADA, cambios["m"]?.estado)
    }

    @Test
    fun si_ya_estaban_en_pausa_no_se_reescriben() {
        val pausadas = listOf(cartera.copy(estado = EstadoAlerta.PAUSADA), medio.copy(estado = EstadoAlerta.PAUSADA))
        assertTrue(alertasARecalcular(pausadas, { null }, { null }, emptyMap()).isEmpty())
    }

    @Test
    fun con_posiciones_nuevas_se_actualizan_sin_pausar() {
        val cambios = alertasARecalcular(listOf(cartera), { null }, { null }, mapOf("bitcoin" to d("0.02")))
        assertEquals(EstadoAlerta.ACTIVA, cambios.single().estado)
        assertEquals(0, cambios.single().posiciones.getValue("bitcoin").compareTo(d("0.02")))
    }
}
