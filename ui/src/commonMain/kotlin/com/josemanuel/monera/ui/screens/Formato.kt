package com.josemanuel.monera.ui.screens

/** Importe en euros con formato español y redondeo bancario: 1234.5 → «1.234,50 €». */
expect fun formatearEuros(importe: Double): String

/** Unidades de una cripto con todos sus decimales significativos: 0.00242515 → «0,00242515». */
expect fun formatearUnidades(cantidad: Double): String

/** Número con [decimales] fijos, en español: 1234.5, 2 → «1.234,50» (sin [miles], «1234,50»). */
expect fun formatearNumero(valor: Double, decimales: Int, miles: Boolean = true): String

/** Instante actual en milisegundos desde 1970 (reloj del sistema). */
expect fun ahoraMs(): Long

/** Fecha u hora con un patrón de fecha estándar ("HH:mm", "d MMM yyyy"…) en español y en la zona del teléfono. */
expect fun formatearFechaPatron(instante: Long, patron: String): String

/** Fecha y hora de los últimos precios guardados del mercado. */
fun fechaMercado(fecha: Long): String = formatearFechaPatron(fecha, "dd/MM/yyyy HH:mm")

fun buscarCripto(nombreGuardado: String): com.josemanuel.monera.data.Criptomoneda? =
    com.josemanuel.monera.data.Criptomoneda.desdeNombreGuardado(nombreGuardado)
