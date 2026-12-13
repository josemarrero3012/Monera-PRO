package com.josemanuel.monera.data

import com.josemanuel.monera.data.remote.MonedaMercado
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Posición actual del usuario en una criptomoneda, calculada a partir de sus operaciones. */
data class Posicion(
    val cripto: Criptomoneda?,
    val nombreGuardado: String,
    val unidades: Double,
    val precio: Double
) {
    val valor: Double get() = unidades * precio
}

private const val UNIDADES_MINIMAS = 1e-12
const val SIETE_DIAS_MS = 7L * 24 * 60 * 60 * 1000

private fun unidadesNetas(operaciones: List<OperacionEntity>): Double =
    operaciones.sumOf { if (it.esVenta) -it.totalUnidades else it.totalUnidades }

/**
 * Agrupa las operaciones por criptomoneda y calcula las unidades que el usuario conserva.
 * El valor se calcula con el precio de mercado; si aún no ha llegado, con el precio de la última operación.
 */
fun calcularPosiciones(
    operaciones: List<OperacionEntity>,
    monedas: List<MonedaMercado>
): List<Posicion> =
    operaciones
        .groupBy { it.nombreCriptomoneda.uppercase() }
        .mapNotNull { (nombre, ops) ->
            val unidades = unidadesNetas(ops)
            if (unidades <= UNIDADES_MINIMAS) return@mapNotNull null
            val cripto = Criptomoneda.desdeNombreGuardado(nombre)
            val precioMercado = monedas.find { it.id == cripto?.idCoinGecko }?.precioActual
            val precio = precioMercado ?: ops.filter { it.precioUnidad > 0 }.maxByOrNull { it.fecha }?.precioUnidad ?: 0.0
            Posicion(cripto = cripto, nombreGuardado = nombre, unidades = unidades, precio = precio)
        }
        .sortedByDescending { it.valor }

/**
 * Coste de una posición por el método del coste medio: lo que te han costado las unidades que conservas,
 * y lo que ganaste o perdiste en las ventas (ganancia realizada). Las comisiones cuentan como coste.
 */
data class CostePosicion(
    val unidades: Double,
    val coste: Double,
    val gananciaRealizada: Double,
    val hayVentas: Boolean
) {
    val costeMedio: Double? get() = if (unidades > UNIDADES_MINIMAS && coste > 0) coste / unidades else null

    /** Ganancia o pérdida latente (sin vender) al precio dado. null si no se conoce el coste. */
    fun gananciaLatente(precio: Double): Double? = if (costeMedio == null) null else unidades * precio - coste
}

/** Calcula el coste de las operaciones de una sola cripto (sin los movimientos internos de Earn). */
fun calcularCoste(operaciones: List<OperacionEntity>): CostePosicion {
    var unidades = 0.0
    var coste = 0.0
    var realizada = 0.0
    var hayVentas = false
    operaciones.sortedBy { it.fecha }.forEach { op ->
        if (op.esVenta) {
            hayVentas = true
            val vendidas = min(op.totalUnidades, unidades)
            val costeVendido = if (unidades > UNIDADES_MINIMAS) coste * vendidas / unidades else 0.0
            // Si se vende más de lo registrado, solo cuenta la parte de las unidades que se conocen
            val parte = if (op.totalUnidades > 0) vendidas / op.totalUnidades else 0.0
            realizada += op.importeNeto * parte - costeVendido
            unidades = max(0.0, unidades - op.totalUnidades)
            coste = max(0.0, coste - costeVendido)
        } else {
            unidades += op.totalUnidades
            coste += if (op.esSaldoInicial) op.importeEuros else op.importeNeto
        }
    }
    return CostePosicion(unidades, coste, realizada, hayVentas)
}

/**
 * Inicio del periodo de la gráfica: hace 7 días o, si es posterior, la fecha de la primera operación
 * (o del primer staking, que llega en [fechasExtra]).
 */
fun inicioEvolucion(
    operaciones: List<OperacionEntity>,
    ahora: Long = System.currentTimeMillis(),
    fechasExtra: List<Long> = emptyList()
): Long = max(ahora - SIETE_DIAS_MS, (operaciones.map { it.fecha } + fechasExtra).minOrNull() ?: ahora)

/**
 * Evolución del patrimonio en los últimos 7 días (o desde la primera operación si es más reciente).
 * Para cada instante usa las unidades que el usuario tenía en ese momento y el precio horario de CoinGecko.
 * [valorExtra] suma lo que no está en la cartera (lo que hay en staking) en cada instante;
 * su segundo parámetro indica si es el último punto, que usa el precio actual.
 */
fun calcularEvolucionPatrimonio(
    operaciones: List<OperacionEntity>,
    monedas: List<MonedaMercado>,
    ahora: Long = System.currentTimeMillis(),
    puntos: Int = 120,
    fechasExtra: List<Long> = emptyList(),
    valorExtra: (instante: Long, esUltimo: Boolean) -> Double = { _, _ -> 0.0 }
): List<Double> {
    if (operaciones.isEmpty() && fechasExtra.isEmpty()) return emptyList()
    val inicioSerie = ahora - SIETE_DIAS_MS
    val inicio = min(inicioEvolucion(operaciones, ahora, fechasExtra), ahora)
    val porCripto = operaciones.groupBy { it.nombreCriptomoneda.uppercase() }

    return (0 until puntos).map { i ->
        val fraccion = i / (puntos - 1).toDouble()
        val instante = inicio + ((ahora - inicio) * fraccion).toLong()

        valorExtra(instante, i == puntos - 1) + porCripto.values.sumOf { ops ->
            val unidades = max(0.0, unidadesNetas(ops.filter { it.fecha <= instante }))
            if (unidades <= UNIDADES_MINIMAS) return@sumOf 0.0

            val cripto = Criptomoneda.desdeNombreGuardado(ops.first().nombreCriptomoneda)
            val moneda = monedas.find { it.id == cripto?.idCoinGecko }
            val serie = moneda?.evolucion7d.orEmpty()
            val precio = when {
                i == puntos - 1 && moneda != null -> moneda.precioActual
                serie.isNotEmpty() -> {
                    // La serie de CoinGecko cubre los últimos 7 días: se busca el punto más cercano al instante
                    val posicion = (instante - inicioSerie).toDouble() / SIETE_DIAS_MS
                    serie[(posicion * (serie.size - 1)).roundToInt().coerceIn(0, serie.size - 1)]
                }
                else -> ops.filter { it.precioUnidad > 0 }.maxByOrNull { it.fecha }?.precioUnidad ?: 0.0
            }
            unidades * precio
        }
    }
}
