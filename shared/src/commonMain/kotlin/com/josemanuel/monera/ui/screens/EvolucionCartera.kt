package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.ResultadoActivo
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.data.SeriePrecios
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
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

/** La gráfica de la cartera de un [periodo] hasta ahora, con lo que se tenía, lo puesto y lo ganado en él. */
fun calcularGraficaCartera(
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    monedas: List<MonedaMercado>,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico>,
    periodo: PeriodoGrafica,
    ahora: Long
): GraficaCartera = CalculoTramo(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, ahora = ahora).run { grafica(tramoDe(periodo)) }
