package com.josemanuel.monera.data.earn

/** Rao que tiene un TAO. */
private const val RAO_POR_TAO = 1_000_000_000.0

/**
 * Precio de un alpha en TAO a partir de lo que devuelve el nodo de Bittensor (swap_currentAlphaPrice), que siempre
 * viene en rao por alpha. Antes la app solo dividía por encima de 1.000, así que un alpha de menos de 0,000001 TAO
 * salía a cientos de TAO; ahora se divide siempre, igual que el servidor (proveedores.alpha_en_tao). C11.
 * null si no hay valor o no es un precio válido (cero, negativo o no finito).
 */
fun alphaEnTaoDesdeRao(rao: Double?): Double? {
    if (rao == null || !rao.isFinite() || rao <= 0) return null
    return rao / RAO_POR_TAO
}
