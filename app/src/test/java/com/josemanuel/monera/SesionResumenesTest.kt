package com.josemanuel.monera

import com.josemanuel.monera.data.amigos.AlmacenResumenes
import com.josemanuel.monera.data.amigos.DatosSemana
import com.josemanuel.monera.data.amigos.RedactorResumen
import com.josemanuel.monera.data.amigos.ResumenRepository
import com.josemanuel.monera.data.amigos.ResumenSemanal
import com.josemanuel.monera.data.amigos.semanaDe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A1 del plan maestro: dos cuentas en el mismo móvil no comparten resúmenes semanales.
 * Todo es ficticio: almacén en memoria, redactor simulado (sin Gemini) y reloj fijo.
 */
class SesionResumenesTest {

    private class AlmacenEnMemoria : AlmacenResumenes {
        val datos = mutableMapOf<String, String>()
        override fun leer(clave: String) = datos[clave]
        override fun escribir(clave: String, valor: String) { datos[clave] = valor }
        override fun borrar(clave: String) { datos.remove(clave) }
    }

    /** Escribe un texto centinela con el uid de la sesión que lo pidió. */
    private class RedactorCentinela(private val sesion: () -> String?) : RedactorResumen {
        var llamadas = 0
        override suspend fun redactar(semana: Long, etiqueta: String, datos: DatosSemana): ResumenSemanal {
            llamadas++
            return ResumenSemanal(semana, etiqueta, null, null, "CENTINELA-${sesion()}", emptyList(), "¿Pregunta?", porIA = true)
        }
    }

    private val ahora = 1_766_188_800_000L // sábado 20/12/2025, reloj fijo
    private val datos = DatosSemana(
        cambioPorcentaje = 1.5,
        cambioEuros = 30.0,
        operaciones = emptyList(),
        composicion = emptyList(),
        estilo = null,
        rachaSemanas = 0,
        hechosAmigos = emptyList(),
        experiencia = null,
        objetivo = null
    )

    private var sesion: String? = ANA
    private val almacen = AlmacenEnMemoria()

    /** Repositorio con la IA activada para ana y berto, como si los dos la hubieran elegido. */
    private fun repositorio(redactor: RedactorResumen = RedactorCentinela { sesion }): ResumenRepository {
        val repo = ResumenRepository(almacen, { sesion }, redactor)
        val antes = sesion
        listOf(ANA, BERTO).forEach { sesion = it; repo.cambiarUsoIA(it, true) }
        sesion = antes
        return repo
    }

    private fun textosGuardados() = almacen.datos.filterKeys { it.startsWith("resumenes") }

    private fun textos(lista: List<ResumenSemanal>) = lista.joinToString(" | ") { it.tuSemana + " " + it.pregunta }

    @Test
    fun dosCuentasEnElMismoMovilNoVenLosResumenesDeLaOtra() = runBlocking {
        val repo = repositorio()

        val deAna = repo.deEstaSemana(ANA, datos, ahora)
        assertEquals("CENTINELA-ana", deAna?.tuSemana)

        sesion = BERTO
        assertTrue("Berto no debe ver nada de Ana", repo.guardados(BERTO).isEmpty())
        val deBerto = repo.deEstaSemana(BERTO, datos, ahora)
        assertEquals("CENTINELA-berto", deBerto?.tuSemana)
        assertFalse(textos(repo.guardados(BERTO)).contains("CENTINELA-ana"))

        sesion = ANA
        val historialAna = repo.guardados(ANA)
        assertEquals(1, historialAna.size)
        assertEquals("CENTINELA-ana", historialAna.single().tuSemana)
        // Vuelve a usar el que ya escribió la IA para Ana, sin pedir otro
        assertEquals("CENTINELA-ana", repo.deEstaSemana(ANA, datos, ahora)?.tuSemana)
    }

    @Test
    fun ningunTextoDeUnaCuentaQuedaEnLaClaveDeOtra() = runBlocking {
        val repo = repositorio()
        repo.deEstaSemana(ANA, datos, ahora)
        sesion = BERTO
        repo.deEstaSemana(BERTO, datos, ahora)

        val conAna = almacen.datos.filterValues { it.contains("CENTINELA-ana") }.keys
        val conBerto = almacen.datos.filterValues { it.contains("CENTINELA-berto") }.keys
        assertEquals(setOf("resumenes_ana"), conAna)
        assertEquals(setOf("resumenes_berto"), conBerto)
    }

