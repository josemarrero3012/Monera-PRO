package com.josemanuel.monera.ui.screens

/** Lunes a las 00:00 (hora local) de la semana [semana] (la numeración de semanaDe). */
fun inicioSemana(semana: Long, zona: java.util.TimeZone = java.util.TimeZone.getDefault()): Long {
    val local = semana * 7 * com.josemanuel.monera.data.DIA_MS - 3 * com.josemanuel.monera.data.DIA_MS
    return local - zona.getOffset(local)
}
