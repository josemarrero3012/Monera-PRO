package com.josemanuel.monera

import com.josemanuel.monera.data.*
import com.josemanuel.monera.data.amigos.*
import com.josemanuel.monera.data.earn.*
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.screens.*
import com.josemanuel.monera.viewmodel.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MotorFinancieroTest {
    private val hoy = 20000 * DIA_MS
    private val inicio = hoy - SIETE_DIAS_MS
    private val btc = MonedaMercado("bitcoin", "BTC", "Bitcoin", "", 100.0, 0.0, evolucion7d = List(168) { 100.0 })
    private val monedas = listOf(btc)
    private val precios = PreciosEarn(monedas)
    private val compra = OperacionEntity("1", "BITCOIN", 100.0, 100.0, inicio, false, 1.0)
    private val stake = Staking(tipo = TipoStaking.NORMAL, cripto = "BITCOIN", cantidad = 0.3,
        fechaInicio = inicio + DIA_MS, salidaCartera = 0.3)

    /** La cuenta de un tramo cualquiera, con el final por defecto en «ahora». */
    private fun tramo(ops: List<OperacionEntity>, s: List<Staking>, p: PreciosEarn, m: List<MonedaMercado>, ahora: Long,
        h: Map<String, EstadoHistorico>, desde: Long, hasta: Long? = null, fijos: Map<Long, EstadoPreciosDia> = emptyMap()) =
        CalculoTramo(ops, s, p, m, ahora, h, fijos, ahora).cuenta(Tramo(desde, hasta))

    @Test fun conservaUnidadesMinimasYGrandesAlEditar() {
        for (u in listOf(0.00000001, 0.00003456, 15482693.328)) {
            assertEquals(u, leerNumero(formatearDecimalEditable(u))!!, 0.0)
            assertEquals(u, leerNumero(formatearUnidades(u))!!, 0.0)
        }
        assertEquals(0.00000001, MotorFinanciero.unidades(0.001, 100000.0), 0.0)
        assertNull(leerNumero("NaN"))
        assertNull(leerNumero("Infinity"))
    }

    @Test fun redondeaSoloAlMostrar() {
        assertEquals("1,00 €", formatearEuros(1.005))
        assertEquals("1,02 €", formatearEuros(1.015))
        assertEquals(0.01, MotorFinanciero.balance(List(10) { compra.copy(importeEuros = 0.001) }).aportado, 0.0)
    }

    @Test fun noQuedanResiduosEnVentaCompleta() {
        val ops = listOf(compra.copy(totalUnidades = 0.1), compra.copy(totalUnidades = 0.2),
            compra.copy(totalUnidades = 0.3, esVenta = true))
        assertTrue(calcularPosiciones(ops, monedas).isEmpty())
        assertEquals(0.0, calcularCoste(ops.reversed()).coste, 0.0)
        assertEquals(calcularCoste(ops), calcularCoste(ops.reversed()))
    }

    @Test fun unaVentaParcialConComisionesCuadraEnTodasLasVistas() {
        val ops = listOf(compra.copy(comisionEuros = 2.0),
            compra.copy(esVenta = true, totalUnidades = 0.5, importeEuros = 60.0, precioUnidad = 120.0,
                comisionEuros = 1.0, fecha = hoy))
        val balance = MotorFinanciero.balance(ops)
        assertEquals(BalanceOperaciones(102.0, 59.0, 43.0, 3.0, 0.0, true), balance)
        val coste = calcularCoste(ops)
        assertEquals(102.0, coste.costeMedio!!, 0.0)
        assertEquals(8.0, coste.gananciaRealizada, 0.0)
        assertEquals(-1.0, coste.gananciaLatente(100.0)!!, 0.0)
        val posiciones = calcularPosiciones(ops, monedas)
        assertEquals(7.0, MotorFinanciero.patrimonio(posiciones) - balance.inversionNeta, 0.0)
        assertEquals(700.0 / 102, calcularRendimiento(ops, posiciones)!!, 1e-10)
    }

    @Test fun saldoSinCosteConocidoNoInventaBeneficios() {
        val saldo = compra.copy(esSaldoInicial = true, precioMedioConocido = false, fecha = 0L)
        val lista = listOf(saldo)
        assertEquals(0.0, MotorFinanciero.balance(lista).aportado, 0.0)
        assertNull(calcularCoste(lista).gananciaLatente(130.0))
        assertNull(calcularRendimiento(lista, calcularPosiciones(lista, monedas)))
        val vendido = calcularCoste(lista + compra.copy(esVenta = true))
        assertFalse(vendido.ventasCompletas)
    }

    @Test fun moverEntreCarteraYEarnNoEsRendimiento() {
        val s = listOf(stake)
        val grafica = calcularGraficaCartera(listOf(compra), s, precios, monedas, hoy, emptyMap(), PeriodoGrafica.SEMANA, hoy)
        val semana = tramo(listOf(compra), s, precios, monedas, hoy, emptyMap(), inicio)
        assertEquals(grafica.desglose, semana.desglose)
        assertEquals(grafica.porActivo, semana.porActivo)
        assertEquals(0.0, semana.desglose!!.resultado, 0.0)
        assertEquals(0.0, semana.porActivo.single().rentabilidad!!, 0.0)
        assertTrue(grafica.puntos.all { it.valor == 100.0 })
    }

    @Test fun parteExternaDelStakingEsAportacion() {
        val s = listOf(stake.copy(salidaCartera = 0.1))
        val d = tramo(listOf(compra), s, precios, monedas, hoy, emptyMap(), inicio).desglose!!
        // La compra es la primera operación: también es dinero que se puso en el tramo
        assertEquals(0.0, d.inicial, 0.0)
        assertEquals(120.0, d.aportacion, 0.0)
        assertEquals(0.0, d.resultado, 0.0)
    }

    @Test fun retiradaConRecompensaInternaOExterna() {
        for (devolver in listOf(true, false)) {
            val s = stake.copy(fechaRetiro = hoy - DIA_MS, cantidadRecibida = 0.33, devueltoACartera = devolver)
            assertEquals(0.03, s.resultadoRetiro()!!.first, 0.0)
            assertEquals(10.0, s.resultadoRetiro()!!.second!!, 0.0)
            val semana = tramo(listOf(compra), listOf(s), precios, monedas, hoy, emptyMap(), inicio)
            assertEquals(3.0, semana.desglose!!.resultado, 0.0)
            assertEquals(3.0, semana.porActivo.single().resultado, 0.0)
            assertEquals(if (devolver) 100.0 else 67.0, semana.desglose!!.aportacion, 0.0)
        }
    }

    @Test fun subnetSinSerieNoUsaElPrecioDeHoyParaElPasado() {
        val s = Staking(tipo = TipoStaking.SUBNET, netuid = 8, fechaInicio = inicio, cantidad = 50.0, taoAportados = 2.0)
        val preciosEarn = PreciosEarn(subnets = listOf(SubnetMercado(8, "alpha", "SN8", 5.0)))
        val semana = tramo(emptyList(), listOf(s), preciosEarn, emptyList(), hoy, emptyMap(), inicio)
        assertEquals(EstadoGrafica.PARCIAL, semana.estado)
        assertNull(semana.desglose)
        assertTrue(semana.limitacion!!.contains("SN8"))
        assertNull(precioStakingEn(s, preciosEarn, inicio, hoy) { _, _ -> null })
        assertEquals(0.2, s.copy(fechaRetiro = hoy, cantidadRecibida = 2.2).resultadoRetiro()!!.first, 0.0)
    }

    @Test fun valorAlEmpezarElTramoNoSeMueveAlActualizar() {
        // La serie del listado no trae horas y se desplaza con cada actualización; el histórico de 7 días sí las trae
        val lunes = hoy - 2 * DIA_MS
        val ops = listOf(compra.copy(totalUnidades = 1.0, fecha = hoy - 5 * DIA_MS))
        val sube = listOf(btc.copy(evolucion7d = List(168) { 50.0 + it }))
        val horas = SeriePrecios((168 downTo 0).map { hoy - it * 3_600_000L to 70.0 })
        val listo = mapOf(claveHistorico("bitcoin", 7) to EstadoHistorico.Listo(horas))
        val luego = hoy + 17 * 60_000L
        val antes = tramo(ops, emptyList(), PreciosEarn(sube), sube, hoy, listo, lunes).desglose!!
        val despues = tramo(ops, emptyList(), PreciosEarn(sube), sube, luego, listo, lunes).desglose!!
        assertEquals(70.0, antes.inicial, 0.0)
        assertEquals(antes.inicial, despues.inicial, 0.0)
    }

    @Test fun precioExactoDelInicioManda() {
        val lunes = hoy - 2 * DIA_MS
        val ops = listOf(compra.copy(totalUnidades = 1.0, fecha = hoy - 5 * DIA_MS))
        // Sin histórico con horas se pide el del instante exacto; llega 70 € y no el del listado (100 €)
        val calculo = CalculoTramo(ops, emptyList(), precios, monedas, hoy, emptyMap(), emptyMap(), hoy)
        assertEquals(listOf(lunes), calculo.preciosQuePedir(Tramo(lunes)))
        val fijos = mapOf(lunes to EstadoPreciosDia.Listo(mapOf("bitcoin" to 70.0)))
        assertEquals(70.0, tramo(ops, emptyList(), precios, monedas, hoy, emptyMap(), lunes, fijos = fijos).desglose!!.inicial, 0.0)
        assertEquals(100.0, tramo(ops, emptyList(), precios, monedas, hoy, emptyMap(), lunes).desglose!!.inicial, 0.0)
    }

    @Test fun tramoSinCoberturaCompletaEmpiezaDondeHayPrecios() {
        // El histórico mensual solo empieza hace 10 días: la cuenta empieza ahí y lo dice.
        val desde = hoy - 14 * DIA_MS
        val ops = listOf(compra.copy(fecha = hoy - 20 * DIA_MS))
        val serie = SeriePrecios((10 downTo 0).map { hoy - it * DIA_MS to 100.0 })
        val listo = mapOf(claveHistorico("bitcoin", 30) to EstadoHistorico.Listo(serie))
        val mes = calcularGraficaCartera(ops, emptyList(), precios, monedas, hoy, listo, PeriodoGrafica.MES, hoy)
        assertEquals(EstadoGrafica.PARCIAL, mes.estado)
        assertTrue(mes.puntos.first().instante >= hoy - 10 * DIA_MS)
        val semana = tramo(ops, emptyList(), precios, monedas, hoy, listo, desde, desde + SIETE_DIAS_MS)
        assertEquals(EstadoGrafica.PARCIAL, semana.estado)
        assertEquals("Histórico parcial", semana.limitacion)
        assertEquals(hoy - 10 * DIA_MS, semana.desglose!!.desde)
        // Con el histórico caído solo quedan los precios de 7 días: de antes no se inventa nada
        val error = mapOf(claveHistorico("bitcoin", 30) to EstadoHistorico.Error)
        assertNull(tramo(ops, emptyList(), precios, monedas, hoy, error, desde, desde + 5 * DIA_MS).desglose)
    }

    @Test fun simulacionSinCotizacionNoCambiaLaBase() = runBlocking {
        val pesos = listOf(PorcentajeCripto("BITCOIN", 100))
        val ops = listOf(compra.copy(fecha = 1L))
        assertNull(simular(ops, monedas, pesos, PeriodoSimulacion.UN_MES, { _, _ -> 0.0 }, hoy))
        val r = simular(ops, monedas, pesos, PeriodoSimulacion.UN_MES, { _, _ -> 80.0 }, hoy)!!
        assertEquals(25.0, r.porcentajeTuyo, 0.0)
        assertEquals(0.0, r.diferencia, 0.0)
    }
}
