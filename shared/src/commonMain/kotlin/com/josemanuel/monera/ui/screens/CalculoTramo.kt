package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DIA_MS
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.cuentaDeCripto
import com.josemanuel.monera.data.LineaTramo
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.SeriePrecios
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.data.conFechaDeCuenta
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.evaluarPeriodo
import com.josemanuel.monera.data.instanteDePrecio
import com.josemanuel.monera.data.lineasDelTramo
import com.josemanuel.monera.data.primeraFecha
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.serie7d
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.EstadoPreciosDia
import com.josemanuel.monera.viewmodel.claveHistorico

/**
 * La cuenta de cualquier tramo: lo que tenías, lo que pusiste, lo que ganaste y lo que tienes, en total, por
 * criptomoneda y operación por operación. Une todos los históricos que se hayan cargado una sola vez, para que mover
 * el dedo por la gráfica solo cueste la suma.
 */
class CalculoTramo(
    operaciones: List<OperacionEntity>,
    private val stakings: List<Staking>,
    private val preciosEarn: PreciosEarn,
    private val monedas: List<MonedaMercado>,
    private val actualizado: Long,
    private val historicos: Map<String, EstadoHistorico>,
    private val preciosDia: Map<Long, EstadoPreciosDia> = emptyMap(),
    val ahora: Long = actualizado
) {
    private val apuntadas = operaciones.map { it.conFechaDeCuenta() }
    val ids: Set<String> = idsNecesarios(operaciones, stakings)

    /** Primera operación o primer staking; null sin nada apuntado. */
    val primera: Long? = primeraFecha(apuntadas, stakings.map { it.fechaInicio })

    /**
     * Lo más atrás que puede empezar un tramo: la primera operación o, si es de hace más de cinco años, donde empiezan
     * los precios. La cuenta entera sí cuenta todo lo anterior.
     */
    val principio: Long get() {
        val primera = primera ?: ahora
        val hayPrecios = PeriodoGrafica.TODO.inicio(ahora)
        return if (primera >= hayPrecios) primera else hayPrecios + 14 * DIA_MS
    }

    /** Precios con su hora, de la serie más detallada a la que llega más atrás: una por hora, una por día y una por semana. */
    private val conHora: Map<String, SeriePrecios> by lazy {
        ids.associateWith { id ->
            HISTORICOS.fold(SeriePrecios(emptyList())) { serie, periodo ->
                serie.combinar((historicos[claveHistorico(id, periodo.dias)] as? EstadoHistorico.Listo)?.serie)
            }
        }
    }

    /** Con la serie de 7 días del listado, que no trae horas: se reparte hasta la última actualización y se desplaza con ella. */
    private val series: Map<String, SeriePrecios> by lazy {
        conHora.mapValues { (id, serie) ->
            if (historicos[claveHistorico(id, PeriodoGrafica.SEMANA.dias)] is EstadoHistorico.Listo) serie
            else monedas.find { it.id == id }?.serie7d(actualizado)?.combinar(serie) ?: serie
        }
    }

    /** Cuándo se tuvo cada cripto por primera vez: antes no hace falta su precio. */
    private val desdeCuando: Map<String, Long> by lazy {
        val fechas = apuntadas.mapNotNull { op -> Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)?.let { it.idCoinGecko to op.fecha } } +
            stakings.flatMap { s -> listOfNotNull(s.criptoCartera?.idCoinGecko, s.idCoinGecko.takeIf { s.tipo == TipoStaking.SUBNET }).map { it to s.fechaInicio } }
        fechas.groupBy({ it.first }, { it.second }).mapValues { (_, f) -> f.min() }
    }

    private fun precioEn(id: String, t: Long): Double? =
        (preciosDia[instanteDePrecio(t)] as? EstadoPreciosDia.Listo)?.precios?.get(id) ?: series[id]?.precioEntre(t)

    /** El periodo de los históricos que hacen falta para dibujar [tramo]; null si basta con los precios de 7 días. */
    fun historicoPara(tramo: Tramo): PeriodoGrafica? =
        (HISTORICOS.firstOrNull { it.inicio(ahora) <= maxOf(tramo.desde, primera ?: ahora) } ?: PeriodoGrafica.CINCO_ANOS)
            .takeIf { it != PeriodoGrafica.SEMANA }

    fun cargando(tramo: Tramo): Boolean = historicoPara(tramo)?.let { periodo ->
        ids.any { id -> historicos[claveHistorico(id, periodo.dias)].let { it == null || it == EstadoHistorico.Cargando } }
    } ?: false

    /**
     * Los instantes de los extremos de [tramo] de los que no hay un precio con su hora: el histórico largo solo tiene uno
     * por semana. Es una petición por instante, con todas las criptomonedas a la vez.
     */
    fun preciosQuePedir(tramo: Tramo): List<Long> = extremos(tramo).filter { lejos(it, conHora) }.map(::instanteDePrecio).distinct()

    /** true mientras llegan los precios exactos de los extremos. */
    fun afinando(tramo: Tramo): Boolean = preciosQuePedir(tramo).any { preciosDia[it].let { p -> p == null || p == EstadoPreciosDia.Cargando } }

    /** true si no se han podido pedir y las cifras salen de los precios de esa semana. */
    fun aproximado(tramo: Tramo): Boolean = extremos(tramo).any { lejos(it, series) && preciosDia[instanteDePrecio(it)] == EstadoPreciosDia.Error }

    private fun extremos(tramo: Tramo) = listOfNotNull(
        (tramo.desde - 1).takeIf { t -> primera != null && t >= primera },
        tramo.hasta?.takeIf { it < ahora }
    )

    private fun lejos(t: Long, donde: Map<String, SeriePrecios>) = desdeCuando.any { (id, inicio) ->
        inicio <= t && (donde[id]?.distancia(t) ?: Long.MAX_VALUE) > MARGEN_MS
    }

    /** La cuenta de [tramo]; con más [muestras], también los puntos para dibujarlo. */
    fun cuenta(tramo: Tramo, muestras: Int = 2): GraficaCartera {
        val primera = primera ?: return GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)
        val hasta = tramo.fin(ahora)
        val desdeCero = tramo.desde <= primera
        // El tramo incluye su primer instante: lo que se tenía es lo de justo antes. De hace más de cinco años no hay
        // precios: la gráfica empieza donde los hay y las cifras cuentan todo
        val desde = if (desdeCero) maxOf(primera, PeriodoGrafica.TODO.inicio(ahora).takeIf { it < hasta } ?: primera) else tramo.desde - 1
        if (hasta <= desde) return GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, desdeCero)
        if (muestras > 2 && cargando(tramo)) return GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, desdeCero)
        val r = evaluarPeriodo(
            apuntadas, stakings, preciosEarn, monedas, series, actualizado, desde, hasta, muestras,
            actualAlFinal = tramo.hasta == null || tramo.hasta >= ahora, desdeCero = desdeCero, total = desdeCero, precioEn = ::precioEn
        )
        return GraficaCartera(r.puntos, r.desglose, if (r.limitacion != null) EstadoGrafica.PARCIAL else EstadoGrafica.LISTA,
            desdeCero, r.activos, r.limitacion, r.flujos, r.estimados)
    }

    /**
     * La cuenta de [cripto] en [tramo], con lo suyo que esté en staking; null si no se tenía o no se puede saber.
     * La de siempre se saca de las operaciones aunque no haya históricos.
     */
    fun cuentaDe(cripto: Criptomoneda, tramo: Tramo, cuenta: GraficaCartera = cuenta(tramo)): DesgloseVariacion? =
        cuenta.porActivo.find { it.cripto == cripto }?.desglose
            ?: if (tramo.desde <= (primera ?: ahora) && tramo.fin(ahora) >= ahora)
                cuentaDeCripto(cripto, apuntadas, stakings, preciosEarn, monedas, actualizado, historicos)?.comoDesglose(primera ?: ahora, ahora)
            else null

    /** Lo que ha dado cada operación de [cripto] en [tramo]. Juntas suman lo ganado con ella en [cuentaDe]. */
    fun lineas(tramo: Tramo, cripto: Criptomoneda, cuenta: GraficaCartera = cuenta(tramo)): List<LineaTramo> {
        val desglose = cuentaDe(cripto, tramo, cuenta) ?: return emptyList()
        return lineasDelTramo(
            apuntadas.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto },
            stakings.filter { it.criptoCartera == cripto }, preciosEarn, desglose.desde, desglose.hasta,
            desdeCero = primera != null && tramo.desde <= primera, actualAlFinal = tramo.hasta == null || tramo.hasta >= ahora,
            actualizado = actualizado, inicial = desglose.inicial, resultado = desglose.alCentimo().resultado, precioEn = ::precioEn
        )
    }

    private companion object {
        /** De más a menos detalle. Con «7 días» llegan los precios con su hora; sin él, los del listado. */
        val HISTORICOS = listOf(PeriodoGrafica.SEMANA, PeriodoGrafica.MES, PeriodoGrafica.ANO, PeriodoGrafica.CINCO_ANOS)
        const val MARGEN_MS = 90 * 60 * 1000L
    }
}

/** Todo lo que se tiene, desde la primera operación hasta ahora. */
fun CalculoTramo.todo(): Tramo = Tramo(primera ?: ahora)

fun CalculoTramo.tramoDe(periodo: PeriodoGrafica): Tramo = if (periodo == PeriodoGrafica.TODO) todo() else Tramo(periodo.inicio(ahora))

/** La cuenta de [ventana] con los puntos que hacen falta para dibujarla: más, cuanto más tiempo abarca. */
fun CalculoTramo.grafica(ventana: Tramo): GraficaCartera {
    val largo = ventana.fin(ahora) - maxOf(ventana.desde, primera ?: ventana.desde)
    return cuenta(ventana, muestras = if (largo > PeriodoGrafica.ANO.duracion + DIA_MS) 262 else if (largo > 40 * DIA_MS) 150 else 120)
}
