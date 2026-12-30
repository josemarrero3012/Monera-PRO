package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.*
import com.josemanuel.monera.data.remote.MonedaMercado

data class ResultadoActivo(
    val cripto: Criptomoneda?,
    val nombre: String,
    val resultado: Double,
    val rentabilidad: Double?,
    /** Lo que vale al terminar el periodo, con lo que esté en staking. */
    val valor: Double = 0.0,
    /** Lo que valía al empezar y lo que se puso (o se sacó, en negativo) desde entonces. */
    val inicial: Double = 0.0,
    val aportacion: Double = 0.0,
    /** Su cuenta entera, con las mismas partes que la de la cartera. */
    val desglose: DesgloseVariacion? = null
)

data class PeriodoFinanciero(
    val puntos: List<PuntoEvolucion>,
    val desglose: DesgloseVariacion?,
    val activos: List<ResultadoActivo>,
    val limitacion: String?,
    /** Dinero que entró (+) o salió (−) en el periodo, con su instante. */
    val flujos: List<Pair<Long, Double>> = emptyList(),
    /** Subnets sin precios al principio del periodo, con el instante desde el que sí los hay. Antes se estiman por sus TAO. */
    val estimados: List<Pair<Staking, Long>> = emptyList()
)

/** Lo que tenías, lo que pusiste y lo que ganaste en un periodo, en total y por activo, con la misma valoración. */
fun evaluarPeriodo(
    operaciones: List<OperacionEntity>, stakings: List<Staking>, precios: PreciosEarn,
    monedas: List<MonedaMercado>, series: Map<String, SeriePrecios>,
    actualizado: Long, solicitado: Long, hasta: Long, muestras: Int, actualAlFinal: Boolean,
    exigirCompleto: Boolean = false,
    /** El periodo empieza con la primera operación: antes no había nada (ver [desgloseDesdeCero]). */
    desdeCero: Boolean = false,
    /** Todo lo aportado desde siempre, aunque la gráfica no llegue tan atrás. */
    total: Boolean = false,
    /** De dónde salen los precios de cada instante; sin él, del punto más cercano de [series]. */
    precioEn: ((idCoinGecko: String, instante: Long) -> Double?)? = null
): PeriodoFinanciero {
    fun incompleto(motivo: String) = PeriodoFinanciero(emptyList(), null, emptyList(), motivo)
    var desde = solicitado
    var aviso: String? = null
    val estimados = mutableListOf<Pair<Staking, Long>>()
    val movimientos = operaciones + ajustesCartera(stakings)
    val inicios = movimientos.filter { it.fecha <= hasta }.map { op ->
        val id = Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)?.idCoinGecko
            ?: return incompleto("Activo sin identificar")
        id to op.fecha
    } + stakings.filter { it.fechaInicio <= hasta }.mapNotNull { s ->
        s.criptomoneda?.idCoinGecko?.let { it to s.fechaInicio }
    }
    for ((id, fecha) in inicios) {
        val serie = series[id] ?: return incompleto("Faltan cotizaciones")
        val primero = serie.inicio ?: return incompleto("Faltan cotizaciones")
        if (primero > maxOf(fecha, desde)) {
            desde = primero
            aviso = "Histórico parcial"
        }
        if (serie.puntos.last().first < hasta - DIA_MS && serie.puntos.last().first < actualizado - DIA_MS)
            return incompleto("Histórico sin actualizar")
    }
    for (s in stakings) {
        val fin = s.fechaRetiro ?: Long.MAX_VALUE
        if (fin <= solicitado || s.fechaInicio > hasta) continue
        if (s.tipo == TipoStaking.SUBNET) {
            if (s.fechaRetiro != null && fin <= hasta && !s.devueltoACartera && s.cantidadRecibida != null &&
                series[Criptomoneda.BITTENSOR.idCoinGecko]?.precioEn(fin) == null)
                return incompleto("Falta el precio de TAO al retirar")
            val semana = precios.serie(s).takeIf { it.size >= 2 && it.all { p -> p.isFinite() && p > 0 } }?.let { actualizado - SIETE_DIAS_MS }
            // El histórico del token alpha, si se ha cargado, llega más atrás que su serie de 7 días
            val inicio = minOf(series[s.idCoinGecko]?.inicio ?: hasta, semana ?: hasta)
            if (maxOf(s.fechaInicio, solicitado) < minOf(fin, inicio)) {
                val tao = series[Criptomoneda.BITTENSOR.idCoinGecko]?.inicio
                if (exigirCompleto || s.taoPuestos == null || tao == null) {
                    desde = maxOf(desde, minOf(fin, inicio))
                    aviso = "Histórico limitado de ${s.simbolo}"
                } else {
                    if (tao > maxOf(s.fechaInicio, desde)) {
                        desde = tao
                        aviso = "Histórico parcial"
                    }
                    estimados += s to minOf(fin, inicio)
                }
            }
        }
        if (actualAlFinal && fin > hasta && precios.precio(s) == null)
            return incompleto("Falta el precio de ${s.simbolo}")
    }
    if (desde >= hasta || (exigirCompleto && desde > solicitado))
        return incompleto(aviso ?: "Faltan precios del periodo")

    fun precio(id: String, t: Long) = if (precioEn != null) precioEn(id, t) else series[id]?.precioEn(t)
    // Si los precios no llegan hasta la primera operación, el tramo ya no empieza de cero
    val empiezaVacio = total || (desdeCero && desde == solicitado)
    val estimar = estimados.isNotEmpty()
    fun calcular(ops: List<OperacionEntity>, earn: List<Staking>, n: Int): Triple<List<PuntoEvolucion>, DesgloseVariacion?, List<Pair<Long, Double>>> {
        val movidas = ops + ajustesCartera(earn)
        val puntos = evolucionPatrimonio(
            movidas, monedas, ::precio, desde, hasta, n,
            valorExtra = { t, ultimo -> valorEnStakingEnInstante(earn, precios, t, ultimo, actualizado, estimar, ::precio) },
            precioActualAlFinal = actualAlFinal
        )
        // Lo que se movió antes del periodo ya está en el saldo inicial, salvo que se cuente desde cero
        val inicio = if (empiezaVacio) -1L else desde
        val flujos = flujosDeCaja(movidas, inicio, hasta, saldosPorCoste = empiezaVacio, precioEn = ::precio) +
            flujosStaking(earn, precios, inicio, hasta, actualizado, estimar, precioEn = ::precio)
        return Triple(puntos, if (empiezaVacio) desgloseDesdeCero(puntos, flujos) else desgloseVariacion(puntos, flujos), flujos)
    }
    val (puntos, desglose, flujos) = calcular(operaciones, stakings, muestras)
    if (desglose == null) return incompleto("Faltan precios del periodo")
    // Se atribuye una subnet al TAO que la financia. Las transferencias quedan dentro del mismo grupo.
    val porCripto = operaciones.groupBy { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }
    val porStaking = stakings.groupBy { it.criptoCartera }
    val activos = (porCripto.keys + porStaking.keys).mapNotNull { cripto ->
        val ops = porCripto[cripto].orEmpty()
        val earn = porStaking[cripto].orEmpty()
        val d = calcular(ops, earn, 2).second ?: return@mapNotNull null
        if (d.inicial == 0.0 && d.final == 0.0 && d.aportacion == 0.0 && d.rentabilidad == null) return@mapNotNull null
        val nombre = (cripto?.nombre ?: "Staking") + if (earn.any { it.tipo == TipoStaking.SUBNET }) " + subnets" else ""
        ResultadoActivo(cripto, nombre, d.resultado, d.rentabilidad, d.final, d.inicial, d.aportacion, d)
    }.sortedByDescending { kotlin.math.abs(it.resultado) }
    return PeriodoFinanciero(puntos, desglose, activos, aviso, flujos, estimados)
}
