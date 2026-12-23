package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AccesoTest {
    private val buena = "caballo-lampara-7"

    @Test
    fun una_contrasena_larga_y_repetida_vale() = assertNull(errorRegistro(" ana@ejemplo.com ", buena, buena))

    @Test
    fun once_caracteres_no_bastan_y_doce_si() {
        assertEquals("La contraseña debe tener al menos 12 caracteres", errorRegistro("ana@ejemplo.com", "abcdefghijk", "abcdefghijk"))
        assertNull(errorRegistro("ana@ejemplo.com", "abcdefghijkl", "abcdefghijkl"))
    }

    @Test
    fun se_rechazan_las_mas_faciles_las_distintas_y_el_correo_mal_escrito() {
        assertNotNull(errorRegistro("ana@ejemplo.com", "aaaaaaaaaaaaaa", "aaaaaaaaaaaaaa"))
        assertNotNull(errorRegistro("ana@ejemplo.com", "Ana@ejemplo.com", "Ana@ejemplo.com"))
        assertEquals("Las contraseñas no coinciden", errorRegistro("ana@ejemplo.com", buena, buena + "x"))
        assertEquals("El correo no es válido", errorRegistro("ana@ejemplo", buena, buena))
    }

    @Test
    fun el_cambio_de_correo_pide_otro_correo_y_la_contrasena() {
        assertEquals("Ese ya es tu correo", errorCambioCorreo("ana@ejemplo.com", "ANA@ejemplo.com ", buena))
        assertEquals("Escribe tu contraseña actual", errorCambioCorreo("ana@ejemplo.com", "eva@ejemplo.com", ""))
        assertNull(errorCambioCorreo("ana@ejemplo.com", "eva@ejemplo.com", buena))
        // Con Google no hay contraseña que escribir
        assertNull(errorCambioCorreo("ana@ejemplo.com", "eva@ejemplo.com", null))
    }
}
