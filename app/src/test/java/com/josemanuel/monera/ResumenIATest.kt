package com.josemanuel.monera

import com.josemanuel.monera.data.amigos.AlmacenResumenes
import com.josemanuel.monera.data.amigos.DatosSemana
import com.josemanuel.monera.data.amigos.HechoAmigo
import com.josemanuel.monera.data.amigos.LineaAmigo
import com.josemanuel.monera.data.amigos.RedactorResumen
import com.josemanuel.monera.data.amigos.ResumenRepository
import com.josemanuel.monera.data.amigos.ResumenSemanal
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A3 del plan maestro: la IA solo se usa si la cuenta la activa, y entonces solo recibe datos acotados. */
class ResumenIATest {

    private class AlmacenEnMemoria : AlmacenResumenes {
        val datos = mutableMapOf<String, String>()
        override fun leer(clave: String) = datos[clave]
        override fun escribir(clave: String, valor: String) { datos[clave] = valor }
        override fun borrar(clave: String) { datos.remove(clave) }
    }

    /** Guarda lo que recibe y contesta mencionando al primer amigo por su alias. */
    private class RedactorEspia : RedactorResumen {
        val recibidos = mutableListOf<DatosSemana>()
        override suspend fun redactar(semana: Long, etiqueta: String, datos: DatosSemana): ResumenSemanal {
            recibidos += datos
            val amigo = datos.hechosAmigos.firstOrNull()
            return ResumenSemanal(
                semana, etiqueta, datos.cambioPorcentaje, datos.cambioEuros,
                "Buena semana. ${amigo?.nombre ?: ""} sigue con su racha.",
                listOfNotNull(amigo?.let { LineaAmigo(it.uid, "${it.nombre} lleva varias semanas comprando.") }),
                "¿Pregunta?", porIA = true
            )
        }
    }

    private val ahora = 1_766_188_800_000L
    private val datos = DatosSemana(
        cambioPorcentaje = 2.7,
        cambioEuros = 30.0,
        operaciones = listOf("compra de Bitcoin"),
        composicion = emptyList(),
        estilo = null,
        rachaSemanas = 3,
        hechosAmigos = listOf(
            HechoAmigo("uid-laura", "Laura", "lleva 4 semanas seguidas con compras periódicas"),
            HechoAmigo("uid-pablo", "Pablo", "ha escrito por qué tiene Ethereum: «CENTINELA-TESIS»"),
            HechoAmigo("varios", "Varios amigos", "Solana está en la watchlist de 2 amigos y tú no la sigues")
        ),
        experiencia = null,
        objetivo = null,
        aportacion = 200.0
    )

    private val almacen = AlmacenEnMemoria()
    private val redactor = RedactorEspia()
    private val repo = ResumenRepository(almacen, { "ana" }, redactor)

    @Test
    fun sinElegirLaIaNoSeLlamaYSeEscribeEnElMovil() = runBlocking {
        assertFalse(repo.usaIA("ana"))
        val resumen = repo.deEstaSemana("ana", datos, ahora)
        assertNotNull(resumen)
        assertFalse(resumen!!.porIA)
        assertEquals(0, redactor.recibidos.size)
    }

    @Test
    fun conLaIaActivadaNoSalenEurosNiNombresNiTesis() = runBlocking {
        repo.cambiarUsoIA("ana", true)
        repo.deEstaSemana("ana", datos, ahora)

        val enviado = redactor.recibidos.single()
        assertNull(enviado.cambioEuros)
        assertEquals(1.0, enviado.aportacion!!, 0.0)
        assertEquals(2.7, enviado.cambioPorcentaje!!, 0.0)
        val texto = enviado.toString()
        assertFalse(texto.contains("Laura"))
        assertFalse(texto.contains("Pablo"))
        assertFalse(texto.contains("uid-laura"))
        assertFalse(texto.contains("CENTINELA-TESIS"))
        assertEquals(listOf("amigo1", "amigo2", "varios"), enviado.hechosAmigos.map { it.uid })
        assertEquals("Amigo 1", enviado.hechosAmigos.first().nombre)
    }

    @Test
    fun laRespuestaRecuperaNombresUidsYEurosEnElMovil() = runBlocking {
        repo.cambiarUsoIA("ana", true)
        val resumen = repo.deEstaSemana("ana", datos, ahora)!!

        assertTrue(resumen.porIA)
        assertTrue(resumen.tuSemana.contains("Laura"))
        assertFalse(resumen.tuSemana.contains("Amigo 1"))
        assertEquals("uid-laura", resumen.amigos.single().uid)
        assertEquals("Laura lleva varias semanas comprando.", resumen.amigos.single().texto)
        assertEquals(30.0, resumen.cambioEuros!!, 0.0)
    }

    @Test
    fun desactivarLaIaVuelveAlResumenLocal() = runBlocking {
        repo.cambiarUsoIA("ana", true)
        repo.cambiarUsoIA("ana", false)
        repo.deEstaSemana("ana", datos, ahora)
        assertEquals(0, redactor.recibidos.size)
    }

    @Test
    fun otraCuentaNoPuedeCambiarLaEleccion() {
        repo.cambiarUsoIA("berto", true)
        assertFalse(repo.usaIA("berto"))
    }
}
