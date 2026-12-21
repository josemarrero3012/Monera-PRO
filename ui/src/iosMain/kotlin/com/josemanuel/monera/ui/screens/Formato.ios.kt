package com.josemanuel.monera.ui.screens

import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSLocale
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSNumberFormatterRoundHalfEven
import platform.Foundation.NSNumberFormatterRoundHalfUp

/** Formateador español con separador de miles siempre (también en números de 4 cifras, como Java). */
private fun formateador(minDecimales: Int, maxDecimales: Int, redondeoBancario: Boolean, miles: Boolean = true) = NSNumberFormatter().apply {
    locale = NSLocale(localeIdentifier = "es_ES")
    numberStyle = NSNumberFormatterDecimalStyle
    usesGroupingSeparator = miles
    groupingSeparator = "."
    decimalSeparator = ","
    groupingSize = 3u
    minimumFractionDigits = minDecimales.toULong()
    maximumFractionDigits = maxDecimales.toULong()
    roundingMode = if (redondeoBancario) NSNumberFormatterRoundHalfEven else NSNumberFormatterRoundHalfUp
}

/** El valor tal como lo escribiría Kotlin («0.1», no 0.1000000000000000055…), igual que BigDecimal.valueOf. */
private fun decimal(valor: Double) = NSDecimalNumber(string = valor.toString())

private val euros = formateador(2, 2, redondeoBancario = true)
private val unidades = formateador(0, 18, redondeoBancario = true)

actual fun formatearEuros(importe: Double): String =
    (euros.stringFromNumber(decimal(importe)) ?: importe.toString()) + " €"

actual fun formatearUnidades(cantidad: Double): String =
    unidades.stringFromNumber(decimal(cantidad)) ?: cantidad.toString()

actual fun formatearNumero(valor: Double, decimales: Int, miles: Boolean): String =
    formateador(decimales, decimales, redondeoBancario = false, miles = miles).stringFromNumber(decimal(valor)) ?: valor.toString()
