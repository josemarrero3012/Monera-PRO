@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.Decimal
import com.josemanuel.monera.data.absoluto
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.redondear
import com.josemanuel.monera.data.redondearArriba
import com.josemanuel.monera.data.signo
import com.josemanuel.monera.data.textoExacto
import com.josemanuel.monera.data.textoPlano

/** «1234.50» → «1.234,50»: se escribe a mano porque el español del navegador no separa los miles de 4 cifras. */
private fun espanol(valor: Decimal, miles: Boolean): String {
    val plano = valor.absoluto().textoExacto()
    val entera = plano.substringBefore('.')
    val decimales = plano.substringAfter('.', "")
    val agrupada = if (miles) entera.reversed().chunked(3).joinToString(".").reversed() else entera
    return (if (valor.signo() < 0) "-" else "") + agrupada + (if (decimales.isEmpty()) "" else ",$decimales")
}

actual fun formatearEuros(importe: Double): String =
    if (importe.isFinite()) espanol(importe.decimal().redondear(2), miles = true) + " €" else "$importe €"

internal actual fun formatearUnidadesExactas(cantidad: Double): String =
    if (cantidad.isFinite()) agruparUnidades(cantidad.decimal().redondear(18).textoPlano()) else cantidad.toString()

actual fun formatearNumero(valor: Double, decimales: Int, miles: Boolean): String =
    if (valor.isFinite()) espanol(valor.decimal().redondearArriba(decimales), miles) else valor.toString()

private fun ahoraJs(): Double = js("Date.now()")
private fun desfaseMinutos(instante: Double): Int = js("-new Date(instante).getTimezoneOffset()")
private fun anio(instante: Double): Int = js("new Date(instante).getFullYear()")
private fun mes(instante: Double): Int = js("new Date(instante).getMonth()")
private fun dia(instante: Double): Int = js("new Date(instante).getDate()")
private fun hora(instante: Double): Int = js("new Date(instante).getHours()")
private fun minuto(instante: Double): Int = js("new Date(instante).getMinutes()")

actual fun ahoraMs(): Long = ahoraJs().toLong()

private val MESES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

private fun abreviado(mes: String): String = if (mes == "septiembre") "sept" else mes.take(3)

private val CAMPO = Regex("d+|M+|y+|H+|m+")

/** Solo los campos que usa la app (día, mes, año, hora y minuto); lo demás del patrón se deja como está. */
actual fun formatearFechaPatron(instante: Long, patron: String): String {
    val t = instante.toDouble()
    return CAMPO.replace(patron) { campo ->
        val largo = campo.value.length
        when (campo.value[0]) {
            'd' -> dia(t).toString().padStart(largo, '0')
            'M' -> when {
                largo >= 4 -> MESES[mes(t)]
                largo == 3 -> abreviado(MESES[mes(t)])
                else -> (mes(t) + 1).toString().padStart(largo, '0')
            }
            'y' -> if (largo == 2) (anio(t) % 100).toString().padStart(2, '0') else anio(t).toString().padStart(largo, '0')
            'H' -> hora(t).toString().padStart(largo, '0')
            else -> minuto(t).toString().padStart(largo, '0')
        }
    }
}

actual fun desfaseHorarioMs(instante: Long): Long = desfaseMinutos(instante.toDouble()) * 60_000L
