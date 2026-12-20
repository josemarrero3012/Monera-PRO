package com.josemanuel.monera.data

/**
 * Valoración de la cartera (B3): funciones puras, sin red, sin base de datos y sin Android,
 * para que Android e iOS calculen exactamente lo mismo a partir de las mismas operaciones.
 */

/** Posición de un activo, identificada por su [clave] (por ejemplo, "BITCOIN"). */
data class PosicionValorada(
    val clave: String,
    override val unidades: Double,
    override val precio: Double,
    /** false si no había precio de mercado y se usó el de la última operación. */
    val precioDeMercado: Boolean
) : ConValor {
    val valor: Double get() = MotorFinanciero.producto(unidades, precio)
}

/**
 * Agrupa las operaciones por activo y calcula las unidades que se conservan.
 * El precio es el de mercado ([precioMercado]); si aún no ha llegado, el de la última operación con precio.
 * Los activos sin unidades se quedan fuera. Ordenadas de más a menos valor.
 */
fun valorarPosiciones(
    operaciones: List<OperacionEntity>,
    claveDe: (OperacionEntity) -> String,
    precioMercado: (clave: String) -> Double?
): List<PosicionValorada> =
    operaciones
        .groupBy(claveDe)
        .mapNotNull { (clave, ops) ->
            val unidades = MotorFinanciero.unidadesNetas(ops)
            if (unidades <= 0.0) return@mapNotNull null
            val mercado = precioMercado(clave)
            val precio = mercado
                ?: ops.filter { it.precioUnidad > 0 }.maxWithOrNull(compareBy({ it.fecha }, { it.id }))?.precioUnidad
                ?: 0.0
            PosicionValorada(clave, unidades, precio, mercado != null)
        }
        .sortedByDescending { it.valor }

/**
 * Rendimiento total en %: (valor actual + lo recuperado en ventas − lo invertido) / lo invertido.
 * null si no se conoce el coste de todo (saldos sin precio medio o ventas de unidades que no constan).
 */
fun rendimientoTotal(
    operaciones: List<OperacionEntity>,
    posiciones: List<ConValor>,
    claveDe: (OperacionEntity) -> String = { it.nombreCriptomoneda.uppercase() }
): Double? {
    val balance = MotorFinanciero.balance(operaciones)
    if (!balance.baseConocida || operaciones.groupBy(claveDe).values.any { !MotorFinanciero.coste(it).ventasCompletas }) return null
    val base = MotorFinanciero.suma(balance.aportado, balance.saldosIniciales)
    val resultado = MotorFinanciero.suma(MotorFinanciero.suma(MotorFinanciero.patrimonio(posiciones), balance.recuperado), -base)
    return MotorFinanciero.porcentaje(resultado, base)
}

/**
 * Algo que es tuyo pero no está disponible en la cartera porque está en Earn (staking).
 * [precio] es null si aún no se conoce: entonces no suma nada y la valoración queda parcial (un precio ausente no es cero).
 */
data class ActivoEarn(
    val clave: String,
    val unidades: Double,
    val precio: Double?
) {
    val valor: Double? get() = precio?.let { MotorFinanciero.producto(unidades, it) }
}

/** SIN_ACTIVOS: no hay nada que valorar. COMPLETA: todo con precio de mercado. PARCIAL: falta el precio de algo. */
enum class EstadoValoracion { SIN_ACTIVOS, COMPLETA, PARCIAL }

/**
 * La valoración de toda la cartera en un instante: lo disponible, lo que está en Earn y lo que no se ha podido valorar.
 * Cartera, Earn y Alertas usan esta misma cuenta, para que el total sea el mismo en todas partes.
 */
data class ValoracionCartera(
    val disponibles: List<PosicionValorada>,
    val earn: List<ActivoEarn>
) {
    val valorDisponible: Double = MotorFinanciero.patrimonio(disponibles)

    /** Solo lo que tiene precio: lo que no lo tiene aparece en [faltantes]. */
    val valorEarn: Double = earn.sumaDecimal { it.valor ?: 0.0 }

    val total: Double = MotorFinanciero.patrimonio(disponibles, valorEarn)

    /** Activos sin precio de mercado: en Earn no suman; en la cartera se estiman con el precio de la última operación. */
    val faltantes: List<String> =
        disponibles.filter { !it.precioDeMercado }.map { it.clave } + earn.filter { it.precio == null }.map { it.clave }

    val estado: EstadoValoracion = when {
        disponibles.isEmpty() && earn.isEmpty() -> EstadoValoracion.SIN_ACTIVOS
        faltantes.isNotEmpty() -> EstadoValoracion.PARCIAL
        else -> EstadoValoracion.COMPLETA
    }

    val earnCompleto: Boolean get() = earn.all { it.precio != null }

    /** Todo lo que tienes está en Earn: no hay que invitar a «tu primera compra». */
    val soloEarn: Boolean get() = disponibles.isEmpty() && earn.isNotEmpty()
}

/**
 * Valora la cartera: las operaciones (con los movimientos de Earn ya incluidos) dan lo disponible y [earn],
 * lo que está en staking. Un activo que pasa entero a Earn sale de lo disponible y se cuenta una sola vez.
 */
fun valorarCartera(
    operaciones: List<OperacionEntity>,
    claveDe: (OperacionEntity) -> String,
    precioMercado: (clave: String) -> Double?,
    earn: List<ActivoEarn>
): ValoracionCartera = ValoracionCartera(valorarPosiciones(operaciones, claveDe, precioMercado), earn)
