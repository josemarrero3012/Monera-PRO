package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.doble
import com.josemanuel.monera.data.redondear

/** Importe en euros con formato español y redondeo bancario: 1234.5 → «1.234,50 €». */
expect fun formatearEuros(importe: Double): String

/** Unidades con todos sus decimales (hasta 18), sin ceros de sobra. */
internal expect fun formatearUnidadesExactas(cantidad: Double): String

/**
 * Unidades de una cripto con 8 decimales como mucho, los de un satoshi: 0.00242515 → «0,00242515».
 * Lo que se guarda no se redondea; solo por debajo de una millonésima se enseñan más, para que no quede en cero.
 */
fun formatearUnidades(cantidad: Double): String {
    if (!cantidad.isFinite()) return formatearUnidadesExactas(cantidad)
    val decimales = if (kotlin.math.abs(cantidad) < 1e-6) 14 else 8
    return formatearUnidadesExactas(cantidad.decimal().redondear(decimales).doble())
}

/** Valor de algo que se tiene: si es menos de un céntimo lo dice, porque «0,00 €» parece que no hay nada. */
fun formatearValor(importe: Double): String = if (importe > 0 && importe < 0.005) "< 0,01 €" else formatearEuros(importe)

/**
 * Cantidad para listas (Mis activos): sin la cola de decimales que deja el cálculo. Hasta 2 decimales desde 1.000,
 * 4 desde 1 y 8 por debajo: «969,0056 XRP», «0,01234567 BTC». El detalle sigue enseñando la cantidad exacta.
 */
fun formatearCantidad(cantidad: Double): String {
    if (!cantidad.isFinite()) return formatearUnidades(cantidad)
    val decimales = when {
        kotlin.math.abs(cantidad) >= 1_000 -> 2
        kotlin.math.abs(cantidad) >= 1 -> 4
        else -> 8
    }
    return formatearUnidades(cantidad.decimal().redondear(decimales).doble())
}

/** Número con [decimales] fijos, en español: 1234.5, 2 → «1.234,50» (sin [miles], «1234,50»). */
expect fun formatearNumero(valor: Double, decimales: Int, miles: Boolean = true): String

/** Instante actual en milisegundos desde 1970 (reloj del sistema). */
expect fun ahoraMs(): Long

/** Fecha u hora con un patrón de fecha estándar ("HH:mm", "d MMM yyyy"…) en español y en la zona del teléfono. */
expect fun formatearFechaPatron(instante: Long, patron: String): String

/** Fecha y hora de los últimos precios guardados del mercado. */
fun fechaMercado(fecha: Long): String = formatearFechaPatron(fecha, "dd/MM/yyyy HH:mm")

fun buscarCripto(nombreGuardado: String): com.josemanuel.monera.data.Criptomoneda? =
    com.josemanuel.monera.data.Criptomoneda.desdeNombreGuardado(nombreGuardado)

/** Diferencia de la hora del teléfono con UTC en [instante], en milisegundos (cambia con el horario de verano). */
expect fun desfaseHorarioMs(instante: Long): Long

private const val DIA_MS = 86_400_000L

/** Número de día (desde el 1/1/1970) del día local de [instante]. */
fun diaLocal(instante: Long): Long = (instante + desfaseHorarioMs(instante)).floorDiv(DIA_MS)

/** Instante local del día [dia] (contado como en [diaLocal]) a [msDelDia] de su medianoche: 0 es la medianoche. */
fun instanteLocal(dia: Long, msDelDia: Long = 0): Long {
    val utc = dia * DIA_MS + msDelDia
    // El desfase de esa hora local se aproxima con el del instante UTC y se corrige una vez
    val aprox = utc - desfaseHorarioMs(utc)
    return utc - desfaseHorarioMs(aprox)
}

private fun medianocheLocal(dia: Long): Long = instanteLocal(dia)

/** true si [fecha] cae en el día de hoy del teléfono. */
fun esHoy(fecha: Long, ahora: Long = ahoraMs()): Boolean = diaLocal(fecha) == diaLocal(ahora)

/** Último milisegundo del día local de [instante]. */
fun finDelDia(instante: Long): Long = medianocheLocal(diaLocal(instante) + 1) - 1

/**
 * El calendario devuelve la medianoche UTC del día elegido. Se pasa a la medianoche local de ese día;
 * si es hoy se devuelve null para guardar la hora actual, como hacía el formulario original.
 */
fun fechaLocalDesdeCalendario(utc: Long, ahora: Long = ahoraMs()): Long? {
    val dia = utc.floorDiv(DIA_MS)
    return if (dia == diaLocal(ahora)) null else medianocheLocal(dia)
}

/** Fecha de una operación: «21/12/2026». */
fun formatearFecha(fecha: Long): String = formatearFechaPatron(fecha, "dd/MM/yyyy")

/** «-1234.5» → «-1.234,5»: miles con punto y decimales con coma, sin tocar las cifras. */
internal fun agruparUnidades(plano: String): String {
    val negativo = plano.startsWith("-")
    val sinSigno = plano.removePrefix("-")
    val entera = sinSigno.substringBefore('.')
    val decimales = sinSigno.substringAfter('.', "").trimEnd('0')
    val miles = entera.reversed().chunked(3).joinToString(".").reversed()
    val numero = if (decimales.isEmpty()) miles else "$miles,$decimales"
    return if (negativo && numero.any { it in '1'..'9' }) "-$numero" else numero
}

/** Letras con tilde, diéresis o virgulilla y su letra base (lo que hacía Normalizer NFD en Android). */
private val SIN_TILDE: Map<Char, Char> = buildMap {
    "áàäâãå".forEach { put(it, 'a') }
    "éèëê".forEach { put(it, 'e') }
    "íìïî".forEach { put(it, 'i') }
    "óòöôõ".forEach { put(it, 'o') }
    "úùüû".forEach { put(it, 'u') }
    put('ñ', 'n'); put('ç', 'c'); put('ý', 'y'); put('ÿ', 'y')
}

/** En minúsculas y sin tildes, para comparar lo que se escribe al buscar. */
fun String.sinTildes(): String = lowercase().map { SIN_TILDE[it] ?: it }.joinToString("")
