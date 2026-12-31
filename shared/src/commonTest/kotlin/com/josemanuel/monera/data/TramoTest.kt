package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.screens.CalculoTramo
import com.josemanuel.monera.ui.screens.EstadoGrafica
import com.josemanuel.monera.ui.screens.calcularGraficaCartera
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.EstadoPreciosDia
import com.josemanuel.monera.viewmodel.claveHistorico
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** La cuenta de un tramo cualquiera: tenías + pusiste + ganaste = tienes, en total, por cripto y por operación. */
class TramoTest {
    private val hoy = 20_000 * DIA_MS
    private fun hace(dias: Int) = hoy - dias * DIA_MS

    private val criptos = listOf(Criptomoneda.BITCOIN, Criptomoneda.ETHEREUM, Criptomoneda.SOLANA, Criptomoneda.CARDANO, Criptomoneda.BITTENSOR)
    private val base = listOf(78_000.0, 2_640.0, 142.0, .42, 296.0)
    private fun precio(id: String, t: Long): Double {
        val i = criptos.indexOfFirst { it.idCoinGecko == id }
        val d = (hoy - t).toDouble() / DIA_MS
        if (i < 0) return 12.5 * exp(-.001 * d + .1 * sin(d / 9))
        return base[i] * exp(-.0006 * d + .22 * sin(d / (60 + 9 * i)) + .05 * sin(d / (4 + i)))
    }
    private val monedas = criptos.map { c ->
        MonedaMercado(c.idCoinGecko, c.simbolo, c.nombre, "", precio(c.idCoinGecko, hoy), 0.0,
            evolucion7d = List(169) { precio(c.idCoinGecko, hoy - (168 - it) * 3_600_000L) })
    }
    private val precios = PreciosEarn(monedas, listOf(SubnetMercado(51, "celium", "lium", precio("celium", hoy), List(169) { precio("celium", hoy - (168 - it) * 3_600_000L) })))
    private fun serie(id: String, dias: Int, paso: Long) = SeriePrecios((0..(dias * DIA_MS / paso)).map { hoy - dias * DIA_MS + it * paso }.map { it to precio(id, it) })
    private val historicos = (criptos.map { it.idCoinGecko } + "celium").flatMap { id ->
        listOf(claveHistorico(id, 30) to serie(id, 30, 3_600_000L), claveHistorico(id, 365) to serie(id, 365, DIA_MS), claveHistorico(id, 1827) to serie(id, 1827, 7 * DIA_MS))
    }.associate { (k, v) -> k to EstadoHistorico.Listo(v) }

    private fun op(i: Int, dias: Int, euros: Double, venta: Boolean = false, id: String = "$i-$dias") = hace(dias).let { t ->
        val p = precio(criptos[i].idCoinGecko, t)
        OperacionEntity(id, criptos[i].name, euros, p, t, venta, euros / p, comisionEuros = .75)
    }

    /** 120 operaciones en tres años, con ventas de lo que se tiene. */
    private val muchas = Random(7).let { azar ->
        (0 until 120).map { n ->
            val i = if (n % 3 != 0) 0 else azar.nextInt(criptos.size)
            val venta = n > 40 && n % 11 == 0
            op(if (venta) 0 else i, 1090 - n * 9 - azar.nextInt(8), if (venta) 60.0 else 40.0 + azar.nextInt(160), venta, "op$n")
        }
    }
    private val stakings = listOf(
        Staking("a", TipoStaking.SUBNET, netuid = 51, nombreSubnet = "lium", idCoinGecko = "celium", cantidad = 3.0, fechaInicio = hace(240), salidaCartera = .1, taoAportados = .1),
        Staking("b", TipoStaking.NORMAL, cripto = "SOLANA", cantidad = .2, fechaInicio = hace(200), salidaCartera = .2, fechaRetiro = hace(40), cantidadRecibida = .23, devueltoACartera = true),
        Staking("c", TipoStaking.NORMAL, cripto = "CARDANO", cantidad = 50.0, fechaInicio = hace(120))
    )

    private fun calculo(ops: List<OperacionEntity>, s: List<Staking> = emptyList(), dias: Map<Long, EstadoPreciosDia> = emptyMap(), h: Map<String, EstadoHistorico> = historicos) =
        CalculoTramo(ops, s, precios, monedas, hoy, h, dias, hoy)

    private fun centimos(x: Double) = (x * 100).roundToLong()

