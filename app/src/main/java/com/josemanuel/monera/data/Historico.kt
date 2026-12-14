package com.josemanuel.monera.data

import com.josemanuel.monera.data.remote.MonedaMercado
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

const val DIA_MS = 24L * 60 * 60 * 1000

/**
 * Periodos de las gráficas. 24 h y 7 días salen de la gráfica de 7 días que ya trae el listado de CoinGecko;
 * 1 mes, 1 año y 5 años necesitan pedir el histórico de cada cripto (se guarda en caché, ver MercadoRepository).
 */
enum class PeriodoGrafica(val etiqueta: String, val dias: Int) {
    DIA("24 h", 1),
    SEMANA("7 días", 7),
    MES("1 mes", 30),
    ANO("1 año", 365),
    CINCO_ANOS("5 años", 1827);

    fun inicio(hasta: Long): Long = if (this == CINCO_ANOS) {
        java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = hasta
            add(java.util.Calendar.YEAR, -5)
        }.timeInMillis
    } else hasta - duracion

    val duracion: Long get() = dias * DIA_MS

    val necesitaHistorico: Boolean get() = dias > 7

    companion object {
        val etiquetas = entries.map { it.etiqueta }
    }
}

/** Precios de una cripto con su instante, del más antiguo al más reciente. */
class SeriePrecios(val puntos: List<Pair<Long, Double>>) {

    val inicio: Long? get() = puntos.firstOrNull()?.first

    /**
     * Precio en un instante: el del punto más cercano. Antes del primer punto (con un margen de [tolerancia])
     * devuelve null: no se inventan precios fuera del periodo que cubren los datos.
     */
    fun precioEn(instante: Long, tolerancia: Long = 3 * 60 * 60 * 1000L): Double? {
        if (puntos.isEmpty()) return null
        if (instante < puntos.first().first - tolerancia) return null
        var bajo = 0
        var alto = puntos.lastIndex
        while (bajo < alto) {
            val medio = (bajo + alto) / 2
            if (puntos[medio].first < instante) bajo = medio + 1 else alto = medio
        }
        val despues = puntos[bajo]
        val antes = puntos.getOrNull(bajo - 1)
        return if (antes != null && abs(antes.first - instante) < abs(despues.first - instante)) antes.second else despues.second
    }

    /** Une dos series del mismo activo; donde se solapan se queda con la más detallada (la de más puntos por día). */
    fun combinar(otra: SeriePrecios?): SeriePrecios {
        if (otra == null || otra.puntos.isEmpty()) return this
        if (puntos.isEmpty()) return otra
        val (fina, gruesa) = if (densidad() >= otra.densidad()) this to otra else otra to this
        val desde = fina.puntos.first().first
        val hasta = fina.puntos.last().first
        val fuera = gruesa.puntos.filter { it.first < desde || it.first > hasta }
        return SeriePrecios((fuera + fina.puntos).sortedBy { it.first })
    }

    private fun densidad(): Double {
        if (puntos.size < 2) return 0.0
        return puntos.size / ((puntos.last().first - puntos.first().first).toDouble() / DIA_MS).coerceAtLeast(1e-6)
    }
}

/**
 * Serie de 7 días del listado de CoinGecko (precios horarios). CoinGecko no da los instantes:
 * se reparten por igual entre hace 7 días y la hora de la última actualización.
 */
fun MonedaMercado.serie7d(actualizado: Long): SeriePrecios {
    val serie = evolucion7d
    if (serie.size < 2) return SeriePrecios(emptyList())
    val inicio = actualizado - 7 * DIA_MS
    val paso = (actualizado - inicio).toDouble() / (serie.size - 1)
    return SeriePrecios(serie.mapIndexed { i, p -> (inicio + (i * paso).toLong()) to p })
}

/** Últimos valores de una serie de 7 días que caen dentro de las últimas [horas] (para las minigráficas de 24 h). */
fun List<Double>.ultimasHoras(horas: Int = 24): List<Double> {
    if (size < 2) return this
    val porHora = (size - 1) / (7.0 * 24)
    val n = (horas * porHora).toInt().coerceIn(2, size)
    return takeLast(n)
}

/** Un punto de la evolución del patrimonio. */
data class PuntoEvolucion(val instante: Long, val valor: Double)

/**
 * Evolución del patrimonio entre [desde] y [hasta] en [puntos] instantes.
 * Para cada instante usa las unidades que el usuario tenía entonces y el precio que da [precioEn].
 * Si no hay precio de mercado para ese instante, usa el de su última operación (dato real del usuario).
 * El último punto usa el precio actual (salvo con [precioActualAlFinal] a false, para periodos pasados).
 * [valorExtra] suma lo que no está en la cartera (Earn).
 */
