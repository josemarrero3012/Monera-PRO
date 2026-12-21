package com.josemanuel.monera.ui.components

import com.josemanuel.monera.ui.screens.formatearNumero

/** Porcentaje con un decimal y signo: «+12,5 %», «−3,0 %» (sin [conSigno], «12,5 %»). */
fun formatearPorcentaje(valor: Double, conSigno: Boolean = true): String {
    val texto = formatearNumero(kotlin.math.abs(valor), 1, miles = false) + " %"
    return if (!conSigno) texto else (if (valor >= 0) "+" else "−") + texto
}