    private fun comprobar(c: CalculoTramo, tramo: Tramo) {
        val k = c.cuenta(tramo)
        val d = assertNotNull(k.desglose, "sin cuenta en $tramo: ${k.limitacion}")
        assertEquals(d.final, d.inicial + d.aportacion + d.resultado, 1e-6)
        assertEquals(d.resultado, k.porActivo.sumOf { it.resultado }, 1e-6)
        for (a in k.porActivo) {
            val lineas = c.lineas(tramo, a.cripto ?: continue, k)
            // Lo mismo que se lee arriba: tienes, menos lo que tenías, menos lo que pusiste, cada cifra ya redondeada
            assertEquals(centimos(ganadoAlCentimo(a.inicial, a.aportacion, a.valor)), lineas.sumOf { centimos(it.ganado) }, "${a.nombre} en $tramo: $lineas")
        }
    }

    @Test
    fun cualquier_tramo_cuadra_en_total_por_cripto_y_por_operacion() {
        val azar = Random(3)
        for (s in listOf(emptyList(), stakings)) {
            val c = calculo(muchas, s)
            repeat(60) {
                val (a, b) = listOf(azar.nextInt(1, 1100), azar.nextInt(0, 1100)).sortedDescending()
                if (a - b >= 1) comprobar(c, Tramo(hace(a), if (b == 0) null else hace(b) - 1))
            }
        }
    }

    @Test
    fun nunca_se_pierde_mas_de_lo_que_habia_y_se_compro() {
        val azar = Random(11)
        val c = calculo(muchas)
        repeat(80) {
            val (a, b) = listOf(azar.nextInt(1, 1100), azar.nextInt(0, 1100)).sortedDescending()
            if (a - b < 1) return@repeat
            val k = c.cuenta(Tramo(hace(a), if (b == 0) null else hace(b) - 1))
            for (r in k.porActivo.mapNotNull { it.rentabilidad } + listOfNotNull(k.desglose?.rentabilidad)) assertTrue(r >= -100.0, "$r % de $a a $b")
        }
    }

    @Test
    fun la_cuenta_de_una_cripto_se_sabe_sin_historicos_solo_desde_el_principio() {
        val c = calculo(muchas, h = emptyMap())
        val todo = Tramo(assertNotNull(c.primera))
        val siempre = assertNotNull(c.cuentaDe(Criptomoneda.BITCOIN, todo))
        assertEquals(assertNotNull(calculo(muchas).cuentaDe(Criptomoneda.BITCOIN, todo)).resultado, siempre.resultado, .01)
        assertEquals(centimos(siempre.resultado), c.lineas(todo, Criptomoneda.BITCOIN).sumOf { centimos(it.ganado) })
        // Para lo demás solo hay la semana del listado, y la cuenta dice desde cuándo es
        assertTrue(assertNotNull(c.cuentaDe(Criptomoneda.BITCOIN, Tramo(hace(300)))).desde >= hace(8))
    }

    @Test
    fun un_tramo_no_empieza_antes_de_que_haya_precios() {
        assertEquals(hace(300), calculo(listOf(op(0, 300, 100.0))).principio)
        // De hace siete años: los precios empiezan hace cinco
        val vieja = calculo(listOf(op(0, 300, 100.0).copy(fecha = hace(2_555))))
        assertEquals(PeriodoGrafica.TODO.inicio(hoy) + 14 * DIA_MS, vieja.principio)
        // Un saldo sin fecha tampoco cuenta desde 1970
        assertTrue(calculo(listOf(op(0, 300, 100.0).copy(fecha = 0L))).principio > hace(2_000))
    }

    @Test
    fun dos_tramos_seguidos_suman_lo_mismo_que_uno_solo() {
        val c = calculo(muchas, stakings)
        fun ganado(t: Tramo) = assertNotNull(c.cuenta(t).desglose).resultado
        assertEquals(ganado(Tramo(hace(500), null)), ganado(Tramo(hace(500), hace(200) - 1)) + ganado(Tramo(hace(200), null)), 1e-6)
    }

    @Test
    fun desde_la_primera_operacion_es_la_misma_cuenta_que_todo() {
        // Con los mismos precios: el histórico de «Todo»
        val soloTodo = historicos.filterKeys { it.endsWith("@1827") }
        val todo = assertNotNull(calcularGraficaCartera(muchas, stakings, precios, monedas, hoy, soloTodo, PeriodoGrafica.TODO, hoy).desglose)
        val c = calculo(muchas, stakings, h = soloTodo)
        val tramo = assertNotNull(c.cuenta(Tramo(assertNotNull(c.primera) - DIA_MS / 2)).desglose)
        assertEquals(0.0, tramo.inicial)
        assertEquals(todo.final, tramo.final, 1e-9)
        assertEquals(todo.aportacion, tramo.aportacion, .5)
        assertEquals(assertNotNull(todo.rentabilidad), assertNotNull(tramo.rentabilidad), .05)
    }

