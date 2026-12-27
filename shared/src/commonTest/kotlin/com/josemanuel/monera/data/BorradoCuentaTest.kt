package com.josemanuel.monera.data

import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.Continuation
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BorradoCuentaTest {
    /** La base de mentira contesta en el acto: basta con arrancar la corrutina. */
    private fun sinEsperas(prueba: suspend () -> Unit) {
        var resultado: Result<Unit>? = null
        prueba.startCoroutine(Continuation(EmptyCoroutineContext) { resultado = it })
        resultado!!.getOrThrow()
    }

    private class Base(val documentos: MutableMap<String, Map<String, String>>, val fallaEnLote: Int = -1) : BaseCuenta {
        val lotes = mutableListOf<List<String>>()
        override suspend fun ids(coleccion: String, campo: String?, valor: String?) = documentos
            .filter { (ruta, datos) -> ruta.substringBeforeLast('/') == coleccion && (campo == null || datos[campo] == valor) }
            .map { it.key.substringAfterLast('/') }

        override suspend fun borrar(rutas: List<String>) {
            if (lotes.size == fallaEnLote) error("sin red")
            lotes += rutas
            rutas.forEach(documentos::remove)
        }
    }

    private fun cuentas(operaciones: Int = 2) = mutableMapOf<String, Map<String, String>>().apply {
        for (uid in listOf("ana", "berto")) {
            put("usuarios/$uid", emptyMap())
            put("nombresUsuario/$uid", mapOf("uid" to uid))
            put("contacto/de_$uid", mapOf("uid" to uid))
            for (c in listOf("staking", "alertas", "dispositivos", "privado")) put("usuarios/$uid/$c/1", emptyMap())
            for (c in listOf("estadisticas", "configAmigos", "fotosPerfil")) put("$c/$uid", emptyMap())
            repeat(operaciones) { put("usuarios/$uid/operaciones/$it", emptyMap()) }
        }
        put("usuarios/ana/amigos/berto", emptyMap())
        put("usuarios/berto/amigos/ana", emptyMap())
        put("usuarios/berto/amigos/carla", emptyMap())
        put("solicitudes/ana_carla", mapOf("de" to "ana", "para" to "carla"))
        put("solicitudes/dani_ana", mapOf("de" to "dani", "para" to "ana"))
        put("solicitudes/dani_berto", mapOf("de" to "dani", "para" to "berto"))
    }

    @Test
    fun noQuedaNadaDeLaCuentaYNoSeTocaLoDeLosDemas() = sinEsperas {
        val base = Base(cuentas())
        val deOtros = base.documentos.keys.filter { "ana" !in it }.toSet()
        borrarDatosDeCuenta("ana", base)
        assertEquals(deOtros, base.documentos.keys.toSet())
        assertTrue("usuarios/berto/operaciones/0" in base.documentos)
    }

    @Test
    fun conMuchasOperacionesVaPorLotesYLaFichaEsLoUltimo() = sinEsperas {
        val base = Base(cuentas(operaciones = 1000))
        borrarDatosDeCuenta("ana", base)
        assertTrue(base.lotes.size > 1 && base.lotes.all { it.size <= 500 })
        assertEquals("usuarios/ana", base.lotes.last().last())
    }

    @Test
    fun siFallaAMediasLaFichaSigueYSePuedeRepetir() = sinEsperas {
        val documentos = cuentas(operaciones = 1000)
        assertFailsWith<IllegalStateException> { sinEsperas { borrarDatosDeCuenta("ana", Base(documentos, fallaEnLote = 1)) } }
        assertTrue("usuarios/ana" in documentos)
        borrarDatosDeCuenta("ana", Base(documentos))
        assertTrue(documentos.keys.none { "ana" in it })
    }
}
