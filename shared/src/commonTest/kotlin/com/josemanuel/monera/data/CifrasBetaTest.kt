package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.criptosSinCompra
import com.josemanuel.monera.data.earn.posicionConEarn
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.screens.EstadoGrafica
import com.josemanuel.monera.ui.screens.calcularGraficaCartera
import com.josemanuel.monera.ui.screens.CalculoTramo
import com.josemanuel.monera.ui.screens.todo
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.claveHistorico
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Los fallos de cifras que encontró la prueba beta del 25/12/2026, con los números del informe cuando los hay. */
class CifrasBetaTest {
    private val hoy = 20_000 * DIA_MS + 15 * 3_600_000 + 1234
    private fun hace(dias: Int) = hoy - dias * DIA_MS

    private fun moneda(id: String, precio: Double, semana: List<Double> = List(169) { precio }) =
        MonedaMercado(id, id, id, "", precio, 0.0, evolucion7d = semana)

    private fun compra(cripto: String, unidades: Double, precio: Double, fecha: Long, id: String = "") =
        OperacionEntity(id, cripto, unidades * precio, precio, fecha, false, unidades)

    private fun venta(cripto: String, unidades: Double, precio: Double, fecha: Long, id: String = "") =
        OperacionEntity(id, cripto, unidades * precio, precio, fecha, true, unidades)

    private fun grafica(
        ops: List<OperacionEntity>, periodo: PeriodoGrafica, monedas: List<MonedaMercado>, stakings: List<Staking> = emptyList(),
        precios: PreciosEarn = PreciosEarn(monedas), historicos: Map<String, EstadoHistorico> = emptyMap()
    ) = calcularGraficaCartera(ops, stakings, precios, monedas, hoy, historicos, periodo, hoy)

    /** Un precio al día desde hace [dias]. */
    private fun historico(id: String, periodo: PeriodoGrafica, dias: Int = periodo.dias, precio: (Int) -> Double) =
        claveHistorico(id, periodo.dias) to EstadoHistorico.Listo(SeriePrecios((dias downTo 0).map { hace(it) to precio(it) }))

    /* ── C1 · Coste y ganancia con staking ── */

    @Test
    fun la_ganancia_habla_de_las_mismas_unidades_que_se_ven() {
        // 5 TAO a 200 €, 4 en staking; hoy a 296 €. La fila enseña 1 TAO: gana 96 €, no 480 €
        val ops = listOf(compra("BITTENSOR", 5.0, 200.0, hace(20)))
        val stake = Staking("s", TipoStaking.NORMAL, cripto = "BITTENSOR", cantidad = 4.0, fechaInicio = hace(10), salidaCartera = 4.0)
        val p = posicionConEarn(Criptomoneda.BITTENSOR, ops, listOf(stake))
        assertEquals(1.0, p.disponibles)
        assertEquals(5.0, p.total)
        assertEquals(200.0, p.costeMedio)
        assertEquals(96.0, p.gananciaDisponible(296.0))
        assertEquals(480.0, p.gananciaLatente(296.0))
    }

    @Test
    fun la_recompensa_entra_sin_coste_y_no_borra_el_de_las_demas() {
        // 10 SOL a 100 €, todas en staking, vuelven 10,5
        val ops = listOf(compra("SOLANA", 10.0, 100.0, hace(20)))
        val stake = Staking("s", TipoStaking.NORMAL, cripto = "SOLANA", cantidad = 10.0, fechaInicio = hace(10), salidaCartera = 10.0,
            fechaRetiro = hace(1), cantidadRecibida = 10.5, devueltoACartera = true)
        val p = posicionConEarn(Criptomoneda.SOLANA, ops, listOf(stake))
        assertEquals(10.5, p.total)
        assertTrue(p.costeConocido)
        assertEquals(1000.0, p.coste.coste)
        assertEquals(50.0, p.gananciaLatente(100.0))
    }

    @Test
    fun los_tao_de_una_subnet_se_llevan_su_coste_y_vuelven_con_el() {
        val ops = listOf(compra("BITTENSOR", 5.0, 200.0, hace(20)))
        val subnet = Staking("s", TipoStaking.SUBNET, netuid = 51, cantidad = 80.0, fechaInicio = hace(10), salidaCartera = 2.0, taoAportados = 2.0)
        val fuera = posicionConEarn(Criptomoneda.BITTENSOR, ops, listOf(subnet))
        assertEquals(3.0, fuera.total)
        assertEquals(200.0, fuera.costeMedio)
        val dentro = posicionConEarn(Criptomoneda.BITTENSOR, ops,
            listOf(subnet.copy(fechaRetiro = hace(1), cantidadRecibida = 2.5, devueltoACartera = true)))
        assertEquals(5.5, dentro.total)
        assertEquals(1000.0, dentro.coste.coste)
        assertTrue(dentro.costeConocido)
    }

