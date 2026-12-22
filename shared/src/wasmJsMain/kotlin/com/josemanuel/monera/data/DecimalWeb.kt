@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.data

/**
 * Decimal exacto en el navegador: un entero sin límite de cifras (el BigInt de JavaScript) y cuántas de sus
 * cifras van tras la coma, igual que BigDecimal en Android. «12.50» es entero = 1250, escala = 2.
 */
actual class Decimal internal constructor(internal val entero: JsBigInt, internal val escala: Int) : Comparable<Decimal> {
    override fun compareTo(other: Decimal): Int {
        val comun = maxOf(escala, other.escala)
        return comparar(aEscala(comun), other.aEscala(comun))
    }
    override fun equals(other: Any?): Boolean = other is Decimal && compareTo(other) == 0
    override fun hashCode(): Int = doble().hashCode()
    override fun toString(): String = textoPlano()

    /** El entero que le corresponde con una escala igual o mayor que la suya. */
    internal fun aEscala(nueva: Int): JsBigInt = if (nueva == escala) entero else multiplicar(entero, potencia10(nueva - escala))
}

private fun sumar(a: JsBigInt, b: JsBigInt): JsBigInt = js("a + b")
private fun restar(a: JsBigInt, b: JsBigInt): JsBigInt = js("a - b")
private fun multiplicar(a: JsBigInt, b: JsBigInt): JsBigInt = js("a * b")
private fun cociente(a: JsBigInt, b: JsBigInt): JsBigInt = js("a / b")
private fun resto(a: JsBigInt, b: JsBigInt): JsBigInt = js("a % b")
private fun negar(a: JsBigInt): JsBigInt = js("-a")
private fun comparar(a: JsBigInt, b: JsBigInt): Int = js("a < b ? -1 : (a > b ? 1 : 0)")
private fun signoDe(a: JsBigInt): Int = js("a < 0n ? -1 : (a > 0n ? 1 : 0)")
private fun esImpar(a: JsBigInt): Boolean = js("a % 2n !== 0n")
private fun potencia10(n: Int): JsBigInt = js("10n ** BigInt(n)")
private fun enteroDeTexto(texto: String): JsBigInt = js("BigInt(texto)")
private fun textoDe(a: JsBigInt): String = js("a.toString()")
private fun numeroDeTexto(texto: String): Double = js("Number(texto)")
private fun textoDeNumero(numero: Double): String = js("String(numero)")

private val CERO = enteroDeTexto("0")
private val UNO = enteroDeTexto("1")

/** División entera redondeando el resto: al par, o el medio alejándose del cero ([arriba]). */
private fun dividir(numerador: JsBigInt, divisor: JsBigInt, arriba: Boolean): JsBigInt {
    if (signoDe(divisor) == 0) throw ArithmeticException("División entre cero")
    val q = cociente(numerador, divisor)
    val r = resto(numerador, divisor)
    if (signoDe(r) == 0) return q
    val doble = absoluto(sumar(r, r))
    val mitad = comparar(doble, absoluto(divisor))
    val sube = mitad > 0 || (mitad == 0 && (arriba || esImpar(q)))
    if (!sube) return q
    return if (signoDe(numerador) == signoDe(divisor)) sumar(q, UNO) else restar(q, UNO)
}

private fun absoluto(a: JsBigInt): JsBigInt = if (signoDe(a) < 0) negar(a) else a

private fun cifras(a: JsBigInt): Int = textoDe(absoluto(a)).length

private fun Decimal.conEscala(decimales: Int, arriba: Boolean): Decimal =
    if (decimales >= escala) Decimal(aEscala(decimales), decimales)
    else Decimal(dividir(entero, potencia10(escala - decimales), arriba), decimales)

/** Sin ceros a la derecha: 1500 pasa a 15 con escala -2, como stripTrailingZeros(). */
private fun Decimal.sinCeros(): Decimal {
    val texto = textoDe(entero)
    if (texto == "0") return DECIMAL_CERO
    val ceros = texto.length - texto.trimEnd('0').length
    return if (ceros == 0) this else Decimal(enteroDeTexto(texto.dropLast(ceros)), escala - ceros)
}

