package com.josemanuel.monera.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Network
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.room.*
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException

@Entity
data class EntradaMercado(@PrimaryKey val clave: String, val fecha: Long, val contenido: String)

data class UsoMercado(val bytes: Long, val actualizado: Long?)

@Dao
interface MercadoDao {
    @Query("SELECT * FROM EntradaMercado WHERE clave = :clave")
    suspend fun leer(clave: String): EntradaMercado?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(entrada: EntradaMercado)

    @Query("DELETE FROM EntradaMercado WHERE fecha < :limite")
    suspend fun purgar(limite: Long)

    @Query("DELETE FROM EntradaMercado")
    suspend fun borrar()

    @Query("SELECT COALESCE(SUM(length(CAST(contenido AS BLOB))),0) AS bytes, MAX(CASE WHEN clave='mercado' THEN fecha END) AS actualizado FROM EntradaMercado")
    fun uso(): Flow<UsoMercado>
}

@Database(entities = [EntradaMercado::class], version = 1, exportSchema = false)
abstract class MercadoDb : RoomDatabase() {
    abstract fun mercado(): MercadoDao
}

internal class RedBloqueada(val motivo: String) : IOException(motivo)

internal fun mensajeMercado(error: Exception): String = when (error) {
    is RedBloqueada -> error.motivo
    is java.net.UnknownHostException -> "No se encontró el servidor de precios (DNS)"
    is java.net.SocketTimeoutException -> "El servidor de precios tardó demasiado"
    is HttpException -> when (error.code()) {
        429 -> "Límite de consultas alcanzado. Espera un momento"
        in 500..599 -> "Servicio de precios temporalmente indisponible"
        else -> "El proveedor rechazó la consulta (HTTP ${error.code()})"
    }
    is IOException -> "No se pudo contactar con el servidor de precios"
    else -> "El proveedor no devolvió precios válidos"
}

class RedMercado(context: Context) {
    private val red = context.getSystemService(ConnectivityManager::class.java)
    private val preferencias = context.getSharedPreferences("red_mercado", Context.MODE_PRIVATE)
    var permitirMovil: Boolean
        get() = preferencias.getBoolean("movil", true)
        set(valor) { preferencias.edit().putBoolean("movil", valor).apply() }

    private data class EstadoRed(val red: Network?, val validada: Boolean, val bloqueo: String?)

    // Leemos la red por defecto fuera del callback. Una variación de señal no reinicia las consultas.
    fun cambios(): Flow<Unit> = callbackFlow {
        val observador = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(Unit) }
            override fun onLost(network: Network) { trySend(Unit) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(Unit) }
        }
        try {
            red.registerDefaultNetworkCallback(observador)
        } catch (_: RuntimeException) {
            // Si Android rechaza el registro, se conserva el sondeo periódico.
            trySend(Unit)
            close()
            return@callbackFlow
        }
        trySend(Unit)
        awaitClose { red.unregisterNetworkCallback(observador) }
    }.conflate().map {
        val activa = red.activeNetwork
        val caps = red.getNetworkCapabilities(activa)
        EstadoRed(activa, caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true, bloqueo())
    }.distinctUntilChanged().map { Unit }

    fun bloqueo(): String? {
        val capacidades = red.getNetworkCapabilities(red.activeNetwork)
        return when {
            capacidades?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true -> "Sin conexión"
            !permitirMovil && (capacidades.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                !capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) -> "Esperando wifi"
            else -> null
        }
    }
}

data class Cotizacion<T>(val datos: T, val fecha: Long, val aviso: String? = null)

/** Solo precios públicos. Las consultas idénticas comparten el resultado incluso desde distintas pantallas. */
class CacheMercado(
    val dao: MercadoDao,
    private val bloqueo: () -> String?,
    private val reloj: () -> Long = System::currentTimeMillis
) {
    private val gson = Gson()
    private val turnos = Array(32) { Mutex() }
    // Una descarga de gráficas puede consultar tipos de cambio sin esperar su propio turno.
    private val turnoDivisas = Mutex()
    private val escritura = Mutex()
    @Volatile private var generacion = 0L
    private var ultimaPurga = 0L

    suspend fun limpiar() = escritura.withLock {
        generacion++
        dao.borrar()
    }

    suspend fun <T : Any> consultar(
        clave: String, vigencia: Long, tipo: Class<T>,
        alLeer: (Cotizacion<T>) -> Unit = {},
        descargar: suspend () -> T
    ): Cotizacion<T> = withContext(Dispatchers.IO) {
        val version = generacion
        val turno = if (clave.startsWith("usd-eur:")) turnoDivisas else turnos[clave.hashCode().and(31)]
        turno.withLock {
            val ahora = reloj()
            val local = try {
                dao.leer(clave)?.takeIf { ahora - it.fecha in 0 until RETENCION }?.let {
                    Cotizacion(gson.fromJson(it.contenido, tipo) ?: error("Entrada vacía"), it.fecha)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { null } // Una caché dañada no debe impedir la consulta remota.
            val impedimento = bloqueo()
            if (local != null && ahora - local.fecha < vigencia)
                return@withLock local.copy(aviso = impedimento)
            if (impedimento != null) return@withLock local?.copy(aviso = impedimento) ?: throw RedBloqueada(impedimento)
            if (local != null) alLeer(local.copy(aviso = "Actualizando"))
            val datos = try {
                try { descargar() } catch (e: Exception) {
                    if (e !is IOException && !(e is HttpException && e.code() in 500..599)) throw e
                    delay(1500)
                    bloqueo()?.let { throw RedBloqueada(it) }
                    descargar()
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val fallo = bloqueo()?.let { RedBloqueada(it) } ?: e
                return@withLock local?.copy(aviso = mensajeMercado(fallo)) ?: throw fallo
            }
            val fecha = reloj()
            try {
                val entrada = EntradaMercado(clave, fecha, gson.toJson(datos))
                escritura.withLock {
                    if (version == generacion) {
                        if (fecha - ultimaPurga >= DIA) {
                            dao.purgar(fecha - RETENCION)
                            ultimaPurga = fecha
                        }
                        dao.guardar(entrada)
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { android.util.Log.w("CacheMercado", "Error de almacenamiento", e) }
            Cotizacion(datos, fecha)
        }
    }

    companion object {
        const val DIA = 86_400_000L
        const val RETENCION = 365 * DIA
    }
}