    @Test
    fun un_staking_que_no_salio_de_la_cartera_no_tiene_coste_conocido() {
        val ops = listOf(compra("SOLANA", 1.0, 100.0, hace(20)))
        val ajeno = Staking("s", TipoStaking.NORMAL, cripto = "SOLANA", cantidad = 4.0, fechaInicio = hace(10))
        val p = posicionConEarn(Criptomoneda.SOLANA, ops, listOf(ajeno))
        assertEquals(5.0, p.total)
        assertNull(p.costeMedio)
        assertNull(p.gananciaLatente(120.0))
    }

    /* ── C2 · La primera compra es una aportación ── */

    @Test
    fun la_primera_compra_no_es_un_saldo_que_ya_tenias() {
        val d = grafica(listOf(compra("BITCOIN", 1.0, 100.0, hace(2))), PeriodoGrafica.SEMANA, listOf(moneda("bitcoin", 110.0, List(169) { 100.0 }))).desglose!!
        assertEquals(0.0, d.inicial)
        assertEquals(100.0, d.aportacion)
        assertEquals(10.0, d.resultado)
        assertEquals(10.0, d.rentabilidad)
    }

    @Test
    fun un_tramo_que_empieza_antes_de_la_primera_compra_empieza_de_cero() {
        val monedas = listOf(moneda("bitcoin", 110.0, List(169) { 100.0 }))
        val d = CalculoTramo(listOf(compra("BITCOIN", 1.0, 100.0, hace(2))), emptyList(), PreciosEarn(monedas), monedas, hoy, emptyMap())
            .cuenta(Tramo(hace(4))).desglose!!
        assertEquals(0.0, d.inicial)
        assertEquals(100.0, d.aportacion)
    }

    @Test
    fun todo_cuenta_lo_puesto_y_lo_ganado_desde_la_primera_operacion() {
        // 1 BTC a 100 € hace 6 años (antes de los precios que hay), otro a 200 €; venta de medio a 300 €. Hoy, 400 €
        val ops = listOf(compra("BITCOIN", 1.0, 100.0, hace(2200)), compra("BITCOIN", 1.0, 200.0, hace(100)), venta("BITCOIN", 0.5, 300.0, hace(50)))
        val g = grafica(ops, PeriodoGrafica.TODO, listOf(moneda("bitcoin", 400.0)), historicos = mapOf(historico("bitcoin", PeriodoGrafica.CINCO_ANOS) { 150.0 }))
        val d = g.desglose!!
        assertEquals(0.0, d.inicial)
        assertEquals(150.0, d.aportacion)
        assertEquals(600.0, d.final)
        assertEquals(450.0, d.resultado)
        assertEquals(150.0, d.rentabilidad)
        assertEquals(rendimientoTotal(ops, valorarPosiciones(ops, ::claveCartera) { 400.0 }), d.rentabilidad)
    }

    /* ── C3 · Vender más de lo apuntado ── */

    @Test
    fun vender_lo_que_no_consta_no_es_ganar() {
        // Tiene 1 y vende 3 a 100 €: se cobra 1 unidad conocida, el resto es una compra sin apuntar
        val ops = listOf(compra("BITCOIN", 1.0, 100.0, hace(30)), venta("BITCOIN", 3.0, 100.0, hace(2)))
        for (periodo in listOf(PeriodoGrafica.SEMANA, PeriodoGrafica.TODO)) {
            val d = grafica(ops, periodo, listOf(moneda("bitcoin", 100.0)), historicos = mapOf(historico("bitcoin", PeriodoGrafica.MES) { 100.0 }, historico("bitcoin", PeriodoGrafica.ANO) { 100.0 })).desglose!!
            assertEquals(0.0, d.resultado, 1e-9, periodo.etiqueta)
        }
        assertEquals(listOf(Criptomoneda.BITCOIN to 2.0), criptosSinCompra(ops, emptyList()))
        // Al apuntar la compra que faltaba, el aviso se va y la cuenta sigue cuadrando
        val completas = ops + compra("BITCOIN", 2.0, 100.0, hace(31))
        assertTrue(criptosSinCompra(completas, emptyList()).isEmpty())
        assertEquals(0.0, grafica(completas, PeriodoGrafica.SEMANA, listOf(moneda("bitcoin", 100.0))).desglose!!.resultado)
    }

