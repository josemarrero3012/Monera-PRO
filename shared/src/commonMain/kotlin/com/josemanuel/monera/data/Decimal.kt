package com.josemanuel.monera.data

/**
 * Número decimal exacto para los cálculos de dinero, igual en Android y en iOS.
 * En Android es java.math.BigDecimal (el mismo de siempre); en iOS, NSDecimalNumber.
 * La frontera con la interfaz y con Firestore sigue siendo Double: se convierte al entrar y al salir.
 */
expect class Decimal : Comparable<Decimal>

expect val DECIMAL_CERO: Decimal

/** Convierte por el texto del número (0.1 es 0.1, no 0.1000000000000000055…). */
expect fun Double.decimal(): Decimal
expect fun Long.decimal(): Decimal

expect operator fun Decimal.plus(otro: Decimal): Decimal
expect operator fun Decimal.minus(otro: Decimal): Decimal
expect operator fun Decimal.times(otro: Decimal): Decimal

/** División con 34 cifras significativas y redondeo al par (lo mismo que MathContext.DECIMAL128). */
expect fun Decimal.entre(divisor: Decimal): Decimal

/** División con [decimales] cifras tras la coma y redondeo al par. */
expect fun Decimal.entre(divisor: Decimal, decimales: Int): Decimal

/** -1, 0 o 1 según el signo. */
expect fun Decimal.signo(): Int

expect fun Decimal.doble(): Double

fun menor(a: Decimal, b: Decimal): Decimal = if (a <= b) a else b

inline fun <T> Iterable<T>.sumaDecimal(valor: (T) -> Double): Double =
    fold(DECIMAL_CERO) { total, elemento -> total + valor(elemento).decimal() }.doble()

/** Redondea a [decimales] cifras tras la coma, al par (HALF_EVEN). */
expect fun Decimal.redondear(decimales: Int): Decimal

/** El número sin exponente ni ceros sobrantes, con punto decimal: «0.00001», «1500». */
expect fun Decimal.textoPlano(): String

/** Lee un número escrito con punto decimal («1299.60», «0.00001»); null si no lo es. */
expect fun decimalDeTexto(texto: String): Decimal?

/** Redondea a [decimales] cifras tras la coma, con el medio hacia arriba (HALF_UP). */
expect fun Decimal.redondearArriba(decimales: Int): Decimal

/** Redondea a [cifras] cifras significativas (HALF_UP), sin ceros sobrantes: 0.000123456789 → 0.00012345679 con 8. */
expect fun Decimal.cifrasSignificativas(cifras: Int): Decimal

expect fun Decimal.absoluto(): Decimal

/** Cifras tras la coma sin contar los ceros del final: 60000 → 0 (o menos), 1299.60 → 1, 0.0005 → 4. */
expect fun Decimal.decimalesUsados(): Int

/** El número exacto con punto decimal y sin exponente, conservando su escala en Android: «1299.60». */
expect fun Decimal.textoExacto(): String
