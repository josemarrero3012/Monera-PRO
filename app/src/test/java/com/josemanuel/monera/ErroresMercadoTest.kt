package com.josemanuel.monera

import com.josemanuel.monera.data.remote.RedBloqueada
import com.josemanuel.monera.data.remote.mensajeMercado
import okhttp3.ResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ErroresMercadoTest {
    private fun http(codigo: Int) = HttpException(Response.error<Unit>(codigo, ResponseBody.create(null, "")))

    @Test fun separaRedDelTelefonoYErroresDelServidor() {
        assertEquals("Sin conexión", mensajeMercado(RedBloqueada("Sin conexión")))
        assertEquals("Esperando wifi", mensajeMercado(RedBloqueada("Esperando wifi")))
        assertTrue(mensajeMercado(UnknownHostException()).contains("DNS"))
        assertTrue(mensajeMercado(SocketTimeoutException()).contains("tardó"))
        assertTrue(mensajeMercado(http(429)).contains("Límite"))
        assertTrue(mensajeMercado(http(503)).contains("temporalmente"))
        assertTrue(mensajeMercado(http(401)).contains("401"))
        assertTrue(mensajeMercado(IllegalArgumentException()).contains("válidos"))
    }
}
