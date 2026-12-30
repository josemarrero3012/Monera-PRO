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
    // Solo hace falta para lo que llegó de fuera al staking y para lo que ya se tenía sin precio
    return cuentaDesdeSiempre(suyas, suyos, precios, monedas, actualizado, preciosDeEntonces(idsNecesarios(suyas, suyos), monedas, actualizado, historicos))
}

/** Lo que valía cada cripto en un momento, con el histórico más largo que se haya cargado: el mismo que usa «Todo». */
fun preciosDeEntonces(
    ids: Set<String>,
    monedas: List<MonedaMercado>,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico>
): (idCoinGecko: String, instante: Long) -> Double? {
    if (ids.isEmpty()) return { _, _ -> null }
    val series = PeriodoGrafica.entries.reversed().map { seriesPrecios(ids, monedas, actualizado, historicos, it) }
    return { id, t -> series.firstNotNullOfOrNull { it[id]?.precioEn(t) } }
}

/** Las criptos que ya se tenían y se apuntaron sin precio: para contarlas hay que saber lo que valían. */
fun idsSinPrecio(operaciones: List<OperacionEntity>): Set<String> =
    operaciones.filter { it.esSaldoInicial && it.importeEuros <= 0 }
        .mapNotNull { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda)?.idCoinGecko }.toSet()

/** De dónde sale lo que has puesto en unas operaciones, con las mismas reglas que Cartera. */
data class LoPuesto(
    val compras: Double,
    val saldosIniciales: Double,
    val ventas: Double,
    val comisiones: Double,
    /** Lo que ya se tenía, sin precio apuntado y sin saber lo que valía: no se puede contar. */
    val sinPrecio: Int,
    /** Hay ventas de más de lo que se tenía: lo que no tiene compra apuntada no cuenta. */
    val ventasSinCompra: Boolean
) {
    val total: Double get() = MotorFinanciero.suma(MotorFinanciero.suma(compras, saldosIniciales), -ventas)
}

/**
 * Lo puesto en las operaciones que cumplen [filtro]. Se miran [todas], también lo que pasó a staking, porque cuánto de
 * una venta cuenta depende de lo que se tenía ese día.
 */
fun loPuesto(
    todas: List<OperacionEntity>,
    stakings: List<Staking> = emptyList(),
    precioEn: (idCoinGecko: String, instante: Long) -> Double? = { _, _ -> null },
    filtro: (OperacionEntity) -> Boolean = { true }
): LoPuesto {
    val flujos = flujosPorOperacion(todas.map { it.conFechaDeCuenta() } + ajustesCartera(stakings), -1L, Long.MAX_VALUE, saldosPorCoste = true, alFaltar = {}, precioEn = precioEn)
        .filter { (op, _) -> (op.importeEuros > 0 || op.esSaldoInicial) && filtro(op) }
    val ventas = -flujos.filter { it.first.esVenta }.sumaDecimal { it.second }
    val apuntadas = todas.filter { filtro(it) && it.esVenta && it.importeEuros > 0 }.sumaDecimal { it.importeNeto }
    return LoPuesto(
        compras = flujos.filter { !it.first.esVenta && !it.first.esSaldoInicial }.sumaDecimal { it.second },
        saldosIniciales = flujos.filter { it.first.esSaldoInicial }.sumaDecimal { it.second },
        ventas = if (ventas == 0.0) 0.0 else ventas,
        comisiones = flujos.sumaDecimal { (op, _) -> op.comisionEuros },
        sinPrecio = flujos.count { (op, importe) -> op.esSaldoInicial && importe <= 0 },
        ventasSinCompra = apuntadas - ventas >= 0.005
    )
}

/** true si algún staking no salió de la cartera: es dinero puesto que no consta en ninguna operación. */
fun hayStakingDeFuera(stakings: List<Staking>): Boolean =
    stakings.any { it.salidaCartera <= 0 || (it.tipo == TipoStaking.NORMAL && it.cantidad > it.salidaCartera) }
