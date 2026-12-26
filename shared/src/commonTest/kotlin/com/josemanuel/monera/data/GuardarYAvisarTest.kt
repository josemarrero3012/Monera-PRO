package com.josemanuel.monera.data

import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DireccionAlerta
import com.josemanuel.monera.data.alertas.EstadoAlerta
import com.josemanuel.monera.data.alertas.TipoAlerta
import com.josemanuel.monera.data.alertas.avisosSinVer
import com.josemanuel.monera.data.alertas.paraRestaurar
import com.josemanuel.monera.data.alertas.vigilaLoMismoQue
import com.josemanuel.monera.data.alertas.yaSeCumple
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.posicionConEarn
import com.josemanuel.monera.data.earn.unidadesQueFaltan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Los fallos de la prueba beta al guardar y al avisar: A1, A5, A7, M10, M13 y B3. */
class GuardarYAvisarTest {
    private val compra = OperacionEntity(
        id = "a", nombreCriptomoneda = "BITCOIN", importeEuros = 100.0, precioUnidad = 50_000.0, fecha = 1_000,
        esVenta = false, totalUnidades = 0.002
    )
    private val alerta = Alerta(
        id = "x", tipo = TipoAlerta.PRECIO, direccion = DireccionAlerta.ARRIBA, umbral = decimalDeTexto("70000")!!,
        moneda = "bitcoin", nombre = "Bitcoin"
    )

    @Test
    fun guardarDosVecesLaMismaOperacionNoEsOtroCambio() {
        val guardada = OperacionCodec.siguiente(compra, null, 5_000)
        assertTrue(OperacionCodec.yaGuardada(compra, guardada))
        assertFalse(OperacionCodec.yaGuardada(compra, null))
        assertFalse(OperacionCodec.yaGuardada(compra.copy(nota = "otra"), guardada))
    }

    @Test
    fun deshacerUnBorradoEmpiezaOtraVezEnLaPrimeraRevision() {
        // Las reglas solo aceptan un alta con revisión 1, aunque la borrada fuera por la 4
        assertEquals(1, OperacionCodec.siguiente(compra.copy(revision = 4, creada = 9), null, 5_000).revision)
    }

    @Test
    fun ponerEnStakingMasDeLoQueSeTiene() {
        assertEquals(9.5, unidadesQueFaltan(20.0, 10.5))
        assertEquals(20.0, unidadesQueFaltan(20.0, 0.0))
        assertEquals(0.0, unidadesQueFaltan(10.5, 10.5))
        assertEquals(0.0, unidadesQueFaltan(0.3, 0.1 + 0.2)) // el redondeo no es una falta
    }

    @Test
    fun loQueFaltabaSeApuntaComoSaldoInicialYNoInventaGanancia() {
        val sol = OperacionEntity("b", "SOLANA", 1_000.0, 100.0, 1_000, false, 10.0)
        val entrada = EntradaOperacion(
            cripto = "SOLANA", tipo = TipoEntrada.SALDO_INICIAL, cantidad = unidadesQueFaltan(20.0, 10.0),
            precio = 100.0, precioManual = true, fecha = null, precioMercado = 142.0
        )
        val saldo = assertIs<Revision.Lista>(revisar(entrada, "c", 5_000, 6_000)).borrador.operacion
        val staking = Staking(id = "s", tipo = TipoStaking.NORMAL, cripto = "SOLANA", cantidad = 20.0, fechaInicio = 2_000, salidaCartera = 20.0)
        val posicion = posicionConEarn(Criptomoneda.SOLANA, listOf(sol, saldo), listOf(staking))
        assertEquals(20.0, posicion.total)
        assertEquals(0.0, posicion.disponibles)
        assertEquals(100.0, posicion.costeMedio)
        assertEquals(20 * 42.0, posicion.gananciaLatente(142.0))
    }

    @Test
    fun unaAlertaQueYaSeCumpleLoDice() {
        assertEquals(true, alerta.yaSeCumple(78_125.0))
        assertEquals(false, alerta.yaSeCumple(69_999.0))
        assertNull(alerta.yaSeCumple(null))
        assertEquals(true, alerta.copy(direccion = DireccionAlerta.ABAJO).yaSeCumple(65_000.0))
        // En las de staking el umbral es por unidad y lo que se ve es el valor de toda la posición
        val staking = alerta.copy(tipo = TipoAlerta.STAKING, umbral = decimalDeTexto("200")!!, objetivo = decimalDeTexto("2000")!!)
        assertEquals(false, staking.yaSeCumple(1_500.0))
    }

    @Test
    fun dosAlertasIguales() {
        assertTrue(alerta.vigilaLoMismoQue(alerta.copy(id = "y", umbral = decimalDeTexto("70000.00")!!)))
        assertFalse(alerta.vigilaLoMismoQue(alerta.copy(umbral = decimalDeTexto("71000")!!)))
        assertFalse(alerta.vigilaLoMismoQue(alerta.copy(direccion = DireccionAlerta.ABAJO)))
        assertFalse(alerta.vigilaLoMismoQue(alerta.copy(moneda = "ethereum")))
    }

    @Test
    fun loQueHanAvisadoDesdeLaUltimaVez() {
        val vieja = alerta.copy(id = "1", ultimoAviso = 100)
        val nueva = alerta.copy(id = "2", ultimoAviso = 300)
        val otra = alerta.copy(id = "3", ultimoAviso = 200)
        assertEquals(listOf("2", "3"), avisosSinVer(listOf(vieja, alerta, otra, nueva), vistoHasta = 100).map { it.id })
    }

    @Test
    fun unaAlertaBorradaVuelveEnUnEstadoQueAceptanLasReglas() {
        assertEquals(EstadoAlerta.PAUSADA, alerta.copy(estado = EstadoAlerta.AVISADA).paraRestaurar().estado)
        assertEquals(EstadoAlerta.ACTIVA, alerta.copy(estado = EstadoAlerta.DISPARADA).paraRestaurar().estado)
    }
}
