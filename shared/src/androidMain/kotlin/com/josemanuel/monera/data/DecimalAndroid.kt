package com.josemanuel.monera.data

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

actual typealias Decimal = BigDecimal

actual val DECIMAL_CERO: Decimal = BigDecimal.ZERO

actual fun Double.decimal(): Decimal = BigDecimal.valueOf(this)
actual fun Long.decimal(): Decimal = BigDecimal.valueOf(this)

actual operator fun Decimal.plus(otro: Decimal): Decimal = add(otro)
actual operator fun Decimal.minus(otro: Decimal): Decimal = subtract(otro)
actual operator fun Decimal.times(otro: Decimal): Decimal = multiply(otro)

actual fun Decimal.entre(divisor: Decimal): Decimal = divide(divisor, MathContext.DECIMAL128)
actual fun Decimal.entre(divisor: Decimal, decimales: Int): Decimal = divide(divisor, decimales, RoundingMode.HALF_EVEN)

actual fun Decimal.signo(): Int = signum()
actual fun Decimal.doble(): Double = toDouble()

actual fun Decimal.redondear(decimales: Int): Decimal = setScale(decimales, RoundingMode.HALF_EVEN)

actual fun Decimal.textoPlano(): String = stripTrailingZeros().toPlainString()

actual fun decimalDeTexto(texto: String): Decimal? = texto.toBigDecimalOrNull()

actual fun Decimal.redondearArriba(decimales: Int): Decimal = setScale(decimales, RoundingMode.HALF_UP)

actual fun Decimal.cifrasSignificativas(cifras: Int): Decimal =
    round(MathContext(cifras, RoundingMode.HALF_UP)).stripTrailingZeros()

actual fun Decimal.absoluto(): Decimal = abs()

actual fun Decimal.decimalesUsados(): Int = stripTrailingZeros().scale()

actual fun Decimal.textoExacto(): String = toPlainString()
