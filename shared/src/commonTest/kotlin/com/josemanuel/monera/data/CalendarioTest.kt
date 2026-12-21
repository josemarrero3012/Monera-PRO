package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** El periodo de 5 años empieza el mismo día y hora 5 años antes (UTC), como GregorianCalendar en Android. */
class CalendarioTest {
    @Test
    fun cinco_anos_antes_mismo_dia_y_hora() {
        assertEquals(1640091900000, restarAnosUtc(1797858300000, 5)) // 21/12/2026 13:05 → 21/12/2021 13:05
    }

    @Test
    fun el_29_de_febrero_pasa_al_28() {
        assertEquals(1551355200000, restarAnosUtc(1709208000000, 5)) // 29/02/2024 → 28/02/2019
    }

    @Test
    fun funciona_antes_de_1970() {
        assertEquals(-89596800000, restarAnosUtc(68256000000, 5)) // 01/03/1972 → 01/03/1967
    }

    @Test
    fun periodo_de_cinco_anos() {
        assertEquals(1640091900000, PeriodoGrafica.CINCO_ANOS.inicio(1797858300000))
    }

    @Test
    fun fechas_iso_utc() {
        assertEquals("2026-12-21", fechaIsoUtc(1797858300000))
        assertEquals(1797858300000 / 86_400_000, diaDesdeIsoUtc("2026-12-21"))
        assertEquals("1967-03-01", fechaIsoUtc(-89596800000))
    }
}
