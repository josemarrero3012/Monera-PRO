package com.josemanuel.monera.data

import com.josemanuel.monera.data.remote.MonedaMercado
import kotlin.math.abs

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
    CINCO_ANOS("5 años", 1827),
    /** Desde la primera operación. La gráfica llega hasta donde hay precios (5 años); las cifras cuentan todo. */
    TODO("Todo", 1827);

    fun inicio(hasta: Long): Long = if (this == CINCO_ANOS || this == TODO) restarAnosUtc(hasta, 5) else hasta - duracion

    /**
     * El histórico que conviene pedir: si la primera operación es más reciente que el periodo, basta con uno más
     * corto y más detallado. Así «1 año», «5 años» y «Todo» dan la misma cifra a quien empezó hace un mes.
     */
    fun paraHistorico(primera: Long?, ahora: Long): PeriodoGrafica {
        val inicio = maxOf(inicio(ahora), primera ?: ahora)
        return DE_ACTIVO.firstOrNull { it.dias >= 7 && it.inicio(ahora) <= inicio && it <= this } ?: if (this == TODO) CINCO_ANOS else this
    }

    val duracion: Long get() = dias * DIA_MS

    val necesitaHistorico: Boolean get() = dias > 7

    companion object {
        val etiquetas = entries.map { it.etiqueta }

        /** Los de la gráfica de precio de una cripto, donde «Todo» no significa nada. */
        val DE_ACTIVO = entries.filter { it != TODO }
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
        if (instante < puntos.first().first - tolerancia || instante > puntos.last().first + tolerancia) return null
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

    /**
     * Precio en un instante, en línea recta entre los dos puntos que lo rodean. Con un precio por semana evita los
     * escalones de [precioEn]; fuera de los datos se comporta igual.
     */
    fun precioEntre(instante: Long): Double? {
        val siguiente = puntos.binarySearchBy(instante) { it.first }
        if (siguiente >= 0) return puntos[siguiente].second
        val despues = puntos.getOrNull(-siguiente - 1)
        val antes = puntos.getOrNull(-siguiente - 2)
        if (antes == null || despues == null) return precioEn(instante)
        val parte = (instante - antes.first).toDouble() / (despues.first - antes.first)
        return antes.second + (despues.second - antes.second) * parte
    }

    /** Lo lejos que queda [instante] del precio más cercano, o null si no hay ninguno. */
    fun distancia(instante: Long): Long? {
        val i = puntos.binarySearchBy(instante) { it.first }
        if (i >= 0) return 0
        return listOfNotNull(puntos.getOrNull(-i - 1), puntos.getOrNull(-i - 2)).minOfOrNull { abs(it.first - instante) }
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

/**
 * Evolución del patrimonio entre [desde] y [hasta] en [puntos] instantes.
 * Para cada instante usa las unidades que el usuario tenía entonces y el precio que da [precioEn].
 * Una cotización ausente interrumpe la serie para evitar variaciones ficticias.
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
    /** null si no se puede valorar en ese instante: entonces no hay gráfica, como con un precio de la cartera. */
    valorExtra: (instante: Long, esUltimo: Boolean) -> Double? = { _, _ -> 0.0 },
    precioActualAlFinal: Boolean = true
): List<PuntoEvolucion> {
    if (hasta <= desde || puntos < 2) return emptyList()
    val porCripto = operaciones.groupBy { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda)?.name ?: it.nombreCriptomoneda.uppercase() }.values.map { ops ->
        val cripto = Criptomoneda.desdeNombreGuardado(ops.first().nombreCriptomoneda)
        val ordenadas = ops.sortedWith(ORDEN_CUENTAS)
        var contadas = -1
        var saldo = DECIMAL_CERO
        // Los instantes son crecientes: el saldo solo se rehace cuando ha entrado alguna operación más
        val saldoEn: (Long) -> Decimal = { t ->
            val hechas = ordenadas.count { it.fecha <= t }
            if (hechas != contadas) {
                contadas = hechas
                saldo = ordenadas.fold(DECIMAL_CERO) { s, op -> if (op.fecha <= t) MotorFinanciero.saldoTras(s, op) else s }
            }
            saldo
        }
        Triple(cripto, monedas.find { it.id == cripto?.idCoinGecko }, saldoEn)
    }
    return (0 until puntos).map { i ->
        val esUltimo = i == puntos - 1
        val actualAlFinal = esUltimo && precioActualAlFinal
        val instante = if (esUltimo) hasta else desde + ((hasta - desde) * (i / (puntos - 1.0))).toLong()
        var cartera = (valorExtra(instante, actualAlFinal) ?: return emptyList()).decimal()
        for ((cripto, moneda, saldoEn) in porCripto) {
            val unidades = saldoEn(instante)
            if (unidades.signo() <= 0) continue
            val precio = if (actualAlFinal) moneda?.precioActual else cripto?.let { precioEn(it.idCoinGecko, instante) }
            if (precio == null || precio <= 0 || !precio.isFinite()) return emptyList()
            cartera += unidades * precio.decimal()
        }
        PuntoEvolucion(instante, cartera.doble())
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
 *   Con [saldosPorCoste], el importe con el que se apuntaron: el mismo que enseña Operaciones.
 * Los movimientos internos (lo que pasa a Earn) tienen importe 0 y no son flujos.
 *
 * Quien vende más de lo que tiene apuntado no gana ese dinero: le falta una compra. Las unidades sin origen no
 * estaban en la cartera, así que esa parte de la venta no cuenta.
 */
fun flujosDeCaja(
    operaciones: List<OperacionEntity>,
    desde: Long,
    hasta: Long,
    saldosPorCoste: Boolean = false,
    /** Se llama por cada movimiento que no se puede contar porque falta su precio. */
    alFaltar: () -> Unit = {},
    precioEn: (idCoinGecko: String, instante: Long) -> Double? = { _, _ -> null }
): List<Pair<Long, Double>> =
    flujosPorOperacion(operaciones, desde, hasta, saldosPorCoste, alFaltar, precioEn).map { (op, importe) -> op.fecha to importe }.sortedBy { it.first }

/** Lo mismo que [flujosDeCaja], con la operación de la que sale cada importe. */
internal fun flujosPorOperacion(
    operaciones: List<OperacionEntity>,
    desde: Long,
    hasta: Long,
    saldosPorCoste: Boolean,
    alFaltar: () -> Unit,
    precioEn: (idCoinGecko: String, instante: Long) -> Double?
): List<Pair<OperacionEntity, Double>> = operaciones.groupBy(::claveCartera).values.flatMap { ops ->
    val cripto = Criptomoneda.desdeNombreGuardado(ops.first().nombreCriptomoneda)
    fun precio(op: OperacionEntity) = cripto?.let { precioEn(it.idCoinGecko, op.fecha) }
    var saldo = DECIMAL_CERO
    ops.sortedWith(ORDEN_CUENTAS).mapNotNull { op ->
        val movidas = (if (op.esVenta) -op.totalUnidades else op.totalUnidades).decimal()
        val antes = saldo
        saldo = MotorFinanciero.saldoTras(saldo, op)
        // Lo que cambia de verdad lo que tienes: nunca se tiene menos que nada
        val reales = saldo - antes
        if (op.fecha <= desde || op.fecha > hasta || movidas.signo() == 0) return@mapNotNull null
        val interno = op.importeEuros <= 0 && !op.esSaldoInicial
        val importe = when {
            interno -> {
                val fuera = reales - movidas
                if (fuera.signo() == 0) return@mapNotNull null
                val suyo = precio(op)
                if (suyo == null) alFaltar()
                return@mapNotNull suyo?.let { op to (fuera * it.decimal()).doble() }
            }
            op.esSaldoInicial -> {
                if (saldosPorCoste && op.importeEuros > 0) op.importeEuros
                else {
                    val suyo = precio(op) ?: op.precioUnidad.takeIf { it > 0 }
                    if (suyo == null) alFaltar()
                    MotorFinanciero.producto(op.totalUnidades, suyo ?: 0.0)
                }
            }
            op.esVenta -> -op.importeNeto
            else -> op.importeNeto
        }
        if (reales.signo() == 0) null
        else op to if (reales.compareTo(movidas) == 0) importe else (importe.decimal() * reales).entre(movidas).doble()
    }
}

/**
 * Un saldo inicial sin fecha ni precio cuenta desde el día en que se apuntó, que es lo que dice la app al guardarlo:
 * lo que pasó antes no es resultado de nada que Monera conozca. Los de antes de guardar el alta se quedan igual.
 */
fun OperacionEntity.conFechaDeCuenta(): OperacionEntity =
    if (sinFecha() && !precioMedioConocido && creada > 0) copy(fecha = creada) else this

/**
 * El mismo instante [anos] años antes en el calendario UTC, como GregorianCalendar.add(YEAR, -n):
 * el 29 de febrero pasa al 28 si el año de destino no es bisiesto.
 */
internal fun restarAnosUtc(instante: Long, anos: Int): Long {
    val diaMs = 86_400_000L
    val dias = instante.floorDiv(diaMs)
    val resto = instante - dias * diaMs
    val (a, m, d) = civilDesdeDias(dias)
    val anoDestino = a - anos
    val dia = minOf(d, diasDelMes(anoDestino, m))
    return diasDesdeCivil(anoDestino, m, dia) * diaMs + resto
}

private fun esBisiesto(a: Long) = (a % 4 == 0L && a % 100 != 0L) || a % 400 == 0L

private fun diasDelMes(a: Long, m: Int) = when (m) {
    2 -> if (esBisiesto(a)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

/** Días desde 1970-01-01 → (año, mes, día). Algoritmo de H. Hinnant. */
private fun civilDesdeDias(diasEpoch: Long): Triple<Long, Int, Int> {
    val z = diasEpoch + 719_468
    val era = (if (z >= 0) z else z - 146_096) / 146_097
    val doe = z - era * 146_097
    val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
    val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
    return Triple(yoe + era * 400 + if (m <= 2) 1 else 0, m, d)
}

/** (año, mes, día) → días desde 1970-01-01. */
private fun diasDesdeCivil(ano: Long, mes: Int, dia: Int): Long {
    val y = if (mes <= 2) ano - 1 else ano
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = if (mes > 2) mes - 3 else mes + 9
    val doy = (153 * mp + 2) / 5 + dia - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146_097 + doe - 719_468
}

/** Día UTC de un instante en formato ISO («2026-12-21»), para las APIs de tipos de cambio. */
fun fechaIsoUtc(instante: Long): String {
    val (a, m, d) = civilDesdeDias(instante.floorDiv(86_400_000L))
    return "$a-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

/** «2026-12-21» → días desde 1970 (UTC), o null si no es una fecha ISO. */
fun diaDesdeIsoUtc(fecha: String): Long? {
    val partes = fecha.split("-").mapNotNull { it.toIntOrNull() }
    if (partes.size != 3) return null
    return diasDesdeCivil(partes[0].toLong(), partes[1], partes[2])
}
