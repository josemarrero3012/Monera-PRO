package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.earn.flujosStaking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.screens.idsNecesarios
import com.josemanuel.monera.ui.screens.seriesPrecios
import com.josemanuel.monera.viewmodel.EstadoHistorico

/**
 * Lo que tienes, lo que has puesto y lo que has ganado desde el principio, de una cripto o de toda la cartera.
 * La ganancia incluye lo que ya vendiste y lo que ha dado el staking, así que la suma de todas las criptos es la
 * ganancia de la cartera. Es la misma cuenta que el periodo «Todo» de Cartera.
 */
data class CuentaActivo(
    val tienes: Double,
    val puesto: Double,
    /** Todo lo que ha entrado, sin restar lo retirado: sobre esto se calcula el porcentaje. */
    private val entradas: Double
) {
    val ganado: Double get() = MotorFinanciero.suma(tienes, -puesto)
    val rentabilidad: Double? get() = MotorFinanciero.porcentaje(ganado, entradas)

    /** La misma cuenta contada como un periodo que empieza en cero. */
    fun comoDesglose(desde: Long, hasta: Long) = DesgloseVariacion(0.0, tienes, puesto, desde, hasta, entradas)
}

/** La cuenta de estas operaciones y stakings, o null si falta algún precio para saberla. */
fun cuentaDesdeSiempre(
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    precios: PreciosEarn,
    monedas: List<MonedaMercado>,
    actualizado: Long,
    precioEn: (idCoinGecko: String, instante: Long) -> Double?
): CuentaActivo? {
    if (operaciones.isEmpty() && stakings.isEmpty()) return null
    val valoracion = valorarCartera(operaciones, stakings, monedas, precios)
    if (valoracion.estado == EstadoValoracion.PARCIAL) return null
    var falta = false
    val movidas = operaciones.map { it.conFechaDeCuenta() } + ajustesCartera(stakings)
    val flujos = flujosDeCaja(movidas, -1L, Long.MAX_VALUE, saldosPorCoste = true, alFaltar = { falta = true }, precioEn = precioEn) +
        flujosStaking(stakings, precios, -1L, Long.MAX_VALUE, actualizado, estimar = true, alFaltar = { falta = true }, precioEn = precioEn)
    if (falta) return null
    return CuentaActivo(valoracion.total, flujos.sumaDecimal { it.second }, flujos.filter { it.second > 0 }.sumaDecimal { it.second })
}

/** La cuenta de una sola cripto, con las subnets que salen de ella. */
fun cuentaDeCripto(
    cripto: Criptomoneda,
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    precios: PreciosEarn,
    monedas: List<MonedaMercado>,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico> = emptyMap()
): CuentaActivo? {
    val suyas = operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto }
    val suyos = stakings.filter { it.criptoCartera == cripto }
    // El histórico más largo que se haya cargado de cada cripto: solo hace falta para lo que llegó de fuera al staking
    val series = PeriodoGrafica.entries.map { seriesPrecios(idsNecesarios(suyas, suyos), monedas, actualizado, historicos, it) }
    return cuentaDesdeSiempre(suyas, suyos, precios, monedas, actualizado) { id, t -> series.firstNotNullOfOrNull { it[id]?.precioEn(t) } }
}

/** true si algún staking no salió de la cartera: es dinero puesto que no consta en ninguna operación. */
fun hayStakingDeFuera(stakings: List<Staking>): Boolean =
    stakings.any { it.salidaCartera <= 0 || (it.tipo == TipoStaking.NORMAL && it.cantidad > it.salidaCartera) }
