package com.josemanuel.monera.data

/**
 * Lectura de números escritos por el usuario, en notación española o con punto decimal.
 * «2.000,5» → 2000,5 · «0.25» → 0,25 · «1.500» → 1500 (un punto con tres cifras detrás se lee como miles).
 * Ese último caso es ambiguo: [esAmbiguo] lo detecta para enseñar cómo se ha leído antes de guardar (B2).
 */
object EntradaDecimal {
    private val MILES = Regex("""^\d{1,3}(\.\d{3})+$""")
    private val DECIMAL = Regex("""^(\d+\.?\d*|\.\d+)$""")

    fun leer(texto: String): Double? {
        val limpio = texto.trim().replace(" ", "")
        if (limpio.isEmpty()) return null
        val normalizado = when {
            limpio.contains(',') -> limpio.replace(".", "").replace(',', '.')
            limpio.startsWith("0.") -> limpio
            limpio.count { it == '.' } > 1 || MILES.matches(limpio) -> limpio.replace(".", "")
            else -> limpio
        }
        if (!DECIMAL.matches(normalizado)) return null
        // Por Decimal y no con toDoubleOrNull(): en la web esa función se equivoca a veces en la última cifra
        return decimalDeTexto(normalizado)?.doble()?.takeIf { it.isFinite() && it >= 0.0 }
    }

    /** true si el texto podría ser un decimal con punto y se ha leído como miles («1.234»). */
    fun esAmbiguo(texto: String): Boolean {
        val limpio = texto.trim().replace(" ", "")
        return !limpio.contains(',') && !limpio.startsWith("0.") && limpio.count { it == '.' } == 1 && MILES.matches(limpio)
    }
}
