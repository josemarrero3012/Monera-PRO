package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.screens.calcularGraficaCartera
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.claveHistorico
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Una sola cuenta: lo que has puesto y lo que has ganado dan lo mismo en todas las pantallas. */
class CuentaTest {
    private val hoy = 20_000 * DIA_MS
    private fun hace(dias: Int) = hoy - dias * DIA_MS
    private val monedas = listOf(moneda("bitcoin", 80_000.0), moneda("solana", 150.0), moneda("bittensor", 300.0))

    private fun moneda(id: String, precio: Double) =
        MonedaMercado(id, id, id, "", precio, 0.0, evolucion7d = List(169) { precio })

    private fun op(cripto: String, importe: Double, precio: Double, dias: Int, venta: Boolean = false, comision: Double = 0.0) =
        OperacionEntity("", cripto, importe, precio, hace(dias), venta, importe / precio, comisionEuros = comision)

    private val operaciones = listOf(
        op("BITCOIN", 1000.0, 50_000.0, 300, comision = 5.0),
        op("BITCOIN", 600.0, 60_000.0, 100, venta = true, comision = 3.0),
        op("SOLANA", 500.0, 100.0, 200, comision = 1.0),
        op("BITTENSOR", 400.0, 200.0, 150).copy(esSaldoInicial = true, precioMedioConocido = true)
    )

    /** 2 TAO salen a staking, y de los 5 SOL uno vuelve con recompensa. */
    private val stakings = listOf(
        Staking("a", TipoStaking.NORMAL, cripto = "BITTENSOR", cantidad = 2.0, fechaInicio = hace(90), salidaCartera = 2.0),
        Staking("b", TipoStaking.NORMAL, cripto = "SOLANA", cantidad = 1.0, fechaInicio = hace(80), salidaCartera = 1.0,
            fechaRetiro = hace(10), cantidadRecibida = 1.1, devueltoACartera = true)
    )

    private fun cuenta(cripto: Criptomoneda, ops: List<OperacionEntity> = operaciones, s: List<Staking> = stakings) =
        cuentaDeCripto(cripto, ops, s, PreciosEarn(monedas), monedas, hoy)

    @Test
    fun has_puesto_son_compras_con_comision_mas_saldo_inicial_menos_ventas() {
        val b = MotorFinanciero.balance(operaciones)
        assertEquals(1506.0, b.aportado)
        assertEquals(597.0, b.recuperado)
        assertEquals(400.0, b.saldosIniciales)
        assertEquals(1309.0, b.puesto)
    }

    @Test
    fun la_ganancia_de_una_cripto_incluye_lo_vendido_y_el_staking() {
        // 0,02 BTC por 1.005 €, se venden 0,01 por 597 €: queda 0,01 (800 €) y faltan por recuperar 408 €
        val btc = assertNotNull(cuenta(Criptomoneda.BITCOIN))
        assertEquals(800.0, btc.tienes, 1e-9)
        assertEquals(408.0, btc.puesto, 1e-9)
        assertEquals(392.0, btc.ganado, 1e-9)
        assertEquals(392.0 / 1005 * 100, assertNotNull(btc.rentabilidad), 1e-9)
        // 5 SOL por 501 € y 0,1 de recompensa
        assertEquals(5.1 * 150 - 501, assertNotNull(cuenta(Criptomoneda.SOLANA)).ganado, 1e-9)
    }

    @Test
    fun la_suma_de_las_criptos_es_la_ganancia_que_ensena_cartera() {
        val historicos = monedas.associate { m ->
            claveHistorico(m.id, PeriodoGrafica.ANO.dias) to
                EstadoHistorico.Listo(SeriePrecios((365 downTo 0).map { hace(it) to m.precioActual }))
        }
        val cartera = calcularGraficaCartera(operaciones, stakings, PreciosEarn(monedas), monedas, hoy, historicos, PeriodoGrafica.TODO, hoy)
        val desglose = assertNotNull(cartera.desglose)
        val cuentas = listOf(Criptomoneda.BITCOIN, Criptomoneda.SOLANA, Criptomoneda.BITTENSOR).associateWith { assertNotNull(cuenta(it)) }
        assertEquals(desglose.resultado, cuentas.values.sumOf { it.ganado }, 1e-9)
        assertEquals(desglose.aportacion, cuentas.values.sumOf { it.puesto }, 1e-9)
        assertEquals(MotorFinanciero.balance(operaciones).puesto, desglose.aportacion, 1e-9)
        cartera.porActivo.forEach { fila ->
            assertEquals(cuentas.getValue(fila.cripto!!).ganado, fila.resultado, 1e-9)
            assertEquals(cuentas.getValue(fila.cripto!!).tienes, fila.valor, 1e-9)
        }
    }

