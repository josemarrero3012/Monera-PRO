package com.josemanuel.monera.ui.screens

/** Importe en euros con formato español y redondeo bancario: 1234.5 → «1.234,50 €». */
expect fun formatearEuros(importe: Double): String

/** Unidades de una cripto con todos sus decimales significativos: 0.00242515 → «0,00242515». */
expect fun formatearUnidades(cantidad: Double): String

/** Número con [decimales] fijos, en español: 1234.5, 2 → «1.234,50» (sin [miles], «1234,50»). */
expect fun formatearNumero(valor: Double, decimales: Int, miles: Boolean = true): String
