package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.data.SeriePrecios
import com.josemanuel.monera.data.desgloseVariacion
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.earn.flujosStaking
import com.josemanuel.monera.data.earn.valorEnStakingEnInstante
import com.josemanuel.monera.data.evolucionPatrimonio
import com.josemanuel.monera.data.flujosDeCaja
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
    val desdePrimeraOperacion: Boolean
)

/** Ids de CoinGecko de todo lo que hace falta valorar: las criptos operadas y las de los stakings normales. */
fun idsNecesarios(operaciones: List<OperacionEntity>, stakings: List<Staking>): Set<String> =
    (operaciones.mapNotNull { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda)?.idCoinGecko } +
        stakings.mapNotNull { it.criptoCartera?.idCoinGecko }).toSet()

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
    ahora: Long = System.currentTimeMillis()
): GraficaCartera {
    val primera = primeraFecha(operaciones, stakings.map { it.fechaInicio })
        ?: return GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)

    val ids = idsNecesarios(operaciones, stakings)
    val series = seriesPrecios(ids, monedas, actualizado, historicos, periodo)
    val precioEn: (String, Long) -> Double? = { id, t -> series[id]?.precioEn(t) }

    if (periodo.necesitaHistorico && ids.any {
            val dato = historicos[claveHistorico(it, periodo.dias)]
            dato == null || dato == EstadoHistorico.Cargando
        }) return GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, false)

    // Una moneda adquirida recientemente no debe acortar la historia anterior a su compra.
    val operacionesCartera = operaciones + ajustesCartera(stakings)
    val inicios = operacionesCartera.mapNotNull { op ->
        Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)?.idCoinGecko?.let { it to op.fecha }
    } + stakings.mapNotNull { s -> s.criptomoneda?.idCoinGecko?.let { it to s.fechaInicio } }
    val solicitado = inicioPeriodo(periodo, ahora, primera)
    val primerDato = inicios.maxOfOrNull { (id, fecha) ->
        val inicio = series[id]?.inicio ?: ahora
        if (inicio > fecha) inicio else solicitado
    } ?: solicitado
    val desde = maxOf(solicitado, primerDato)
    val estado = if (desde > solicitado + 60_000L) EstadoGrafica.PARCIAL else EstadoGrafica.LISTA
    if (desde >= ahora) return GraficaCartera(emptyList(), null, EstadoGrafica.PARCIAL, false)
    val puntos = evolucionPatrimonio(
        operacionesCartera, monedas, precioEn, desde, ahora,
        puntos = when (periodo) {
            PeriodoGrafica.CINCO_ANOS -> 262
            PeriodoGrafica.ANO -> 150
            else -> 120
        },
        valorExtra = { t, ultimo -> valorEnStakingEnInstante(stakings, preciosEarn, t, ultimo, actualizado, precioEn) }
    )
    val flujos = flujosDeCaja(operaciones, desde, ahora, precioEn) +
        flujosStaking(stakings, preciosEarn, desde, ahora, actualizado, precioEn)
    return GraficaCartera(
        puntos = puntos,
        desglose = desgloseVariacion(puntos, flujos),
        estado = estado,
        desdePrimeraOperacion = primera > periodo.inicio(ahora)
    )
}

/* ───────────────────────── Semana (Resumen semanal) ───────────────────────── */

/** Lunes a las 00:00 (hora local) de la semana [semana] (la numeración de semanaDe). */
fun inicioSemana(semana: Long, zona: java.util.TimeZone = java.util.TimeZone.getDefault()): Long {
    val local = semana * 7 * com.josemanuel.monera.data.DIA_MS - 3 * com.josemanuel.monera.data.DIA_MS
    return local - zona.getOffset(local)
}