    @Test
    fun un_saldo_sin_precio_medio_cuenta_lo_mismo_que_ensena_operaciones() {
        val ops = listOf(op("BITCOIN", 700.0, 70_000.0, 30).copy(esSaldoInicial = true, precioMedioConocido = false))
        assertEquals(700.0, assertNotNull(cuenta(Criptomoneda.BITCOIN, ops, emptyList())).puesto)
        assertEquals(700.0, loPuesto(ops).total)
    }

    @Test
    fun una_cripto_vendida_entera_conserva_lo_que_dio() {
        val ops = listOf(op("SOLANA", 100.0, 100.0, 30), op("SOLANA", 130.0, 130.0, 10, venta = true))
        val c = assertNotNull(cuenta(Criptomoneda.SOLANA, ops, emptyList()))
        assertEquals(0.0, c.tienes)
        assertEquals(30.0, c.ganado, 1e-9)
    }

    @Test
    fun sin_un_precio_necesario_no_se_inventa_la_cuenta() {
        // Staking que llegó de fuera hace 200 días: sin histórico no se sabe cuánto valía
        val fuera = Staking("c", TipoStaking.NORMAL, cripto = "SOLANA", cantidad = 3.0, fechaInicio = hace(200), salidaCartera = 0.0)
        assertNull(cuenta(Criptomoneda.SOLANA, operaciones, listOf(fuera)))
        val historico = mapOf(claveHistorico("solana", PeriodoGrafica.ANO.dias) to
            EstadoHistorico.Listo(SeriePrecios((365 downTo 0).map { hace(it) to 100.0 })))
        val c = assertNotNull(cuentaDeCripto(Criptomoneda.SOLANA, operaciones, listOf(fuera), PreciosEarn(monedas), monedas, hoy, historico))
        assertEquals(801.0, c.puesto, 1e-9)
        // Sin el precio de hoy tampoco
        assertNull(cuentaDeCripto(Criptomoneda.BITCOIN, operaciones, emptyList(), PreciosEarn(), emptyList(), hoy))
    }

    @Test
    fun operaciones_y_cartera_cuentan_igual_lo_que_no_tiene_compra_o_precio() {
        val ops = listOf(
            op("BITCOIN", 500.0, 50_000.0, 200, comision = 2.0),
            // Se venden 2 SOL con 1 apuntado: cuenta la mitad
            op("SOLANA", 100.0, 100.0, 100),
            op("SOLANA", 240.0, 120.0, 90, venta = true),
            // 2 TAO que ya se tenían, sin precio
            OperacionEntity("", "BITTENSOR", 0.0, 0.0, hace(60), false, 2.0, esSaldoInicial = true, precioMedioConocido = false)
        )
        val historicos = monedas.associate { m ->
            claveHistorico(m.id, PeriodoGrafica.ANO.dias) to
                EstadoHistorico.Listo(SeriePrecios((365 downTo 0).map { hace(it) to m.precioActual }))
        }
        val cartera = assertNotNull(calcularGraficaCartera(ops, emptyList(), PreciosEarn(monedas), monedas, hoy, historicos, PeriodoGrafica.TODO, hoy).desglose)
        val puesto = loPuesto(ops, precioEn = preciosDeEntonces(idsSinPrecio(ops), monedas, hoy, historicos))
        assertEquals(502.0 + 100 - 120 + 2 * 300, puesto.total, 1e-9)
        assertEquals(cartera.aportacion, puesto.total, 1e-9)
        assertEquals(120.0, puesto.ventas, 1e-9)
        assertEquals(0, puesto.sinPrecio)
        assertEquals(true, puesto.ventasSinCompra)
        // Sin saber lo que valían, no se inventa una ganancia: se dice que faltan
        assertEquals(1, loPuesto(ops).sinPrecio)
        assertEquals(482.0, loPuesto(ops).total, 1e-9)
        assertNull(cuentaDesdeSiempre(ops, emptyList(), PreciosEarn(monedas), monedas, hoy) { _, _ -> null })
    }

    @Test
    fun lo_puesto_de_un_filtro_mira_todas_las_operaciones_y_el_staking() {
        val todo = loPuesto(operaciones, stakings)
        assertEquals(1309.0, todo.total, 1e-9)
        assertEquals(false, todo.ventasSinCompra)
        assertEquals(9.0, todo.comisiones, 1e-9)
        val ventas = loPuesto(operaciones, stakings) { it.esVenta }
        assertEquals(-597.0, ventas.total, 1e-9)
        assertEquals(false, ventas.ventasSinCompra)
    }
}
