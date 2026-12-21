package com.josemanuel.monera.data

import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSDecimalNumberHandler
import platform.Foundation.NSRoundingMode

/** NSDecimalNumber guarda 38 cifras significativas: alcanza de sobra para las 34 del lado de Android. */
actual class Decimal internal constructor(internal val numero: NSDecimalNumber) : Comparable<Decimal> {
    override fun compareTo(other: Decimal): Int = numero.compare(other.numero).toInt()
    override fun equals(other: Any?): Boolean = other is Decimal && compareTo(other) == 0
    override fun hashCode(): Int = doble().hashCode()
    override fun toString(): String = numero.stringValue
}

private const val SIN_ESCALA: Short = 32767 // NSDecimalNoScale

private fun reglas(decimales: Short) = NSDecimalNumberHandler(
    roundingMode = NSRoundingMode.NSRoundBankers,
    scale = decimales,
    raiseOnExactness = false,
    raiseOnOverflow = true,
    raiseOnUnderflow = false,
    raiseOnDivideByZero = true
)

private val exacto = reglas(SIN_ESCALA)

actual val DECIMAL_CERO: Decimal = Decimal(NSDecimalNumber.zero)

actual fun Double.decimal(): Decimal {
    require(isFinite()) { "No es un número: $this" }
    return Decimal(NSDecimalNumber(string = toString(), locale = null))
}

actual fun Long.decimal(): Decimal = Decimal(NSDecimalNumber(longLong = this))

actual operator fun Decimal.plus(otro: Decimal): Decimal =
    Decimal(numero.decimalNumberByAdding(otro.numero, withBehavior = exacto))

actual operator fun Decimal.minus(otro: Decimal): Decimal =
    Decimal(numero.decimalNumberBySubtracting(otro.numero, withBehavior = exacto))

actual operator fun Decimal.times(otro: Decimal): Decimal =
    Decimal(numero.decimalNumberByMultiplyingBy(otro.numero, withBehavior = exacto))

actual fun Decimal.entre(divisor: Decimal): Decimal =
    Decimal(numero.decimalNumberByDividingBy(divisor.numero, withBehavior = exacto))

actual fun Decimal.entre(divisor: Decimal, decimales: Int): Decimal =
    Decimal(numero.decimalNumberByDividingBy(divisor.numero, withBehavior = reglas(decimales.toShort())))

actual fun Decimal.signo(): Int = compareTo(DECIMAL_CERO).coerceIn(-1, 1)

actual fun Decimal.doble(): Double = numero.stringValue.toDouble()

actual fun Decimal.redondear(decimales: Int): Decimal =
    Decimal(numero.decimalNumberByRoundingAccordingToBehavior(reglas(decimales.toShort())))

// stringValue ya sale sin exponente ni ceros a la derecha
actual fun Decimal.textoPlano(): String = numero.stringValue
