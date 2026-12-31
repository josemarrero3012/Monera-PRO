package com.josemanuel.monera

import com.josemanuel.monera.data.ganadoAlCentimo
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.LineaTramo
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.ui.screens.EstadoTramo
import com.josemanuel.monera.data.TipoLinea
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.DibujoCuenta
import com.josemanuel.monera.ui.components.partesPila
import com.josemanuel.monera.ui.screens.CalculoTramo
import com.josemanuel.monera.ui.screens.filasDelTramo
import com.josemanuel.monera.ui.screens.finDelDia
import com.josemanuel.monera.ui.screens.gruposDe
import com.josemanuel.monera.ui.screens.palabrasDe
import com.josemanuel.monera.ui.screens.saldoEnganoso
import com.josemanuel.monera.ui.screens.textoDeLinea
import com.josemanuel.monera.ui.screens.tramosConNombre
import com.josemanuel.monera.ui.screens.ventanaPara
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Lo que se dice y se dibuja de un tramo de Cartera: palabras, fechas, pila, gráfica y filas. */
class TramoCarteraTest {
    private val dia = 86_400_000L
    private fun el(ano: Int, mes: Int, d: Int) = LocalDate.of(ano, mes, d).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun a(ano: Int, mes: Int, d: Int, h: Int, m: Int = 0) = LocalDateTime.of(ano, mes, d, h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    // Un miércoles
    private val ahora = a(2026, 12, 30, 15, 30)
    private fun cuenta(tenias: Double, puesto: Double, ganado: Double) = DesgloseVariacion(tenias, tenias + puesto + ganado, puesto, 0, 1, tenias + puesto)

    @Test
    fun las_palabras_dicen_las_fechas_y_el_signo() {
        val p = palabrasDe(Tramo(el(2025, 3, 1), finDelDia(el(2026, 4, 30))), cuenta(8_059.0, 4_007.0, -1_868.0), desdeCero = false, ahora)
        assertEquals("El 30 abr 2026 tenías", p.final)
        assertEquals("El 1 mar 2025", p.inicio)
        assertEquals("Del 1 mar 2025 al 30 abr 2026", p.tramo)
        assertEquals("Pusiste", p.puesto)
        assertEquals("Perdiste", p.ganado)
    }

    @Test
    fun la_cuenta_entera_no_dice_que_tenias() {
        val p = palabrasDe(Tramo(el(2024, 1, 5)), cuenta(0.0, 9_337.0, 1_950.0), desdeCero = true, ahora)
        assertEquals(listOf("Tienes", null, "Desde el 5 ene 2024", "Has puesto", "Has ganado"), listOf(p.final, p.inicio, p.tramo, p.puesto, p.ganado))
        assertTrue(p.total)
        // Lo que se tenía sin saber desde cuándo
        assertEquals("Desde el principio", palabrasDe(Tramo(0L), cuenta(0.0, 100.0, 1.0), desdeCero = true, ahora).tramo)
    }

    @Test
    fun el_ano_y_la_hora_solo_cuando_hacen_falta() {
        fun tramo(t: Tramo) = palabrasDe(t, cuenta(10.0, 0.0, 1.0), desdeCero = false, ahora).tramo
        assertEquals("Del 2 nov al 9 dic", tramo(Tramo(el(2026, 11, 2), finDelDia(el(2026, 12, 9)))))
        assertEquals("Desde el 29 dic, 15:30", tramo(Tramo(ahora - dia)))
        assertEquals("Desde el 28 dic", tramo(Tramo(el(2026, 12, 28))))
        assertEquals("El 3 nov", tramo(Tramo(el(2026, 11, 3), finDelDia(el(2026, 11, 3)))))
    }

    @Test
    fun solo_se_avisa_cuando_el_saldo_engana() {
        fun importe(v: Double) = v.toInt().toString()
        assertEquals("El saldo subió 300, pero perdiste dinero. Subió por lo que pusiste.", saldoEnganoso(cuenta(1_000.0, 500.0, -200.0), ::importe))
        assertEquals("El saldo bajó 400, pero ganaste dinero. Bajó por lo que sacaste.", saldoEnganoso(cuenta(1_000.0, -500.0, 100.0), ::importe))
        assertNull(saldoEnganoso(cuenta(1_000.0, 500.0, 200.0), ::importe))
        assertNull(saldoEnganoso(cuenta(1_000.0, 0.0, -200.0), ::importe))
        // Desde cero no hay un saldo de antes con el que comparar
        assertNull(saldoEnganoso(cuenta(0.0, 500.0, -200.0), ::importe))
    }

    @Test
    fun lo_que_se_lee_suma_al_centimo() {
        // Sin redondear antes: 5.360,43 + 1.428,00 − 1.021,95 no da los 5.766,47 que se leían
        val d = DesgloseVariacion(5_360.426, 5_766.474, 1_428.0, 0L, 1L, 6_788.4).alCentimo()
        assertEquals(listOf(5_360.43, 5_766.47, 1_428.0, -1_021.96, 406.04), listOf(d.inicial, d.final, d.aportacion, d.resultado, d.variacion))
        assertEquals(d.resultado, ganadoAlCentimo(5_360.426, 1_428.0, 5_766.474), 0.0)
        val azar = kotlin.random.Random(7)
        repeat(2_000) {
            fun v(tope: Double) = azar.nextDouble(-tope, tope)
            val x = DesgloseVariacion(v(50_000.0), v(50_000.0), v(9_000.0), 0L, 1L, 1.0).alCentimo()
            fun c(e: Double) = Math.round(e * 100)
            assertEquals(c(x.final), c(x.inicial) + c(x.aportacion) + c(x.resultado))
        }
    }

    @Test
    fun quitar_un_tramo_vuelve_a_lo_que_se_veia() {
        val calculo = CalculoTramo(
            listOf(op(1, Criptomoneda.BITCOIN, 0.01, 50_000.0, el(2024, 1, 5))), emptyList(), PreciosEarn(monedas), monedas, ahora, emptyMap(), ahora = ahora
        )
        val quincena = Tramo(el(2026, 12, 1), finDelDia(el(2026, 12, 15)))
        val estado = EstadoTramo()
        // La gráfica se acerca sola a unas fechas cortas; al quitarlas no se queda en unas que nadie ha elegido
        estado.elegir(quincena, calculo)
        assertEquals(quincena, estado.tramo(calculo))
        assertTrue(estado.periodo == null)
        estado.quitar()
        assertEquals(PeriodoGrafica.TODO, estado.periodo)
        assertEquals(Tramo(calculo.principio), estado.tramo(calculo))
        // Lo mismo desde un periodo, y aunque se cambien las fechas dos veces
        estado.ver(PeriodoGrafica.MES)
        estado.elegir(quincena, calculo)
        estado.elegir(Tramo(el(2026, 11, 2), finDelDia(el(2026, 11, 9))), calculo)
        estado.quitar()
        assertEquals(PeriodoGrafica.MES, estado.periodo)
        // Con «Ampliar» esas fechas sí se han elegido
        estado.elegir(quincena, calculo)
        estado.ampliar()
        estado.quitar()
        assertEquals(quincena, estado.tramo(calculo))
    }

    @Test
    fun los_tramos_con_nombre_empiezan_donde_dicen() {
        val visita = a(2026, 12, 24, 20, 15)
        val lista = tramosConNombre(el(2025, 5, 10), ahora, visita)
        assertEquals(listOf("Últimas 24 horas", "Desde tu última visita", "Esta semana", "La semana pasada", "Este mes", "Este año", "2025"), lista.map { it.nombre })
        fun de(nombre: String) = lista.first { it.nombre == nombre }
        assertEquals(Tramo(el(2026, 12, 28)), de("Esta semana").tramo)
        assertEquals(Tramo(el(2026, 12, 21), el(2026, 12, 28) - 1), de("La semana pasada").tramo)
        assertEquals("del 21 dic al 27 dic", de("La semana pasada").detalle)
        assertEquals(Tramo(el(2026, 12, 1)), de("Este mes").tramo)
        assertEquals(Tramo(el(2026, 1, 1)), de("Este año").tramo)
        assertEquals(Tramo(el(2025, 1, 1), el(2026, 1, 1) - 1), de("2025").tramo)
        assertEquals("desde el 10 may", de("2025").detalle)
        assertEquals(Tramo(visita), de("Desde tu última visita").tramo)
    }

    @Test
    fun no_se_ofrecen_tramos_anteriores_a_la_primera_operacion() {
        // Compró ayer: ni la semana pasada ni otros años
        assertEquals(listOf("Últimas 24 horas", "Esta semana", "Este mes", "Este año"), tramosConNombre(a(2026, 12, 29, 18), ahora, null).map { it.nombre })
        // Una operación de hace ocho años: solo los años de los que hay precios
        val principio = el(2022, 1, 13)
        assertEquals(listOf("2025", "2024", "2023"), tramosConNombre(el(2018, 6, 1), ahora, null, principio).map { it.nombre }.filter { it.toIntOrNull() != null })
    }

    @Test
    fun unas_fechas_se_ven_dentro_de_todo_salvo_que_sean_pocos_dias() {
        val todo = Tramo(el(2024, 1, 5))
        assertEquals(todo, ventanaPara(Tramo(el(2025, 3, 1), finDelDia(el(2026, 4, 30))), todo, ahora))
        val cerca = ventanaPara(Tramo(el(2026, 6, 1), finDelDia(el(2026, 6, 10))), todo, ahora)
        assertTrue(cerca.desde in el(2026, 5, 20)..el(2026, 5, 31))
        assertTrue(cerca.fin(ahora) in el(2026, 6, 12)..el(2026, 6, 25))
        // Nunca antes de la primera operación ni después de ahora
        assertEquals(Tramo(el(2024, 1, 5), cerca.hasta).desde, ventanaPara(Tramo(el(2024, 1, 5), finDelDia(el(2024, 1, 20))), todo, ahora).desde)
        assertNull(ventanaPara(Tramo(el(2026, 12, 10), finDelDia(el(2026, 12, 29))), todo, ahora).hasta)
    }

    @Test
    fun la_pila_reparte_sus_monedas_a_escala() {
        val gana = partesPila(500.0, 300.0, 200.0, monedas = 10)
        assertEquals(listOf(5f, 8f, 10f, 8f), listOf(gana.blancas, gana.base, gana.cima, gana.antes))
        // Al perder, la pila llega a lo que hay y el hueco marca lo que faltaría
        val pierde = partesPila(500.0, 500.0, -400.0, monedas = 10)
        assertEquals(listOf(5f, 6f, 6f, 10f), listOf(pierde.blancas, pierde.base, pierde.cima, pierde.antes))
        // Si se saca dinero, salen de las que ya se tenían
        val saca = partesPila(1_000.0, -400.0, 0.0, monedas = 6)
        assertEquals(listOf(6f, 6f, 6f), listOf(saca.blancas, saca.base, saca.cima))
        val nada = partesPila(0.0, 0.0, 0.0, monedas = 6)
        assertEquals(0f, nada.cima)
    }

    @Test
    fun en_la_grafica_una_compra_es_un_salto_y_no_una_ganancia() {
        val dibujo = DibujoCuenta(listOf(PuntoEvolucion(0L, 100.0), PuntoEvolucion(100L, 160.0)), listOf(50L to 50.0), inicial = 100.0)
        // Se ganan 10 en total, repartidos; los 50 entran de golpe en el instante 50
        assertEquals(104.9, dibujo.valorEn(49L), 1e-9)
        assertEquals(155.0, dibujo.valorEn(50L), 1e-9)
        assertEquals(105.0, dibujo.teniasAntesDe(50L), 1e-9)
        assertEquals(160.0, dibujo.valorEn(100L), 1e-9)
        assertEquals(50.0, dibujo.puestoHasta(100L), 1e-9)
        // Eligiendo desde el 50, la compra es de dentro del tramo; desde el 60, ya se tenía
        assertEquals(155.0, dibujo.nivelEn(100L, 50L), 1e-9)
        assertEquals(156.0, dibujo.nivelEn(100L, 60L), 1e-9)
        assertEquals(listOf(10L, 90L), dibujo.instantes(10L, 90L).toList())
    }

    /** Con el precio quieto toda la semana, lo ganado es solo la diferencia con el de compra. */
    private fun moneda(id: String, precio: Double) = MonedaMercado(id, id.take(3), id, "", precio, 0.0, evolucion7d = List(169) { precio })
    private val monedas = listOf(moneda("bitcoin", 60_000.0), moneda("ethereum", 2_000.0))
    private fun op(id: Int, c: Criptomoneda, unidades: Double, precio: Double, fecha: Long, venta: Boolean = false, nota: String? = null) =
        OperacionEntity(id.toString(), c.name, unidades * precio, precio, fecha, venta, unidades, nota = nota)

    @Test
    fun las_filas_de_un_tramo_van_de_lo_que_mas_ha_cambiado_a_lo_que_menos() {
        val operaciones = listOf(
            op(1, Criptomoneda.ETHEREUM, 1.0, 2_050.0, el(2026, 12, 29)),
            op(2, Criptomoneda.BITCOIN, 0.01, 50_000.0, el(2026, 12, 28))
        )
        val calculo = CalculoTramo(operaciones, emptyList(), PreciosEarn(monedas), monedas, ahora, emptyMap(), ahora = ahora)
        val tramo = Tramo(el(2026, 12, 28))
        val filas = filasDelTramo(calculo.cuenta(tramo), operaciones, tramo, ahora)
        assertEquals(listOf("Bitcoin", "Ethereum"), filas.map { it.nombre })
        assertEquals(listOf(1, 1), filas.map { it.movimientos })
        assertEquals(100.0, filas.first { it.nombre == "Bitcoin" }.ganaste!!, 1e-6)
        assertEquals(20.0, filas.first { it.nombre == "Bitcoin" }.rentabilidad!!, 1e-6)
        assertEquals(2_050.0, filas.last().pusiste!!, 1e-6)
        assertEquals(-50.0, filas.last().ganaste!!, 1e-6)
    }

    @Test
    fun cada_operacion_se_cuenta_en_palabras() {
        val compra = op(1, Criptomoneda.BITCOIN, 0.001, 60_000.0, a(2026, 12, 25, 10), nota = "Nochebuena")
        val linea = LineaTramo(TipoLinea.COMPRA, compra.fecha, -1.5, 60.0, queda = 0.6, operacion = compra)
        val t = textoDeLinea(linea, Criptomoneda.BITCOIN, 0.0, ocultos = false)
        assertEquals(listOf("Compra", "25 dic 2026", "queda el 60 %", "Nochebuena"), listOf(t.que, t.cuando, t.queda, t.nota))
        assertEquals("0,001 BTC", t.unidades)
        assertTrue(t.importe!!.startsWith("60,00"))
        // Con los importes ocultos no se escapa ninguno, y el precio de mercado sí se ve
        val oculto = textoDeLinea(linea, Criptomoneda.BITCOIN, 0.0, ocultos = true)
        assertTrue(oculto.importe!!.none { it.isDigit() } && oculto.unidades!!.none { it.isDigit() })
        // Una venta no dice cuánto queda; un saldo sin fecha, que no la tiene
        val venta = compra.copy(id = "2", esVenta = true)
        assertNull(textoDeLinea(LineaTramo(TipoLinea.VENTA, venta.fecha, 1.0, 50.0, queda = 0.0, operacion = venta), Criptomoneda.BITCOIN, 0.0, false).queda)
        val saldo = compra.copy(id = "3", fecha = 0L, esSaldoInicial = true)
        assertEquals("Sin fecha", textoDeLinea(LineaTramo(TipoLinea.SALDO_INICIAL, 0L, 1.0, 50.0, operacion = saldo), Criptomoneda.BITCOIN, 0.0, false).cuando)
        // El tramo empieza el 7: lo que ya tenías también, aunque se valore al acabar el 6
        assertEquals("7 abr 2025", textoDeLinea(LineaTramo(TipoLinea.ANTES, el(2025, 4, 7) - 1, 1.0, 50.0), Criptomoneda.BITCOIN, 50.0, false).cuando)
    }

    @Test
    fun las_operaciones_van_por_anos_y_lo_de_antes_al_final() {
        fun linea(tipo: TipoLinea, fecha: Long, ganado: Double) = LineaTramo(tipo, fecha, ganado, 10.0)
        val grupos = gruposDe(
            listOf(
                linea(TipoLinea.ANTES, el(2025, 3, 1), 5.0), linea(TipoLinea.COMPRA, el(2025, 6, 1), 1.0),
                linea(TipoLinea.COMPRA, el(2026, 2, 1), 2.0), linea(TipoLinea.VENTA, el(2026, 5, 1), -3.0)
            )
        )
        assertEquals(listOf("2026", "2025", "Antes del tramo"), grupos.map { it.titulo })
        assertEquals(listOf(-1.0, 1.0, 5.0), grupos.map { it.ganado })
        assertEquals(el(2026, 5, 1), grupos.first().lineas.first().fecha)
    }
}