actual val DECIMAL_CERO: Decimal = Decimal(CERO, 0)

actual fun Double.decimal(): Decimal {
    require(isFinite()) { "No es un número: $this" }
    return requireNotNull(decimalDeTexto(textoDeNumero(this)))
}

actual fun Long.decimal(): Decimal = Decimal(enteroDeTexto(toString()), 0)

actual operator fun Decimal.plus(otro: Decimal): Decimal {
    val comun = maxOf(escala, otro.escala)
    return Decimal(sumar(aEscala(comun), otro.aEscala(comun)), comun)
}

actual operator fun Decimal.minus(otro: Decimal): Decimal {
    val comun = maxOf(escala, otro.escala)
    return Decimal(restar(aEscala(comun), otro.aEscala(comun)), comun)
}

actual operator fun Decimal.times(otro: Decimal): Decimal = Decimal(multiplicar(entero, otro.entero), escala + otro.escala)

private const val CIFRAS_DIVISION = 34

actual fun Decimal.entre(divisor: Decimal): Decimal {
    if (signoDe(divisor.entero) == 0) throw ArithmeticException("División entre cero")
    if (signo() == 0) return DECIMAL_CERO
    // Tantos decimales como para que el cociente tenga 34 cifras; puede salir con una más o una menos
    val tamano = cifras(entero) - escala - (cifras(divisor.entero) - divisor.escala)
    var decimales = CIFRAS_DIVISION - tamano
    // Si el primer cociente se queda en 35 cifras se rehace desde el principio, para no redondear dos veces
    var resultado = entre(divisor, decimales)
    if (cifras(resultado.entero) > CIFRAS_DIVISION) resultado = entre(divisor, --decimales)
    return resultado.sinCeros()
}

actual fun Decimal.entre(divisor: Decimal, decimales: Int): Decimal {
    val mover = decimales - escala + divisor.escala
    val arriba = if (mover > 0) multiplicar(entero, potencia10(mover)) else entero
    val abajo = if (mover < 0) multiplicar(divisor.entero, potencia10(-mover)) else divisor.entero
    return Decimal(dividir(arriba, abajo, arriba = false), decimales)
}

actual fun Decimal.signo(): Int = signoDe(entero)

actual fun Decimal.doble(): Double = numeroDeTexto("${textoDe(entero)}e${-escala}")

actual fun Decimal.redondear(decimales: Int): Decimal = conEscala(decimales, arriba = false)

actual fun Decimal.textoPlano(): String = sinCeros().textoExacto()

private val NUMERO = Regex("^([+-]?)(\\d*)\\.?(\\d*)(?:[eE]([+-]?\\d+))?$")

actual fun decimalDeTexto(texto: String): Decimal? {
    val (signo, entera, decimales, exponente) = NUMERO.find(texto.trim())?.destructured ?: return null
    if (entera.isEmpty() && decimales.isEmpty()) return null
    val e = if (exponente.isEmpty()) 0 else exponente.toIntOrNull() ?: return null
    val entero = enteroDeTexto(entera + decimales)
    return Decimal(if (signo == "-") negar(entero) else entero, decimales.length - e)
}

actual fun Decimal.redondearArriba(decimales: Int): Decimal = conEscala(decimales, arriba = true)

actual fun Decimal.cifrasSignificativas(cifras: Int): Decimal {
    if (signo() == 0) return DECIMAL_CERO
    val sobran = cifras(entero) - cifras
    return (if (sobran > 0) conEscala(escala - sobran, arriba = true) else this).sinCeros()
}

actual fun Decimal.absoluto(): Decimal = if (signo() < 0) Decimal(negar(entero), escala) else this

actual fun Decimal.decimalesUsados(): Int = sinCeros().escala

actual fun Decimal.textoExacto(): String {
    val negativo = signo() < 0
    val texto = textoDe(absoluto(entero))
    val plano = when {
        texto == "0" && escala <= 0 -> "0"
        escala <= 0 -> texto + "0".repeat(-escala)
        else -> texto.padStart(escala + 1, '0').let { "${it.dropLast(escala)}.${it.takeLast(escala)}" }
    }
    return if (negativo) "-$plano" else plano
}
