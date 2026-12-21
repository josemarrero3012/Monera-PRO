package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.DIA_MS

/** Lunes a las 00:00 (hora local) de la semana [semana] (la numeración de semanaDe). */
fun inicioSemana(semana: Long): Long {
    val local = semana * 7 * DIA_MS - 3 * DIA_MS
    return local - desfaseHorarioMs(local)
}
