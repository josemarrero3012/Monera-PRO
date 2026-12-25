package com.josemanuel.monera.ui.screens

import kotlin.math.abs
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.conFechaDeCuenta
import com.josemanuel.monera.data.evaluarPeriodo
import com.josemanuel.monera.data.ResultadoActivo
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.data.SeriePrecios
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.inicioPeriodo
import com.josemanuel.monera.data.primeraFecha
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.serie7d
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.claveHistorico

/** En qué punto está la gráfica de un periodo. */
enum class EstadoGrafica {
    /** Hay datos para todo el periodo (o desde la primera operación). */
    LISTA,
    /** Se está descargando el histórico del periodo. */
    CARGANDO,
    /** El histórico no se pudo descargar: se muestra solo el tramo con datos. */
    PARCIAL,
    /** Aún no hay operaciones. */
    SIN_DATOS
}

/** La gráfica de la cartera de un periodo, ya calculada, con el desglose de su variación. */
data class GraficaCartera(
    val puntos: List<PuntoEvolucion>,
    val desglose: DesgloseVariacion?,
    val estado: EstadoGrafica,
    /** true si el periodo empieza en la primera operación (es más corto que el pedido). */
    val desdePrimeraOperacion: Boolean,
    val porActivo: List<ResultadoActivo> = emptyList(),
    val limitacion: String? = null,
    /** Dinero que entró (+) o salió (−) en el periodo: la gráfica de escritorio pinta con él lo aportado. */
    val flujos: List<Pair<Long, Double>> = emptyList(),
    /** Subnets valoradas por sus TAO hasta el instante indicado, porque antes no hay precios suyos. */
    val estimados: List<Pair<Staking, Long>> = emptyList()
)

/**
 * Ids de CoinGecko de todo lo que hace falta valorar: las criptos operadas, las de los stakings y los tokens
 * alpha de las subnets que están en CoinGecko (su histórico trae la hora de cada precio).
 */
fun idsNecesarios(operaciones: List<OperacionEntity>, stakings: List<Staking>): Set<String> =
    (operaciones.mapNotNull { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda)?.idCoinGecko } +
        stakings.mapNotNull { it.criptoCartera?.idCoinGecko } +
        stakings.filter { it.tipo == TipoStaking.SUBNET }.mapNotNull { it.idCoinGecko }).toSet()

/** Mejor serie de precios de cada cripto: la de 7 días del listado unida, si la hay, al histórico del periodo. */
fun seriesPrecios(
    ids: Set<String>,
    monedas: List<MonedaMercado>,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico>,
    periodo: PeriodoGrafica
): Map<String, SeriePrecios> = ids.associateWith { id ->
    val corta = monedas.find { it.id == id }?.serie7d(actualizado) ?: SeriePrecios(emptyList())
    val larga = (historicos[claveHistorico(id, periodo.dias)] as? EstadoHistorico.Listo)?.serie
    if (periodo.necesitaHistorico) corta.combinar(larga) else corta
}

/**
 * Calcula la gráfica de la cartera (con Earn) para un periodo y el desglose de su variación:
 * aportaciones netas por un lado y resultado de mercado por otro.
 */
fun calcularGraficaCartera(
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    monedas: List<MonedaMercado>,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico>,
    periodo: PeriodoGrafica,
    ahora: Long
): GraficaCartera {
    val apuntadas = operaciones.map { it.conFechaDeCuenta() }
    val primera = primeraFecha(apuntadas, stakings.map { it.fechaInicio })
        ?: return GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)

    val ids = idsNecesarios(operaciones, stakings)
    val conDatos = periodo.paraHistorico(primera, ahora)
    val series = seriesPrecios(ids, monedas, actualizado, historicos, conDatos)

    if (conDatos.necesitaHistorico && ids.any {
            val dato = historicos[claveHistorico(it, conDatos.dias)]
            dato == null || dato == EstadoHistorico.Cargando
        }) return GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, false)

    val inicio = inicioPeriodo(periodo, ahora, primera)
    val resultado = evaluarPeriodo(
        apuntadas, stakings, preciosEarn, monedas, series, actualizado, inicio, ahora,
        muestras = when (conDatos) {
            PeriodoGrafica.CINCO_ANOS -> 262
            PeriodoGrafica.ANO -> 150
            else -> 120
        }, actualAlFinal = true, desdeCero = inicio == primera, total = periodo == PeriodoGrafica.TODO
    )
    return GraficaCartera(
        resultado.puntos, resultado.desglose,
        if (resultado.limitacion != null) EstadoGrafica.PARCIAL else EstadoGrafica.LISTA,
        primera > periodo.inicio(ahora), resultado.activos, resultado.limitacion, resultado.flujos, resultado.estimados
    )
}

/** Días del histórico que hay que pedir para [periodo] con estas operaciones; null si basta con los precios de 7 días. */
fun diasDeHistorico(periodo: PeriodoGrafica, operaciones: List<OperacionEntity>, stakings: List<Staking>, ahora: Long): Int? =
    periodo.paraHistorico(primeraFecha(operaciones.map { it.conFechaDeCuenta() }, stakings.map { it.fechaInicio }), ahora)
        .takeIf { it.necesitaHistorico }?.dias

