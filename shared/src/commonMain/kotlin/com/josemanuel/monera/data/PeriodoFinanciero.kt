package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.*
import com.josemanuel.monera.data.remote.MonedaMercado

data class ResultadoActivo(val cripto: Criptomoneda?, val nombre: String, val resultado: Double, val rentabilidad: Double?)

data class PeriodoFinanciero(
    val puntos: List<PuntoEvolucion>,
    val desglose: DesgloseVariacion?,
    val activos: List<ResultadoActivo>,
    val limitacion: String?,
    /** Dinero que entró (+) o salió (−) en el periodo, con su instante. */
    val flujos: List<Pair<Long, Double>> = emptyList()
)

/** La cartera y el resumen semanal comparten la misma ventana, flujos y valoración por activo. */
fun evaluarPeriodo(
    operaciones: List<OperacionEntity>, stakings: List<Staking>, precios: PreciosEarn,
    monedas: List<MonedaMercado>, series: Map<String, SeriePrecios>,
    actualizado: Long, solicitado: Long, hasta: Long, muestras: Int, actualAlFinal: Boolean,
    exigirCompleto: Boolean = false
): PeriodoFinanciero {
    fun incompleto(motivo: String) = PeriodoFinanciero(emptyList(), null, emptyList(), motivo)
    var desde = solicitado
    var aviso: String? = null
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
            val datos = precios.serie(s)
            val inicio = if (datos.size >= 2 && datos.all { it.isFinite() && it > 0 })
                actualizado - SIETE_DIAS_MS else hasta
            if (maxOf(s.fechaInicio, solicitado) < minOf(fin, inicio)) {
                desde = maxOf(desde, minOf(fin, inicio))
                aviso = "Histórico limitado de ${s.simbolo}"
            }
        }
        if (actualAlFinal && fin > hasta && precios.precio(s) == null)
            return incompleto("Falta el precio de ${s.simbolo}")
    }
    if (desde >= hasta || (exigirCompleto && desde > solicitado))
        return incompleto(aviso ?: "Faltan precios del periodo")

    fun precio(id: String, t: Long) = series[id]?.precioEn(t)
    fun calcular(ops: List<OperacionEntity>, earn: List<Staking>, n: Int): Triple<List<PuntoEvolucion>, DesgloseVariacion?, List<Pair<Long, Double>>> {
        val puntos = evolucionPatrimonio(
            ops + ajustesCartera(earn), monedas, ::precio, desde, hasta, n,
            valorExtra = { t, ultimo -> valorEnStakingEnInstante(earn, precios, t, ultimo, actualizado, ::precio) },
            precioActualAlFinal = actualAlFinal
        )
        val flujos = flujosDeCaja(ops, desde, hasta, ::precio) +
            flujosStaking(earn, precios, desde, hasta, actualizado, ::precio)
        return Triple(puntos, desgloseVariacion(puntos, flujos), flujos)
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
        val nombre = (cripto?.nombre ?: "Earn") + if (earn.any { it.tipo == TipoStaking.SUBNET }) " + subnets" else ""
        ResultadoActivo(cripto, nombre, d.resultado, d.rentabilidad)
    }.sortedByDescending { kotlin.math.abs(it.resultado) }
    return PeriodoFinanciero(puntos, desglose, activos, aviso, flujos)
}
