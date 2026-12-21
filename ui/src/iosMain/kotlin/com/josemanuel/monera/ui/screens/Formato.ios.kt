package com.josemanuel.monera.ui.screens

import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSDecimalNumberHandler
import platform.Foundation.NSRoundingMode
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.NSLocale
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSNumberFormatterRoundHalfEven
import platform.Foundation.NSNumberFormatterRoundHalfUp

/**
 * Formato español con separador de miles también en números de 4 cifras, como Java en Android.
 * Con el locale es_ES, iOS no agrupa «1500» (regla de CLDR), así que se parte de en_US_POSIX
 * y se ponen a mano los separadores españoles.
 */
private fun formateador(minDecimales: Int, maxDecimales: Int, redondeoBancario: Boolean, miles: Boolean = true) = NSNumberFormatter().apply {
    locale = NSLocale(localeIdentifier = "en_US_POSIX")
    numberStyle = NSNumberFormatterDecimalStyle
    usesGroupingSeparator = miles
    groupingSeparator = "."
    decimalSeparator = ","
    groupingSize = 3u
    minusSign = "-"
    minimumFractionDigits = minDecimales.toULong()
    maximumFractionDigits = maxDecimales.toULong()
    roundingMode = if (redondeoBancario) NSNumberFormatterRoundHalfEven else NSNumberFormatterRoundHalfUp
}

/** El valor tal como lo escribiría Kotlin («0.1», no 0.1000000000000000055…), igual que BigDecimal.valueOf. */
private fun decimal(valor: Double) = NSDecimalNumber(string = valor.toString())

private val euros = formateador(2, 2, redondeoBancario = true)

actual fun formatearEuros(importe: Double): String =
    (euros.stringFromNumber(decimal(importe)) ?: importe.toString()) + " €"

/**
 * Unidades con todos sus decimales (hasta 18), como DecimalFormat en Android. NSNumberFormatter pasa por Double
 * y se queda en 15 cifras significativas, así que se redondea con NSDecimalNumber y se agrupa a mano.
 */
actual fun formatearUnidades(cantidad: Double): String {
    if (!cantidad.isFinite()) return cantidad.toString()
    val redondeo = NSDecimalNumberHandler(
        roundingMode = NSRoundingMode.NSRoundBankers,
        scale = 18.toShort(),
        raiseOnExactness = false,
        raiseOnOverflow = false,
        raiseOnUnderflow = false,
        raiseOnDivideByZero = false
    )
    val plano = decimal(cantidad).decimalNumberByRoundingAccordingToBehavior(redondeo).stringValue
    return agruparUnidades(plano)
}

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

actual fun formatearNumero(valor: Double, decimales: Int, miles: Boolean): String =
    formateador(decimales, decimales, redondeoBancario = false, miles = miles).stringFromNumber(decimal(valor)) ?: valor.toString()

actual fun ahoraMs(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

actual fun formatearFechaPatron(instante: Long, patron: String): String = NSDateFormatter().apply {
    locale = NSLocale(localeIdentifier = "es_ES")
    dateFormat = patron
}.stringFromDate(NSDate.dateWithTimeIntervalSince1970(instante / 1000.0))

actual fun desfaseHorarioMs(instante: Long): Long =
    NSTimeZone.localTimeZone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(instante / 1000.0)) * 1000L