    @Test
    fun el_dia_de_inicio_entra_en_el_tramo_aunque_la_operacion_no_lleve_hora() {
        val compra = op(0, 100, 200.0)
        val c = calculo(listOf(op(0, 300, 100.0), compra))
        assertEquals(200.75, assertNotNull(c.cuenta(Tramo(hace(100))).desglose).aportacion, 1e-9)
        assertEquals(0.0, assertNotNull(c.cuenta(Tramo(hace(100) + 1)).desglose).aportacion)
        assertEquals(0.0, assertNotNull(c.cuenta(Tramo(hace(200), hace(100) - 1)).desglose).aportacion)
    }

    @Test
    fun lo_ganado_al_vender_queda_en_la_venta_y_lo_demas_en_cada_compra() {
        val ops = listOf(op(0, 300, 100.0, id = "1"), op(0, 200, 300.0, id = "2"), op(0, 100, 150.0, venta = true, id = "3"))
        val c = calculo(ops)
        val lineas = c.lineas(Tramo(hace(300)), Criptomoneda.BITCOIN)
        assertEquals(listOf(TipoLinea.COMPRA, TipoLinea.COMPRA, TipoLinea.VENTA), lineas.map { it.tipo })
        val u = ops.map { it.totalUnidades }
        val parte = u[2] / (u[0] + u[1])
        val coste = parte * (100.75 + 300.75)
        assertEquals(149.25 - coste, lineas[2].ganado, .011)
        assertEquals(1 - parte, lineas[0].queda, 1e-9)
        assertEquals((1 - parte) * (u[1] * 78_000 * precio("bitcoin", hoy) / 78_000 - 300.75), lineas[1].ganado, .011)
    }

    @Test
    fun lo_que_ya_tenias_cuenta_en_una_sola_linea() {
        val c = calculo(muchas)
        val tramo = Tramo(hace(400), hace(150) - 1)
        val k = c.cuenta(tramo)
        val lineas = c.lineas(tramo, Criptomoneda.BITCOIN, k)
        assertEquals(1, lineas.count { it.tipo == TipoLinea.ANTES })
        assertEquals(TipoLinea.ANTES, lineas.first().tipo)
        assertTrue(lineas.drop(1).all { it.fecha in tramo.desde..assertNotNull(tramo.hasta) })
        assertEquals(muchas.count { it.nombreCriptomoneda == "BITCOIN" && it.fecha in tramo.desde..tramo.hasta!! }, lineas.size - 1)
    }

    @Test
    fun de_lo_que_ya_tenias_queda_lo_mismo_que_de_cada_compra() {
        // Cinco compras antes del tramo y, dentro, otra y una venta de la cuarta parte de todo
        val compras = (0 until 5).map { op(0, 400 - it * 10, 100.0, id = "c$it") } + op(0, 200, 100.0, id = "dentro")
        val todas = compras.sumOf { it.totalUnidades }
        val venta = op(0, 50, 100.0, venta = true, id = "v").let { it.copy(totalUnidades = todas / 4, importeEuros = todas / 4 * it.precioUnidad) }
        val lineas = calculo(compras + venta).lineas(Tramo(hace(300)), Criptomoneda.BITCOIN)
        assertEquals(listOf(TipoLinea.ANTES, TipoLinea.COMPRA, TipoLinea.VENTA), lineas.map { it.tipo })
        assertEquals(.75, lineas[0].queda, 1e-9)
        assertEquals(.75, lineas[1].queda, 1e-9)
        val antes = compras.take(5).sumOf { it.totalUnidades } * precio("bitcoin", hace(300) - 1)
        assertEquals(antes * .75, lineas[0].base, antes * .01)
    }

    @Test
    fun una_recompensa_y_una_subnet_tienen_su_linea() {
        val ops = listOf(op(2, 300, 100.0), op(4, 300, 100.0))
        val sol = calculo(ops, stakings.filter { it.id == "b" }).lineas(Tramo(hace(300)), Criptomoneda.SOLANA)
        assertEquals(listOf(TipoLinea.COMPRA, TipoLinea.RECOMPENSA), sol.map { it.tipo })
        assertEquals(.03 * precio("solana", hoy), sol[1].ganado, .011)
        val tao = calculo(ops, stakings.filter { it.id == "a" }).lineas(Tramo(hace(300)), Criptomoneda.BITTENSOR)
        assertEquals(listOf(TipoLinea.COMPRA, TipoLinea.STAKING), tao.map { it.tipo })
        assertEquals(1.0, tao[0].queda)
    }

