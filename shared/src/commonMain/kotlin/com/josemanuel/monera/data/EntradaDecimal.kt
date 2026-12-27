package com.josemanuel.monera.data

/**
 * Lectura de números escritos por el usuario, con coma o con punto decimal.
 * «2.000,5» y «2,000.5» → 2000,5 · «0.25» → 0,25 · «1,234,567» → 1234567.
 * Si están los dos signos, el último es el decimal. Con uno solo y tres cifras detrás («1.500», «70,000») no se puede
 * saber: se lee a la española (1500 y 70) y [lecturas] da las dos posibilidades para que elija quien lo escribió (B2).
 */
object EntradaDecimal {
    private val DECIMAL = Regex("""^(\d+\.?\d*|\.\d+)$""")
    private val UN_GRUPO = Regex("""^[1-9]\d{0,2}[.,]\d{3}$""")

    fun leer(texto: String): Double? {
        val limpio = texto.trim().filterNot { it == ' ' || it == '\u00A0' || it == '\u202F' }
        if (limpio.isEmpty()) return null
        val coma = limpio.lastIndexOf(',')
        val punto = limpio.lastIndexOf('.')
        val normalizado = when {
            coma >= 0 && punto >= 0 -> {
                val decimal = maxOf(coma, punto)
                val miles = if (coma > punto) '.' else ','
                val entera = sinMiles(limpio.substring(0, decimal), miles) ?: return null
                "$entera.${limpio.substring(decimal + 1)}"
            }
            limpio.count { it == ',' } > 1 -> sinMiles(limpio, ',') ?: return null
            limpio.count { it == '.' } > 1 -> sinMiles(limpio, '.') ?: return null
            UN_GRUPO.matches(limpio) && punto >= 0 -> limpio.replace(".", "")
            else -> limpio.replace(',', '.')
        }
        if (!DECIMAL.matches(normalizado)) return null
        // Por Decimal y no con toDoubleOrNull(): en la web esa función se equivoca a veces en la última cifra
        return decimalDeTexto(normalizado)?.doble()?.takeIf { it.isFinite() && it >= 0.0 }
    }

    /** Quita los separadores de miles si están bien puestos («12.345.678»); si no, null: no se adivina. */
    private fun sinMiles(texto: String, separador: Char): String? {
        val grupos = texto.split(separador)
        val bienPuestos = grupos.first().length in 1..3 && grupos.drop(1).all { it.length == 3 }
        return if (bienPuestos && grupos.all { g -> g.all { it.isDigit() } }) grupos.joinToString("") else null
    }

    /** true si el texto se puede leer como miles o como decimales («1.234», «70,000»). */
    fun esAmbiguo(texto: String): Boolean = UN_GRUPO.matches(texto.trim())

    /** Las dos lecturas de un texto ambiguo, de menor a mayor: «70,000» → 70 y 70000. null si no es ambiguo. */
    fun lecturas(texto: String): Pair<Double, Double>? {
        val limpio = texto.trim()
        if (!esAmbiguo(limpio)) return null
        val decimales = decimalDeTexto(limpio.replace(',', '.'))?.doble() ?: return null
        val miles = decimalDeTexto(limpio.filter { it.isDigit() })?.doble() ?: return null
        return decimales to miles
    }

    /** [valor] escrito de forma que solo se pueda leer de una manera: 70 → «70», 1,234 → «1,2340». */
    fun sinDuda(valor: Double): String {
        val texto = valor.decimal().textoPlano().replace('.', ',')
        return if (esAmbiguo(texto)) texto + "0" else texto
    }
}
