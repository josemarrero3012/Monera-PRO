package com.josemanuel.monera

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.josemanuel.monera.data.remote.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import java.io.IOException
import java.util.UUID

class CacheMercadoTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val nombre = "test-${UUID.randomUUID()}.db"
    private var ahora = 500 * CacheMercado.DIA
    private var bloqueo: String? = null
    private lateinit var db: MercadoDb
    private lateinit var cache: CacheMercado

    @Before fun abrir() {
        db = Room.databaseBuilder(contexto, MercadoDb::class.java, nombre).build()
        cache = CacheMercado(db.mercado(), { bloqueo }, { ahora })
    }

    @After fun cerrar() {
        db.close()
        contexto.deleteDatabase(nombre)
    }

    @Test fun conservaPrecioYFechaAlReabrirSinRed() = runBlocking {
        val btc = MonedaMercado("bitcoin", "btc", "Bitcoin", "", 100.0, 0.1, evolucion7d = listOf(99.0))
        val tipo = Array<MonedaMercado>::class.java
        val fecha = ahora
        cache.consultar("mercado", 60_000, tipo) { arrayOf(btc) }
        db.close()
        abrir()
        ahora += 90_000
        bloqueo = "Sin conexión"
        val copia = cache.consultar("mercado", 60_000, tipo) { error("Descarga inesperada") }
        assertEquals(btc, copia.datos.single())
        assertEquals(fecha, copia.fecha)
        assertEquals(bloqueo, copia.aviso)
        assertTrue(cache.dao.uso().first().bytes > 0)
        bloqueo = null
        var previa: Long? = null
        val actual = cache.consultar("mercado", 60_000, tipo, { previa = it.fecha }) { arrayOf(btc) }
        assertEquals(fecha, previa)
        assertEquals(ahora, actual.fecha)
        assertNull(actual.aviso)
    }

    @Test fun evitaDuplicadosYPurgaAntiguos() = runBlocking {
        var veces = 0
        cache.dao.guardar(EntradaMercado("vieja", 1, "1"))
        (1..8).map { async {
            cache.consultar("alpha:1", 180_000, Double::class.javaObjectType) {
                veces++
                delay(30)
                4.0
            }
        } }.awaitAll()
        assertEquals(1, veces)
        assertNull(cache.dao.leer("vieja"))
    }

    @Test fun respetaRedMedidaYConservaCopiaTrasError() = runBlocking {
        val tipo = Double::class.javaObjectType
        bloqueo = "Esperando wifi"
        try {
            cache.consultar("x", 10, tipo) { error("Descarga inesperada") }
            fail()
        } catch (e: IOException) { assertEquals(bloqueo, e.message) }
        bloqueo = null
        cache.consultar("x", 10, tipo) { 2.0 }
        ahora += 11
        var intentos = 0
        val copia = cache.consultar("x", 10, tipo) { intentos++; throw IOException() }
        assertEquals(2, intentos)
        assertEquals("No se pudo contactar con el servidor de precios", copia.aviso)
        assertEquals(2.0, copia.datos, 0.0)
    }

    @Test fun borrarInvalidaDescargaEnCurso() = runBlocking {
        val inicio = CompletableDeferred<Unit>()
        val fin = CompletableDeferred<Unit>()
        cache.dao.guardar(EntradaMercado("mercado", ahora, "[]"))
        val tarea = async {
            cache.consultar("y", 10, Double::class.javaObjectType) {
                inicio.complete(Unit)
                fin.await()
                1.0
            }
        }
        inicio.await()
        cache.limpiar()
        fin.complete(Unit)
        tarea.await()
        assertEquals(UsoMercado(0, null), cache.dao.uso().first())
    }

    @Test fun graficaUsaCopiaHastaQueLleguenPuntosNuevos() = runBlocking {
        var peticiones = 0
        val api = object : CoinGeckoApiService {
            override suspend fun obtenerMonedas(ids: String, sparkline: Boolean) = error("Inesperado")
            override suspend fun obtenerSubnets(sparkline: Boolean) = error("Inesperado")
            override suspend fun obtenerHistorico(id: String, fecha: String, localizacion: Boolean) = error("Inesperado")
            override suspend fun obtenerGrafica(id: String, dias: Int, moneda: String): GraficaDto {
                peticiones++
                return GraficaDto(listOf(listOf(1.0, 10.0), listOf(2.0, 11.0)))
            }
        }
        val repo = MercadoRepository(api, cache)
        val primera = repo.grafica("bitcoin", 30) {}
        ahora += 60_000
        repo.grafica("bitcoin", 30) {}
        assertEquals(1, peticiones)
        ahora += 1_800_000
        var previa: Long? = null
        val ultima = repo.grafica("bitcoin", 30) { previa = it.fecha }
        assertEquals(primera.fecha, previa)
        assertEquals(2, peticiones)
        assertEquals(ahora, ultima.fecha)
        assertEquals(primera.datos.puntos, ultima.datos.puntos)
    }

    @Test fun mercadoRealEnEurosYCincoAnos() = runBlocking {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("redReal") == "true")
        ahora = System.currentTimeMillis()
        val repo = MercadoRepository(ApiClient.apiService, cache)
        val moneda = repo.obtenerMonedas {}.datos.first { it.id == "bitcoin" }
        assertTrue(moneda.evolucion7d.size > 100)
        val serie = repo.grafica("bitcoin", 1827) {}.datos
        assertTrue(serie.puntos.size >= 250)
        assertTrue(serie.puntos.first().first < ahora - 1820 * CacheMercado.DIA)
        bloqueo = "Sin conexión"
        assertEquals(moneda, repo.obtenerMonedas {}.datos.first { it.id == "bitcoin" })
        assertEquals(serie.puntos, repo.grafica("bitcoin", 1827) {}.datos.puntos)
    }
}
