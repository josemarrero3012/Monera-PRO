package com.josemanuel.monera.ui.screens

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val ES = Locale.forLanguageTag("es-ES")

actual fun formatearEuros(importe: Double): String =
    String.format(ES, "%,.2f €", BigDecimal.valueOf(importe).setScale(2, RoundingMode.HALF_EVEN))

internal actual fun formatearUnidadesExactas(cantidad: Double): String =
    DecimalFormat("#,##0.##################", DecimalFormatSymbols(ES)).format(BigDecimal.valueOf(cantidad))

actual fun formatearNumero(valor: Double, decimales: Int, miles: Boolean): String =
    String.format(ES, if (miles) "%,.${decimales}f" else "%.${decimales}f", valor)

actual fun ahoraMs(): Long = System.currentTimeMillis()

actual fun formatearFechaPatron(instante: Long, patron: String): String =
    java.text.SimpleDateFormat(patron, ES).format(java.util.Date(instante))

actual fun desfaseHorarioMs(instante: Long): Long = java.util.TimeZone.getDefault().getOffset(instante).toLong()