/** Histórico de precios que cubre un instante: el de 7 días si basta, si no el de 1 mes o el de 1 año. */
fun periodoQueCubre(desde: Long, actualizado: Long): PeriodoGrafica = when {
    desde >= actualizado - PeriodoGrafica.SEMANA.duracion -> PeriodoGrafica.SEMANA
    desde >= actualizado - PeriodoGrafica.MES.duracion -> PeriodoGrafica.MES
    else -> PeriodoGrafica.ANO
}

/** Resultado de mercado de un activo en la semana (sin contar lo que se compró o vendió). */
data class ResultadoActivo(val cripto: Criptomoneda?, val nombre: String, val resultado: Double)

/** La semana de la cartera: el desglose de la variación y el resultado de cada activo. */
data class SemanaCartera(
    val desglose: DesgloseVariacion?,
    val estado: EstadoGrafica,
    val porActivo: List<ResultadoActivo>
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
    hasta: Long
): SemanaCartera {
    val primera = primeraFecha(operaciones, stakings.map { it.fechaInicio })
        ?: return SemanaCartera(null, EstadoGrafica.SIN_DATOS, emptyList())
    val periodo = periodoQueCubre(desde, actualizado)
    val ids = idsNecesarios(operaciones, stakings)
    if (periodo.necesitaHistorico) {
        val estados = ids.map { historicos[claveHistorico(it, periodo.dias)] }
        if (estados.any { it == null || it == EstadoHistorico.Cargando }) return SemanaCartera(null, EstadoGrafica.CARGANDO, emptyList())
        if (estados.any { it == EstadoHistorico.Error }) return SemanaCartera(null, EstadoGrafica.PARCIAL, emptyList())
    }
    val series = seriesPrecios(ids, monedas, actualizado, historicos, periodo)
    val precioEn: (String, Long) -> Double? = { id, t -> series[id]?.precioEn(t) }
    val inicio = maxOf(desde, primera)
    val enCurso = hasta >= actualizado - 60_000
    if (hasta <= inicio) return SemanaCartera(null, EstadoGrafica.SIN_DATOS, emptyList())

    val operacionesCartera = operaciones + ajustesCartera(stakings)
    val puntos = evolucionPatrimonio(
        operacionesCartera, monedas, precioEn, inicio, hasta, puntos = 60,
        valorExtra = { t, ultimo -> valorEnStakingEnInstante(stakings, preciosEarn, t, ultimo, actualizado, precioEn) },
        precioActualAlFinal = enCurso
    )
    val flujos = flujosDeCaja(operaciones, inicio, hasta, precioEn) +
        flujosStaking(stakings, preciosEarn, inicio, hasta, actualizado, precioEn)
    val desglose = desgloseVariacion(puntos, flujos)

    // Resultado por cripto: su valor al final menos al principio, menos lo que entró o salió de ella
    // (con las operaciones guardadas: lo que pasa a staking sigue contando en su cripto, así un stake no parece una pérdida)
    val porActivo = operaciones.groupBy { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }
        .mapNotNull { (cripto, ops) ->
            val valores = evolucionPatrimonio(ops, monedas, precioEn, inicio, hasta, puntos = 2, precioActualAlFinal = enCurso)
            if (valores.size < 2 || (valores.first().valor < 0.005 && valores.last().valor < 0.005)) return@mapNotNull null
            val aportado = flujosDeCaja(ops, inicio, hasta, precioEn).sumOf { it.second }
            ResultadoActivo(cripto, cripto?.nombre ?: ops.first().nombreCriptomoneda, valores.last().valor - valores.first().valor - aportado)
        }
        .toMutableList()
    // Lo que queda es el resultado propio del staking: recompensas y tokens de subnets
    if (desglose != null) {
        val earn = desglose.resultado - porActivo.sumOf { it.resultado }
        if (kotlin.math.abs(earn) >= 0.005 && stakings.isNotEmpty()) porActivo += ResultadoActivo(null, "Earn", earn)
    }
    return SemanaCartera(desglose, EstadoGrafica.LISTA, porActivo.sortedByDescending { kotlin.math.abs(it.resultado) })
}
