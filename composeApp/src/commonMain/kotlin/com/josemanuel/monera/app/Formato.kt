package com.josemanuel.monera.app

import kotlin.math.abs
import kotlin.math.roundToLong

/** 1234.5 → «1.234,50 €», como en la app de Android (formato español, sin depender de Java). */
fun formatearEuros(valor: Double): String {
    val centimos = (abs(valor) * 100).roundToLong()
    val enteros = (centimos / 100).toString().reversed().chunked(3).joinToString(".").reversed()
    val decimales = (centimos % 100).toString().padStart(2, '0')
    return (if (valor < 0 && centimos > 0) "-" else "") + "$enteros,$decimales €"
}

/** Unidades con hasta 8 decimales y coma decimal: 0.00242515 → «0,00242515». */
fun formatearUnidades(valor: Double): String {
    val escalado = (abs(valor) * 100_000_000).roundToLong()
    val enteros = (escalado / 100_000_000).toString().reversed().chunked(3).joinToString(".").reversed()
    val decimales = (escalado % 100_000_000).toString().padStart(8, '0').trimEnd('0')
    return (if (valor < 0) "-" else "") + enteros + if (decimales.isEmpty()) "" else ",$decimales"
}
