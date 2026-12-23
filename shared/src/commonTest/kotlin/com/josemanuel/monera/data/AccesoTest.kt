package com.josemanuel.monera.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AccesoTest {
    private val buena = "caballo-luna-7"

    @Test
    fun una_contrasena_larga_y_repetida_vale() = assertNull(errorRegistro(" ana@ejemplo.com ", buena, buena))

    @Test
    fun valen_de_seis_a_veinticuatro_caracteres() {
        fun error(largo: Int) = "abcdefghijklmnopqrstuvwxyz".take(largo).let { errorRegistro("ana@ejemplo.com", it, it) }
        assertEquals("La contraseña debe ser de 6 a 24 caracteres", error(5))
        assertNull(error(6))
        assertNull(error(24))
        assertEquals("La contraseña debe ser de 6 a 24 caracteres", error(25))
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
