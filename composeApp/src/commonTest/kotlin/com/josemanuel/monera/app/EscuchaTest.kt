package com.josemanuel.monera.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class EscuchaTest {
    @Test
    fun al_cerrar_sesion_el_rechazo_no_llega_a_la_app_y_queda_el_ultimo_dato() = runTest {
        var dentro = true
        val escucha = flow {
            emit("perfil")
            dentro = false
            throw IllegalStateException("PERMISSION_DENIED")
        }
        assertEquals(listOf("perfil"), escucha.mientras { dentro }.toList())
    }

    @Test
    fun con_la_sesion_abierta_se_vuelve_a_escuchar() = runTest {
        var intentos = 0
        val escucha = flow {
            if (++intentos < 3) throw IllegalStateException("UNAVAILABLE")
            emit(intentos)
        }
        assertEquals(listOf(3), escucha.mientras { true }.toList())
    }
}