    @Test
    fun una_compra_despues_de_vender_de_mas_se_ve_entera() {
        val ops = listOf(compra("ETHEREUM", 1.0, 50.0, hace(6)), venta("BITCOIN", 1.0, 100.0, hace(3)), compra("BITCOIN", 1.0, 100.0, hace(2)))
        val d = grafica(ops, PeriodoGrafica.SEMANA, listOf(moneda("bitcoin", 100.0), moneda("ethereum", 50.0))).desglose!!
        assertEquals(0.0, d.resultado)
        assertEquals(150.0, d.aportacion)
        assertEquals(150.0, d.final)
        val bitcoin = ops.filter { it.nombreCriptomoneda == "BITCOIN" }
        val p = posicionConEarn(Criptomoneda.BITCOIN, bitcoin, emptyList())
        assertEquals(1.0, p.disponibles)
        assertEquals(100.0, p.costeMedio)
        assertEquals(1.0, valorarPosiciones(bitcoin, ::claveCartera) { 100.0 }.single().unidades)
        // La venta sigue sin su compra: solo la cubre una de ese día o anterior
        assertEquals(1.0, p.coste.unidadesSinCompra)
        assertEquals(hace(3), p.coste.ventaSinCompra)
        val cubierta = posicionConEarn(Criptomoneda.BITCOIN, bitcoin + compra("BITCOIN", 1.0, 80.0, hace(3)), emptyList())
        assertEquals(0.0, cubierta.coste.unidadesSinCompra)
        assertNull(cubierta.coste.ventaSinCompra)
        assertEquals(1.0, cubierta.disponibles)
    }

    @Test
    fun la_grafica_acaba_en_lo_que_ensena_la_cartera_tras_vender_de_mas() {
        val ops = listOf(compra("BITCOIN", 1.0, 100.0, hace(6)), venta("BITCOIN", 3.0, 100.0, hace(4)), compra("BITCOIN", 0.5, 100.0, hace(1)))
        val g = grafica(ops, PeriodoGrafica.SEMANA, listOf(moneda("bitcoin", 100.0)))
        assertEquals(50.0, g.desglose!!.final)
        assertEquals(0.0, g.desglose!!.resultado, 1e-9)
    }

    @Test
    fun una_venta_con_fecha_sin_hora_va_detras_de_la_compra_de_ese_dia() {
        val dia = 19_990 * DIA_MS
        val ops = listOf(compra("BITCOIN", 1.0, 100.0, dia + 15 * 3_600_000 + 77), venta("BITCOIN", 1.0, 130.0, dia))
        assertTrue(criptosSinCompra(ops, emptyList()).isEmpty())
        assertEquals(30.0, calcularCoste(ops).gananciaRealizada)
    }

    @Test
    fun mas_staking_del_que_se_tiene_no_inventa_ganancia() {
        val stake = Staking("s", TipoStaking.NORMAL, cripto = "SOLANA", cantidad = 5.0, fechaInicio = hace(3), salidaCartera = 5.0)
        val ops = listOf(compra("SOLANA", 1.0, 100.0, hace(30)))
        val monedas = listOf(moneda("solana", 100.0))
        assertEquals(0.0, grafica(ops, PeriodoGrafica.SEMANA, monedas, listOf(stake)).desglose!!.resultado)
        val retirado = stake.copy(fechaRetiro = hace(1), cantidadRecibida = 5.0, devueltoACartera = true)
        assertEquals(0.0, grafica(ops, PeriodoGrafica.SEMANA, monedas, listOf(retirado)).desglose!!.resultado)
    }

    /* ── A3 · Saldo inicial sin precio ni fecha ── */

    @Test
    fun un_saldo_sin_precio_ni_fecha_cuenta_desde_que_se_apunto() {
        // 0,5 BTC apuntados hoy hace un rato; BTC ha caído esta semana. La app decía −1.973 €
        val saldo = OperacionEntity("1", "BITCOIN", 40_000.0, 80_000.0, FECHA_DESCONOCIDA, false, 0.5, esSaldoInicial = true,
            precioMedioConocido = false, creada = hoy - 3_600_000)
        val baja = List(169) { 84_000.0 - it * (4_000.0 / 168) }
        val monedas = listOf(moneda("bitcoin", 80_000.0, baja))
        val g = grafica(listOf(saldo), PeriodoGrafica.SEMANA, monedas)
        assertEquals(0.0, g.desglose!!.resultado, 30.0)
        assertTrue(g.desdePrimeraOperacion)
        // Con precio medio sí se tenía desde antes: la semana es la de siempre
        val conPrecio = grafica(listOf(saldo.copy(precioMedioConocido = true)), PeriodoGrafica.SEMANA, monedas).desglose!!
        assertEquals(-2_000.0, conPrecio.resultado, 1e-6)
    }

    /* ── A4 · Subnets sin histórico ── */

