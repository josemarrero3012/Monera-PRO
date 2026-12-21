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

actual fun decimalDeTexto(texto: String): Decimal? {
    val limpio = texto.trim()
    // NSDecimalNumber acepta texto a medias («12abc» → 12): se exige un número entero de principio a fin
    if (!Regex("^[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?$").matches(limpio)) return null
    val n = NSDecimalNumber(string = limpio, locale = null)
    return if (n == NSDecimalNumber.notANumber) null else Decimal(n)
}

private fun reglasArriba(decimales: Short) = NSDecimalNumberHandler(
    roundingMode = NSRoundingMode.NSRoundPlain,
    scale = decimales,
    raiseOnExactness = false,
    raiseOnOverflow = true,
    raiseOnUnderflow = false,
    raiseOnDivideByZero = true
)

actual fun Decimal.redondearArriba(decimales: Int): Decimal =
    Decimal(numero.decimalNumberByRoundingAccordingToBehavior(reglasArriba(decimales.toShort())))

actual fun Decimal.cifrasSignificativas(cifras: Int): Decimal {
    if (signo() == 0) return this
    // Posición de la primera cifra: 0.000123 → -4; 1234 → 3
    var exponente = 0
    var a = absoluto()
    val diez = 10L.decimal()
    val uno = 1L.decimal()
    while (a >= diez) { a = a.entre(diez); exponente++ }
    while (a < uno) { a = a * diez; exponente-- }
    return redondearArriba(cifras - 1 - exponente)
}

actual fun Decimal.absoluto(): Decimal = if (signo() < 0) DECIMAL_CERO - this else this

actual fun Decimal.decimalesUsados(): Int {
    val texto = numero.stringValue
    val punto = texto.indexOf('.')
    if (punto >= 0) return texto.length - punto - 1
    // Sin decimales: los ceros del final cuentan en negativo, como stripTrailingZeros().scale()
    return -(texto.trimStart('-').length - texto.trimStart('-').trimEnd('0').length)
}

// NSDecimalNumber no guarda la escala: sale sin ceros a la derecha («1299.6»)
actual fun Decimal.textoExacto(): String = numero.stringValue