    @Test
    fun una_venta_sin_compra_no_inventa_ganancia() {
        val c = calculo(listOf(op(0, 200, 100.0, venta = true)))
        val lineas = c.lineas(Tramo(hace(200)), Criptomoneda.BITCOIN)
        assertTrue(lineas.isEmpty() || lineas.single().let { it.sinCompra && it.ganado == 0.0 })
    }

    @Test
    fun el_precio_exacto_del_extremo_manda_sobre_el_de_la_semana() {
        val soloTodo = historicos.filterKeys { it.endsWith("@1827") }
        val desde = hace(703) // entre dos precios semanales
        val sin = calculo(listOf(op(0, 900, 100.0)), h = soloTodo)
        val tramo = Tramo(desde, hace(401) - 1)
        assertTrue(sin.afinando(tramo))
        val instantes = sin.preciosQuePedir(tramo)
        assertEquals(listOf(desde, hace(401)), instantes)
        val dias = instantes.associateWith { t -> EstadoPreciosDia.Listo(mapOf("bitcoin" to 12_345.0)) }
        val con = calculo(listOf(op(0, 900, 100.0)), dias = dias, h = soloTodo)
        assertTrue(!con.afinando(tramo) && !con.aproximado(tramo))
        assertEquals(op(0, 900, 100.0).totalUnidades * 12_345.0, assertNotNull(con.cuenta(tramo).desglose).inicial, 1e-6)
        val fallo = calculo(listOf(op(0, 900, 100.0)), dias = instantes.associateWith { EstadoPreciosDia.Error }, h = soloTodo)
        assertTrue(fallo.aproximado(tramo) && !fallo.afinando(tramo))
        assertNotNull(fallo.cuenta(tramo).desglose)
    }

    @Test
    fun con_precios_diarios_no_se_pide_nada_mas() {
        assertEquals(emptyList(), calculo(muchas).preciosQuePedir(Tramo(hace(200), hace(50) - 1)))
        assertEquals(emptyList(), calculo(muchas).preciosQuePedir(Tramo(hace(2000))))
    }

    @Test
    fun sin_operaciones_o_del_reves_no_hay_cuenta() {
        assertEquals(EstadoGrafica.SIN_DATOS, calculo(emptyList()).cuenta(Tramo(hace(10))).estado)
        assertNull(calculo(muchas).cuenta(Tramo(hace(10), hace(20))).desglose)
        // Antes de la primera operación tampoco
        assertEquals(EstadoGrafica.SIN_DATOS, calculo(listOf(op(0, 10, 50.0))).cuenta(Tramo(hace(30), hace(20))).estado)
    }

    @Test
    fun el_redondeo_se_reparte_al_centimo() {
        assertEquals(1.0, repartirCentimos(List(3) { 1.0 / 3 }, 1.0).sum(), 1e-9)
        assertEquals(listOf(.34, .33, .33), repartirCentimos(List(3) { 1.0 / 3 }, 1.0))
        assertEquals(-1.0, repartirCentimos(List(3) { -1.0 / 3 }, -1.0).sum(), 1e-9)
        assertEquals(emptyList(), repartirCentimos(emptyList(), 0.0))
    }

    @Test
    fun entre_dos_precios_se_va_en_linea_recta() {
        val s = SeriePrecios(listOf(0L to 10.0, 100L to 20.0))
        assertEquals(15.0, s.precioEntre(50))
        assertEquals(20.0, s.precioEntre(100))
        assertEquals(20.0, s.precioEntre(101))
        assertNull(s.precioEntre(100 * DIA_MS))
        assertEquals(30L, s.distancia(70))
        assertNull(SeriePrecios(emptyList()).distancia(1))
    }

    @Test
    fun la_visita_anterior_solo_cambia_al_volver_despues_de_una_hora() {
        val h = 3_600_000L
        val primera = Visitas.conActividad(null, 10 * h)
        assertEquals(Visitas(10 * h), primera)
        val seguida = primera.conActividad(10 * h + 60_000)
        assertNull(seguida.anterior)
        val otra = seguida.conActividad(30 * h)
        assertEquals(10 * h + 60_000, otra.anterior)
        assertEquals(otra.copy(ultima = 30 * h + 1), otra.conActividad(30 * h + 1))
        assertEquals(otra, Visitas.leer(otra.texto()))
        assertEquals(primera, Visitas.leer(primera.texto()))
        assertNull(Visitas.leer("x"))
        assertTrue(abs(assertNotNull(otra.anterior) - 10 * h) < h)
    }
}