/* ───────────────────────── Semana (Resumen semanal) ───────────────────────── */

/** Histórico de precios que cubre un instante: el de 7 días si basta, si no el de 1 mes o el de 1 año. */
fun periodoQueCubre(desde: Long, actualizado: Long): PeriodoGrafica = when {
    desde >= actualizado - PeriodoGrafica.SEMANA.duracion -> PeriodoGrafica.SEMANA
    desde >= actualizado - PeriodoGrafica.MES.duracion -> PeriodoGrafica.MES
    desde >= actualizado - PeriodoGrafica.ANO.duracion -> PeriodoGrafica.ANO
    else -> PeriodoGrafica.CINCO_ANOS
}


/** La semana de la cartera: el desglose de la variación y el resultado de cada activo. */
data class SemanaCartera(
    val desglose: DesgloseVariacion?,
    val estado: EstadoGrafica,
    val porActivo: List<ResultadoActivo>,
    val limitacion: String? = null,
    /** Precios al empezar, tomados de históricos con hora, que aún no estaban fijados: para guardarlos. */
    val preciosInicio: Map<String, Double> = emptyMap()
)

/**
 * Calcula la variación de la cartera (con Earn) entre [desde] y [hasta], separando aportaciones y resultado,
 * y el resultado de cada cripto. Si la semana ya terminó, el final usa el precio de entonces, no el de hoy.
 */
fun calcularSemanaCartera(
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    monedas: List<MonedaMercado>,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico>,
    desde: Long,
    hasta: Long,
    /**
     * Precio de cada cripto en [desde] que ya se guardó en el móvil. Las fuentes de precios no dan exactamente
     * la misma cifra para un instante pasado, y cuál responde varía; con el precio fijado, «al empezar» no cambia.
     */
    preciosFijos: Map<String, Double> = emptyMap()
): SemanaCartera {
    val apuntadas = operaciones.map { it.conFechaDeCuenta() }
    val primera = primeraFecha(apuntadas, stakings.map { it.fechaInicio })
        ?: return SemanaCartera(null, EstadoGrafica.SIN_DATOS, emptyList())
    val periodo = periodoQueCubre(desde, actualizado)
    val ids = idsNecesarios(operaciones, stakings)
    if (periodo.necesitaHistorico) {
        val estados = ids.map { historicos[claveHistorico(it, periodo.dias)] }
        if (estados.any { it == null || it == EstadoHistorico.Cargando }) return SemanaCartera(null, EstadoGrafica.CARGANDO, emptyList())
        if (estados.any { it == EstadoHistorico.Error }) return SemanaCartera(null, EstadoGrafica.PARCIAL, emptyList())
    }
    val conHora = mutableMapOf<String, SeriePrecios>()
    val series = if (periodo.necesitaHistorico) seriesPrecios(ids, monedas, actualizado, historicos, periodo)
    else ids.associateWith { id ->
        // La semana en curso: con el histórico de 7 días, que trae la hora de cada precio, el valor «al empezar»
        // queda fijo. La serie del listado reparte sus precios hasta la última actualización y se desplaza con ella
        val historico = (historicos[claveHistorico(id, periodo.dias)] as? EstadoHistorico.Listo)?.serie?.takeIf { it.puntos.size >= 2 }
        historico?.let { conHora[id] = it }
        historico ?: monedas.find { it.id == id }?.serie7d(actualizado) ?: SeriePrecios(emptyList())
    }.mapValues { (id, serie) ->
        // Un precio ya fijado sustituye a los puntos de alrededor de [desde]
        val fijo = preciosFijos[id] ?: return@mapValues serie
        SeriePrecios((serie.puntos.filter { abs(it.first - desde) > MEDIA_HORA_MS } + (desde to fijo)).sortedBy { it.first })
    }
    // Mientras llegan esos precios no se enseña una cifra provisional que luego cambia
    if (!periodo.necesitaHistorico && ids.any { historicos[claveHistorico(it, periodo.dias)] == EstadoHistorico.Cargando }) {
        return SemanaCartera(null, EstadoGrafica.CARGANDO, emptyList())
    }
    val inicio = maxOf(desde, primera)
    if (hasta <= inicio) return SemanaCartera(null, EstadoGrafica.SIN_DATOS, emptyList())
    val resultado = evaluarPeriodo(
        apuntadas, stakings, preciosEarn, monedas, series, actualizado, inicio, hasta, 60,
        actualAlFinal = hasta >= actualizado, exigirCompleto = true, desdeCero = inicio == primera
    )
    // Solo se guardan precios de históricos con hora y de una semana que empieza en [desde]
    val nuevos = if (inicio != desde) emptyMap()
    else conHora.filterKeys { it !in preciosFijos }.mapNotNull { (id, serie) -> serie.precioEn(desde)?.let { id to it } }.toMap()
    return SemanaCartera(resultado.desglose,
        if (resultado.limitacion == null) EstadoGrafica.LISTA else EstadoGrafica.PARCIAL,
        resultado.activos, resultado.limitacion, nuevos)
}

private const val MEDIA_HORA_MS = 30 * 60 * 1000L