fun evolucionPatrimonio(
    operaciones: List<OperacionEntity>,
    monedas: List<MonedaMercado>,
    precioEn: (idCoinGecko: String, instante: Long) -> Double?,
    desde: Long,
    hasta: Long,
    puntos: Int = 120,
    valorExtra: (instante: Long, esUltimo: Boolean) -> Double = { _, _ -> 0.0 },
    precioActualAlFinal: Boolean = true
): List<PuntoEvolucion> {
    if (hasta <= desde || puntos < 2) return emptyList()
    val porCripto = operaciones.groupBy { it.nombreCriptomoneda.uppercase() }.values.map { ops ->
        val cripto = Criptomoneda.desdeNombreGuardado(ops.first().nombreCriptomoneda)
        Triple(cripto, monedas.find { it.id == cripto?.idCoinGecko }, ops.sortedBy { it.fecha })
    }
    return (0 until puntos).map { i ->
        val esUltimo = i == puntos - 1
        val actualAlFinal = esUltimo && precioActualAlFinal
        val instante = if (esUltimo) hasta else desde + ((hasta - desde) * (i / (puntos - 1.0))).toLong()
        val cartera = porCripto.sumOf { (cripto, moneda, ops) ->
            val unidades = max(0.0, ops.filter { it.fecha <= instante }.sumOf { if (it.esVenta) -it.totalUnidades else it.totalUnidades })
            if (unidades <= 1e-12) return@sumOf 0.0
            val precio = when {
                actualAlFinal && moneda != null -> moneda.precioActual
                else -> cripto?.let { precioEn(it.idCoinGecko, instante) }
                    ?: ops.filter { it.precioUnidad > 0 && it.fecha <= instante }.maxByOrNull { it.fecha }?.precioUnidad
                    ?: ops.filter { it.precioUnidad > 0 }.minByOrNull { it.fecha }?.precioUnidad
                    ?: moneda?.precioActual
                    ?: 0.0
            }
            unidades * precio
        }
        PuntoEvolucion(instante, cartera + valorExtra(instante, actualAlFinal))
    }
}

/** Primer instante con operaciones; las de saldo inicial sin fecha (0) cuentan como «desde siempre». */
fun primeraFecha(operaciones: List<OperacionEntity>, fechasExtra: List<Long> = emptyList()): Long? =
    (operaciones.map { it.fecha } + fechasExtra).minOrNull()

/**
 * Dinero que entra (+) o sale (−) de la cartera por decisión del usuario: compras, ventas y saldos iniciales.
 * No es rentabilidad: una aportación no es una ganancia.
 * - Compra: lo pagado, comisión incluida.
 * - Venta: lo recibido, ya sin la comisión (en negativo).
 * - Saldo inicial: lo que valían esas unidades ese día ([precioEn]); si no se sabe, su precio medio.
 * Los movimientos internos (lo que pasa a Earn) tienen importe 0 y no son flujos.
 */
fun flujosDeCaja(
    operaciones: List<OperacionEntity>,
    desde: Long,
    hasta: Long,
    precioEn: (idCoinGecko: String, instante: Long) -> Double? = { _, _ -> null }
): List<Pair<Long, Double>> = operaciones
    .filter { it.fecha in (desde + 1)..hasta && (it.importeEuros > 0 || it.esSaldoInicial) }
    .map { op ->
        val flujo = when {
            op.esSaldoInicial -> {
                val precio = Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)?.let { precioEn(it.idCoinGecko, op.fecha) }
                op.totalUnidades * (precio ?: op.precioUnidad)
            }
            op.esVenta -> -(op.importeEuros - op.comisionEuros)
            else -> op.importeEuros + op.comisionEuros
        }
        op.fecha to flujo
    }

/**
 * Cómo se explica el cambio del patrimonio en un periodo: lo que había, lo que aportaste (neto)
 * y el resultado de mercado. La rentabilidad usa el método de Dietz modificado: cada aportación
 * pesa según el tiempo que ha estado invertida, así una compra de ayer no infla ni hunde el porcentaje.
 */
data class DesgloseVariacion(
    val inicial: Double,
    val final: Double,
    val aportacion: Double,
    val desde: Long,
    val hasta: Long,
    private val base: Double
) {
    val variacion: Double get() = final - inicial
    val resultado: Double get() = variacion - aportacion

    /** Rentabilidad del periodo en %, o null si no había nada invertido con lo que compararla. */
    val rentabilidad: Double? get() = if (base > 1e-9) resultado / base * 100 else null
}

fun desgloseVariacion(serie: List<PuntoEvolucion>, flujos: List<Pair<Long, Double>>): DesgloseVariacion? {
    if (serie.size < 2) return null
    val desde = serie.first().instante
    val hasta = serie.last().instante
    val duracion = (hasta - desde).toDouble().coerceAtLeast(1.0)
    val enPeriodo = flujos.filter { it.first > desde && it.first <= hasta }
    val aportacion = enPeriodo.sumOf { it.second }
    val base = serie.first().valor + enPeriodo.sumOf { (t, f) -> f * (hasta - t) / duracion }
    return DesgloseVariacion(serie.first().valor, serie.last().valor, aportacion, desde, hasta, base)
}

/** Inicio real de un periodo: no antes de la primera operación (ni de la primera fecha con datos). */
fun inicioPeriodo(periodo: PeriodoGrafica, ahora: Long, primera: Long?, primerDato: Long? = null): Long =
    max(max(periodo.inicio(ahora), primera ?: ahora), primerDato ?: Long.MIN_VALUE).let { min(it, ahora) }
