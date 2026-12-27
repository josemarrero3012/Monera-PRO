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

    private data class Foto(val datos: List<String>, val deCache: Boolean)

    /** Como Firestore con caché en disco: sin los metadatos no avisa de que el servidor confirma lo mismo. */
    private fun almacen(vararg fotos: Foto) = { conMetadatos: Boolean ->
        flow {
            var anterior: Foto? = null
            fotos.forEach {
                if (conMetadatos || it.datos != anterior?.datos) emit(it)
                anterior = it
            }
        }
    }

    private fun leer(vararg fotos: Foto) =
        confirmada(almacen(*fotos), sirve = { !it.deCache || it.datos.isNotEmpty() }, leer = { it.datos })

    @Test
    fun una_cache_vacia_termina_de_cargar_cuando_el_servidor_la_confirma() = runTest {
        assertEquals(listOf(emptyList()), leer(Foto(emptyList(), true), Foto(emptyList(), false)).toList())
        assertEquals(emptyList(), leer(Foto(emptyList(), true)).toList())
    }

    @Test
    fun los_mismos_datos_no_se_repiten() = runTest {
        assertEquals(listOf(listOf("btc")), leer(Foto(listOf("btc"), true), Foto(listOf("btc"), false)).toList())
    }
}