    @Test
    fun elHistorialAntiguoSinDuenoNoSeAsignaANadieYSeBorra() = runBlocking {
        val antiguo = ResumenSemanal(semanaDe(ahora) - 1, "8 – 14 dic", 2.0, 40.0, "CENTINELA-SIN-DUENO", emptyList(), "¿?", porIA = true)
        almacen.datos["resumenes"] = com.google.gson.Gson().toJson(listOf(antiguo))

        val repo = repositorio()

        assertNull(almacen.datos["resumenes"])
        assertTrue(repo.guardados(ANA).isEmpty())
        sesion = BERTO
        assertTrue(repo.guardados(BERTO).isEmpty())
    }

    @Test
    fun unaRespuestaQueLlegaTrasCambiarDeCuentaSeDescarta() = runBlocking {
        val liberar = CompletableDeferred<Unit>()
        val empezado = CompletableDeferred<Unit>()
        val lento = RedactorResumen { semana, etiqueta, _ ->
            empezado.complete(Unit)
            liberar.await()
            ResumenSemanal(semana, etiqueta, null, null, "CENTINELA-ana-tardio", emptyList(), "¿?", porIA = true)
        }
        val repo = repositorio(lento)

        val pendiente = async { repo.deEstaSemana(ANA, datos, ahora) }
        empezado.await()
        sesion = BERTO // Ana cierra sesión y entra Berto mientras se escribía el resumen
        liberar.complete(Unit)

        assertNull("El resultado tardío no se entrega", pendiente.await())
        assertTrue(textosGuardados().isEmpty())
        assertTrue(repo.guardados(BERTO).isEmpty())
        sesion = ANA
        assertTrue("Tampoco se guarda para Ana: ya no era su sesión", repo.guardados(ANA).isEmpty())
    }

    @Test
    fun sinRedEsElResumenAutomaticoYTambienQuedaAislado() = runBlocking {
        val sinRed = RedactorResumen { _, _, _ -> null }
        val repo = repositorio(sinRed)

        val deAna = repo.deEstaSemana(ANA, datos, ahora)
        assertNotNull(deAna)
        assertFalse(deAna!!.porIA)

        sesion = BERTO
        assertTrue(repo.guardados(BERTO).isEmpty())
        sesion = null
        assertNull("Sin sesión no se genera nada", repo.deEstaSemana(ANA, datos, ahora))
        sesion = ANA
        assertEquals(1, repo.guardados(ANA).size)
    }

    @Test
    fun noSeGeneraParaUnaCuentaQueNoTieneLaSesion() = runBlocking {
        val redactor = RedactorCentinela { sesion }
        val repo = repositorio(redactor)

        assertNull(repo.deEstaSemana(BERTO, datos, ahora))
        assertEquals(0, redactor.llamadas)
        assertTrue(textosGuardados().isEmpty())
    }

    @Test
    fun preciosDelLunesSeFijanPorCuentaYNoSeCambian() {
        val repo = ResumenRepository(almacen, { sesion })
        val semana = semanaDe(ahora)
        repo.guardarPreciosLunes(ANA, semana, mapOf("bitcoin" to 100.0))
        // Otra fuente da otra cifra para el mismo lunes: se queda la primera y se añade lo que faltaba
        repo.guardarPreciosLunes(ANA, semana, mapOf("bitcoin" to 103.0, "solana" to 50.0, "malo" to Double.NaN))
        assertEquals(mapOf("bitcoin" to 100.0, "solana" to 50.0), repo.preciosLunes(ANA, semana))
        // Otra cuenta no los ve, ni se guardan para una cuenta sin la sesión abierta
        assertTrue(repo.preciosLunes(BERTO, semana).isEmpty())
        repo.guardarPreciosLunes(BERTO, semana, mapOf("bitcoin" to 1.0))
        assertTrue(repo.preciosLunes(BERTO, semana).isEmpty())
        // Una semana nueva sustituye a la anterior
        repo.guardarPreciosLunes(ANA, semana + 1, mapOf("bitcoin" to 120.0))
        assertTrue(repo.preciosLunes(ANA, semana).isEmpty())
        assertEquals(mapOf("bitcoin" to 120.0), repo.preciosLunes(ANA, semana + 1))
    }

    private companion object {
        const val ANA = "ana"
        const val BERTO = "berto"
    }
}
