package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SincronizacionTest {
    private val compra = OperacionEntity("7", "BITCOIN", 100.0, 50000.0, 1_000, false, 0.002)
    private val editada = compra.copy(importeEuros = 120.0, totalUnidades = 0.0024)

    private val alta = CambioOperacion(TipoCambio.GUARDAR, compra, instante = 1)
    private val edicion = CambioOperacion(TipoCambio.GUARDAR, editada, anterior = compra, instante = 2)
    private val borrado = CambioOperacion(TipoCambio.BORRAR, compra, anterior = compra, instante = 3)

    @Test
    fun un_alta_sin_subir_sigue_pendiente_aunque_el_servidor_aun_no_la_tenga() {
        val cambios = mapOf("7" to alta)
        assertEquals(cambios, conciliar(cambios, servidor = emptyMap(), conEscrituraLocal = setOf("7")))
        assertEquals(mapOf("7" to EstadoSync.PENDIENTE), estadosSync(cambios, setOf("7")))
    }

    @Test
    fun el_servidor_con_lo_mismo_confirma_y_se_olvida() {
        assertTrue(conciliar(mapOf("7" to alta), mapOf("7" to compra), emptySet()).isEmpty())
        assertTrue(conciliar(mapOf("7" to borrado), emptyMap(), emptySet()).isEmpty())
    }

    @Test
    fun un_alta_que_no_llega_al_servidor_queda_rechazada_con_su_borrador() {
        val resultado = conciliar(mapOf("7" to alta), emptyMap(), emptySet())
        assertEquals(EstadoCambio.RECHAZADO, resultado.getValue("7").estado)
        assertEquals(compra, resultado.getValue("7").operacion)
        assertEquals(MOTIVO_SIN_CONFIRMAR, resultado.getValue("7").motivo)
        assertEquals(mapOf("7" to EstadoSync.RECHAZADA), estadosSync(resultado, emptySet()))
    }

    @Test
    fun una_edicion_rechazada_conserva_lo_escrito_y_lo_que_habia() {
        val resultado = conciliar(mapOf("7" to edicion), mapOf("7" to compra), emptySet())
        val cambio = resultado.getValue("7")
        assertEquals(EstadoCambio.RECHAZADO, cambio.estado)
        assertEquals(editada, cambio.operacion)
        assertEquals(compra, cambio.anterior)
    }

    @Test
    fun un_borrado_que_vuelve_a_aparecer_se_marca_como_rechazado() {
        val resultado = conciliar(mapOf("7" to borrado), mapOf("7" to compra), emptySet())
        assertEquals(EstadoCambio.RECHAZADO, resultado.getValue("7").estado)
    }

    @Test
    fun los_rechazados_esperan_a_que_decida_el_usuario() {
        val rechazado = mapOf("7" to alta.copy(estado = EstadoCambio.RECHAZADO, motivo = "x"))
        assertEquals(rechazado, conciliar(rechazado, mapOf("7" to compra), emptySet()))
    }

    @Test
    fun solo_cuenta_la_respuesta_del_ultimo_intento() {
        val cambios = emptyMap<String, CambioOperacion>().registrar(alta).registrar(edicion)
        assertEquals(cambios, cambios.confirmar(alta))
        assertEquals(cambios, cambios.rechazar(alta, "tarde"))
        assertTrue(cambios.confirmar(edicion).isEmpty())
        assertEquals(EstadoCambio.RECHAZADO, cambios.rechazar(edicion, "no").getValue("7").estado)
    }

    @Test
    fun un_rechazo_tardio_recupera_un_borrado_que_se_habia_dado_por_bueno() {
        val tras = conciliar(mapOf("7" to borrado), emptyMap(), emptySet())
        assertTrue(tras.isEmpty())
        assertEquals(EstadoCambio.RECHAZADO, tras.rechazar(borrado, "sin permiso").getValue("7").estado)
    }

    @Test
    fun una_cache_vacia_no_es_una_cuenta_vacia() {
        assertEquals(EstadoCarga.CARGANDO, estadoCarga(desdeCache = true, vacia = true))
        assertEquals(EstadoCarga.LISTA, estadoCarga(desdeCache = true, vacia = false))
        assertEquals(EstadoCarga.LISTA, estadoCarga(desdeCache = false, vacia = true))
    }
}
