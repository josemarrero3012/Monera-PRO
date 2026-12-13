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
    /** Se está descargando el histórico de 1 mes o 1 año. */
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

    // Con un periodo largo hacen falta los históricos de todas las criptos: si falta alguno, se espera o se recorta
    var estado = EstadoGrafica.LISTA
    var primerDato: Long? = null
    if (periodo.necesitaHistorico) {
        val estados = ids.map { historicos[claveHistorico(it, periodo.dias)] }
        when {
            estados.any { it == null || it == EstadoHistorico.Cargando } -> estado = EstadoGrafica.CARGANDO
            estados.any { it == EstadoHistorico.Error } -> {
                estado = EstadoGrafica.PARCIAL
                primerDato = series.values.mapNotNull { it.inicio }.maxOrNull()
            }
        }
    }
    if (estado == EstadoGrafica.CARGANDO) return GraficaCartera(emptyList(), null, estado, false)

    val desde = inicioPeriodo(periodo, ahora, primera, primerDato)
    val operacionesCartera = operaciones + ajustesCartera(stakings)
    val puntos = evolucionPatrimonio(
        operacionesCartera, monedas, precioEn, desde, ahora,
        puntos = if (periodo == PeriodoGrafica.ANO) 150 else 120,
        valorExtra = { t, ultimo -> valorEnStakingEnInstante(stakings, preciosEarn, t, ultimo, actualizado, precioEn) }
    )
    val flujos = flujosDeCaja(operaciones, desde, ahora, precioEn) +
        flujosStaking(stakings, preciosEarn, desde, ahora, actualizado, precioEn)
    return GraficaCartera(
        puntos = puntos,
        desglose = desgloseVariacion(puntos, flujos),
        estado = estado,
        desdePrimeraOperacion = primera > ahora - periodo.duracion
    )
}
