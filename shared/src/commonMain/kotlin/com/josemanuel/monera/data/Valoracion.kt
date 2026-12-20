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