    @Test
    fun una_subnet_sin_precios_antiguos_no_recorta_toda_la_cartera() {
        val ops = listOf(compra("BITCOIN", 1.0, 100.0, hace(300)), compra("BITTENSOR", 2.0, 100.0, hace(300)))
        val subnet = Staking("s", TipoStaking.SUBNET, netuid = 51, cantidad = 20.0, fechaInicio = hace(200), salidaCartera = 2.0, taoAportados = 2.0)
        val monedas = listOf(moneda("bitcoin", 100.0), moneda("bittensor", 100.0))
        val precios = PreciosEarn(monedas, listOf(SubnetMercado(51, "alfa", "SN51", 12.0, List(169) { 11.0 })))
        val historicos = mapOf(historico("bitcoin", PeriodoGrafica.ANO) { 100.0 }, historico("bittensor", PeriodoGrafica.ANO) { 100.0 })
        val g = grafica(ops, PeriodoGrafica.ANO, monedas, listOf(subnet), precios, historicos)
        assertEquals(EstadoGrafica.LISTA, g.estado)
        assertEquals(hace(300), g.puntos.first().instante)
        assertEquals(300.0, g.desglose!!.aportacion)
        assertEquals(40.0, g.desglose!!.resultado)
        assertEquals(listOf(subnet to hace(7)), g.estimados)
        // Con el histórico del token alpha no hace falta estimar nada
        val conToken = subnet.copy(idCoinGecko = "alfa")
        val completo = grafica(ops, PeriodoGrafica.ANO, monedas, listOf(conToken), precios, historicos + historico("alfa", PeriodoGrafica.ANO) { 10.5 })
        assertTrue(completo.estimados.isEmpty())
        assertEquals(EstadoGrafica.LISTA, completo.estado)
    }

    /* ── M1 · El mismo principio da la misma cifra ── */

    @Test
    fun un_ano_y_cinco_anos_coinciden_si_todo_empezo_este_ano() {
        // Incluye un saldo inicial con su precio medio: cuenta por lo que costó en los tres periodos
        val saldo = OperacionEntity("2", "BITCOIN", 100.0, 100.0, hace(180), false, 1.0, esSaldoInicial = true)
        val ops = listOf(compra("BITCOIN", 1.0, 100.0, hace(180)), saldo)
        val monedas = listOf(moneda("bitcoin", 130.0))
        val historicos = mapOf(historico("bitcoin", PeriodoGrafica.ANO) { 100.0 + it % 7 }, historico("bitcoin", PeriodoGrafica.CINCO_ANOS) { 90.0 })
        val ano = grafica(ops, PeriodoGrafica.ANO, monedas, historicos = historicos).desglose
        assertNotNull(ano)
        assertEquals(ano, grafica(ops, PeriodoGrafica.CINCO_ANOS, monedas, historicos = historicos).desglose)
        assertEquals(60.0, ano.resultado)
        assertEquals(ano, grafica(ops, PeriodoGrafica.TODO, monedas, historicos = historicos).desglose)
        fun historico(ops: List<OperacionEntity>) = CalculoTramo(ops, emptyList(), PreciosEarn(monedas), monedas, hoy, historicos).run { historicoPara(todo()) }
        assertEquals(PeriodoGrafica.ANO, historico(ops))
        assertNull(historico(listOf(ops.first().copy(fecha = hace(3)))))
    }

    /* ── A2 · Números con punto y coma ── */

    @Test
    fun los_dos_formatos_se_leen_bien_y_lo_dudoso_se_pregunta() {
        assertEquals(1234.56, EntradaDecimal.leer("1,234.56"))
        assertEquals(1234.56, EntradaDecimal.leer("1.234,56"))
        assertEquals(1234567.0, EntradaDecimal.leer("1,234,567"))
        assertEquals(1234567.5, EntradaDecimal.leer("1.234.567,5"))
        assertEquals(100.5, EntradaDecimal.leer("100.5"))
        assertEquals(1500.25, EntradaDecimal.leer("1500,25"))
        assertEquals(2000.0, EntradaDecimal.leer("2 000"))
        assertNull(EntradaDecimal.leer("12.34,5"))
        assertNull(EntradaDecimal.leer("1,23,4"))
        assertEquals(70.0 to 70_000.0, EntradaDecimal.lecturas("70,000"))
        assertEquals(1.5 to 1_500.0, EntradaDecimal.lecturas("1.500"))
        assertNull(EntradaDecimal.lecturas("0.250"))
        assertNull(EntradaDecimal.lecturas("1.500,00"))
    }

    @Test
    fun un_precio_muy_lejos_del_de_mercado_se_avisa_solo_si_es_reciente() {
        fun avisos(precio: Double, fecha: Long?) = (revisar(
            EntradaOperacion("BITCOIN", TipoEntrada.COMPRA, 100.0, false, precio, true, fecha, precioMercado = 80_000.0), "1", hoy, hoy
        ) as Revision.Lista).borrador.avisos
        assertTrue(AvisoRevision.PRECIO_LEJANO in avisos(80.0, null))
        assertFalse(AvisoRevision.PRECIO_LEJANO in avisos(79_000.0, null))
        assertFalse(AvisoRevision.PRECIO_LEJANO in avisos(300.0, hace(3000)))
    }
}
