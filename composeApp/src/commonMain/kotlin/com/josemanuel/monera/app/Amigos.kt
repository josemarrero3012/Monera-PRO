package com.josemanuel.monera.app

import androidx.compose.ui.graphics.ImageBitmap
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.serialization.setData
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.amigos.Amigo
import com.josemanuel.monera.data.amigos.ConfigAmigos
import com.josemanuel.monera.data.amigos.EstadisticasAmigo
import com.josemanuel.monera.data.amigos.EstadisticasCalculadas
import com.josemanuel.monera.data.amigos.aMapa
import com.josemanuel.monera.data.amigos.construirPublicacion
import com.josemanuel.monera.data.amigos.novedadesAlPublicar
import com.josemanuel.monera.data.amigos.recortarNovedades
import com.josemanuel.monera.data.amigos.EstiloInversor
import com.josemanuel.monera.data.amigos.NivelPrivacidad
import com.josemanuel.monera.data.amigos.Novedad
import com.josemanuel.monera.data.amigos.PorcentajeCripto
import com.josemanuel.monera.data.amigos.Relacion
import com.josemanuel.monera.data.amigos.Retirada
import com.josemanuel.monera.data.amigos.Solicitud
import com.josemanuel.monera.data.amigos.UsuarioEncontrado
import com.josemanuel.monera.data.amigos.conNovedadesDelCambio
import com.josemanuel.monera.ui.screens.ahoraMs
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.Timestamp
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * Amigos en el iPhone, con los mismos documentos y reglas que Android (AmigosRepository):
 * solicitudes/{de}_{para}, usuarios/{uid}/amigos/{amigo}, configAmigos/{uid} y estadisticas/{uid}.
 * Lo que publicas para tus amigos (estadisticas/{uid}) lo sigue calculando y subiendo Android;
 * el iPhone lee, gestiona solicitudes y amistades y cambia tus ajustes de privacidad.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AmigosIphone(private val uid: String, private val scope: CoroutineScope) {
    private val db = Firebase.firestore
    private val fotos = MutableStateFlow<Map<String, ImageBitmap?>>(emptyMap())

    private val _configCargada = MutableStateFlow(false)
    val configCargada: StateFlow<Boolean> = _configCargada

    private val _config = MutableStateFlow(ConfigAmigos())
    val config: StateFlow<ConfigAmigos> = _config

    init {
        confirmada(
            abrir = { db.collection(CONFIG).document(uid).snapshots(it).deLaSesion(uid) },
            // Sin conexión la caché puede decir que no existe: solo se cree al servidor
            sirve = { it.exists || !it.metadata.isFromCache },
            leer = { it.aConfig() }
        )
            .onEach {
                _config.value = it
                _configCargada.value = true
            }
            .launchIn(scope)
    }

    val recibidas: StateFlow<List<Solicitud>> = db.collection(SOLICITUDES).where { "para" equalTo uid }.snapshots
        .map { snap -> snap.documents.mapNotNull { it.texto("de") } }
        .distinctUntilChanged()
        .flatMapLatest { de ->
            if (de.isEmpty()) flowOf(emptyList())
            else combine(de.map { otro -> perfilConFoto(otro, escuchar = false).map { (p, f) -> Solicitud(otro, p, f) } }) { it.toList() }
        }
        .catch { emit(emptyList()) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val enviadas: StateFlow<Set<String>> = db.collection(SOLICITUDES).where { "de" equalTo uid }.snapshots
        .map { snap -> snap.documents.mapNotNull { it.texto("para") }.toSet() }
        .catch { emit(emptySet()) }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    val amigos: StateFlow<List<Amigo>> = db.collection(USUARIOS).document(uid).collection(AMIGOS).snapshots
        .map { snap -> snap.documents.map { it.id to it.instante("desde") } }
        .distinctUntilChanged()
        .flatMapLatest { lista ->
            if (lista.isEmpty()) flowOf(emptyList())
            else combine(lista.map { (amigo, desde) -> amigoDe(amigo, desde) }) { todos ->
                todos.toList().sortedBy { it.nombre.lowercase() }
            }
        }
        .catch { emit(emptyList()) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private fun amigoDe(amigo: String, desde: Long?): Flow<Amigo> {
        // Si deja de ser tu amigo, Firestore deja de darte permiso: se queda sin datos
        val estadisticas = db.collection(ESTADISTICAS).document(amigo).snapshots
            .map<DocumentSnapshot, EstadisticasAmigo?> { it.aEstadisticas() }
            .catch { emit(null) }
        return combine(perfilConFoto(amigo, escuchar = true), estadisticas.onStart { emit(null) }) { (p, f), e ->
            Amigo(amigo, p, f, desde, e)
        }
    }

    /** El perfil público de otra persona y, si usa foto, la foto (se descarga una vez por sesión). */
    private fun perfilConFoto(otro: String, escuchar: Boolean): Flow<Pair<Perfil?, ImageBitmap?>> {
        val ref = db.collection(USUARIOS).document(otro)
        val perfil: Flow<Perfil?> = (if (escuchar) ref.snapshots else flow { emit(ref.get()) })
            .map { it.aPerfil() }
            .catch { emit(null) }
        return combine(perfil, fotos) { p, f -> p to f[otro] }
            .onEach { (p, _) -> if (p?.avatar == Perfil.AVATAR_FOTO && otro !in fotos.value) cargarFoto(otro) }
    }

    private fun cargarFoto(otro: String) {
        fotos.value = fotos.value + (otro to null)
        scope.launch {
            val foto = descargarFoto(otro) ?: return@launch
            fotos.value = fotos.value + (otro to foto)
        }
    }

    /** Busca a alguien por su nombre de usuario exacto. null si no existe. */
    suspend fun buscar(texto: String): UsuarioEncontrado? {
        val usuario = texto.trim().removePrefix("@").lowercase()
        if (!usuario.matches(Regex("^[a-z0-9_]{3,20}$"))) return null
        val otro = db.collection(NOMBRES).document(usuario).get().texto("uid") ?: return null
        val perfil = db.collection(USUARIOS).document(otro).get().aPerfil() ?: return null
        val foto = if (perfil.avatar == Perfil.AVATAR_FOTO) descargarFoto(otro) else null
        val relacion = when {
            otro == uid -> Relacion.TU
            amigos.value.any { it.uid == otro } -> Relacion.AMIGO
            otro in enviadas.value -> Relacion.ENVIADA
            recibidas.value.any { it.uid == otro } -> Relacion.RECIBIDA
            else -> Relacion.NINGUNA
        }
        return UsuarioEncontrado(otro, perfil, foto, relacion)
    }

    suspend fun enviarSolicitud(otro: String) {
        if (recibidas.value.any { it.uid == otro }) return aceptar(otro)
        db.compat.collection(SOLICITUDES).document("${uid}_$otro")
            .setData(mapOf<String, Any>("de" to uid, "para" to otro, "creada" to FieldValue.serverTimestamp()))
            .await()
    }

    /** Aceptar crea la amistad en los dos lados y borra la solicitud, todo de una vez. */
    suspend fun aceptar(otro: String) {
        val c = db.compat
        val desde = mapOf("desde" to FieldValue.serverTimestamp())
        c.batch()
            .setData(c.collection(USUARIOS).document(uid).collection(AMIGOS).document(otro), desde)
            .setData(c.collection(USUARIOS).document(otro).collection(AMIGOS).document(uid), desde)
            .delete(c.collection(SOLICITUDES).document("${otro}_$uid"))
            .commit().await()
    }

    suspend fun rechazar(otro: String) {
        db.compat.collection(SOLICITUDES).document("${otro}_$uid").delete().await()
    }

    suspend fun eliminarAmigo(otro: String) {
        val c = db.compat
        c.batch()
            .delete(c.collection(USUARIOS).document(uid).collection(AMIGOS).document(otro))
            .delete(c.collection(USUARIOS).document(otro).collection(AMIGOS).document(uid))
            .commit().await()
    }

    /**
     * Cambia tus ajustes como Android: anota en Novedades lo nuevo de la watchlist y las tesis y, si el cambio
     * restringe lo que ven tus amigos, lo retira ya de estadisticas/{uid} en la misma escritura.
     */
    fun cambiarConfig(cambio: (ConfigAmigos) -> ConfigAmigos) {
        if (!_configCargada.value) return
        val antes = _config.value
        val despues = conNovedadesDelCambio(antes, cambio(antes), ahoraMs())
        _config.value = despues
        val retirar = Retirada.camposARetirar(antes, despues)
        // Lo autorizado se vuelve a publicar en la siguiente publicación normal
        if (retirar.isNotEmpty()) ultimaPublicacion = null
        val c = db.compat
        scope.launch {
            runCatching {
                if (retirar.isEmpty()) {
                    c.collection(CONFIG).document(uid).setData(despues.aMapa()).await()
                } else {
                    val retirada = retirar.associateWith<String, Any> { FieldValue.delete() } +
                        mapOf("nivel" to despues.nivel.id, "actualizado" to FieldValue.serverTimestamp())
                    c.batch()
                        .setData(c.collection(CONFIG).document(uid), despues.aMapa())
                        .setData(c.collection(ESTADISTICAS).document(uid), retirada, SetOptions.merge())
                        .commit().await()
                }
            }
        }
    }

    private var ultimaPublicacion: Map<String, Any?>? = null

    /**
     * Sube lo que tus amigos pueden ver (estadisticas/{uid}), como publicar de Android. Solo escribe si algo ha
     * cambiado; Android y el iPhone construyen la misma publicación con el código común.
     */
    fun publicar(calculadas: EstadisticasCalculadas) {
        if (!_configCargada.value) return
        val ahora = ahoraMs()
        val nuevas = novedadesAlPublicar(_config.value, calculadas, ahora)
        if (nuevas.isNotEmpty()) cambiarConfig { it.copy(novedades = recortarNovedades(it.novedades + nuevas, ahora)) }
        val datos = construirPublicacion(_config.value, calculadas)
        if (datos == ultimaPublicacion) return
        ultimaPublicacion = datos
        val c = db.compat
        scope.launch {
            runCatching {
                c.collection(ESTADISTICAS).document(uid)
                    .setData(datos + ("actualizado" to FieldValue.serverTimestamp()))
                    .await()
            }.onFailure { ultimaPublicacion = null }
        }
    }

    private suspend fun descargarFoto(otro: String): ImageBitmap? = runCatching {
        db.collection(FOTOS).document(otro).get().compat.getBlob("jpeg")?.toBytes()?.aImagen()
    }.getOrNull()

    private companion object {
        const val USUARIOS = "usuarios"
        const val AMIGOS = "amigos"
        const val SOLICITUDES = "solicitudes"
        const val CONFIG = "configAmigos"
        const val ESTADISTICAS = "estadisticas"
        const val NOMBRES = "nombresUsuario"
        const val FOTOS = "fotosPerfil"
    }
}

/** La foto de perfil (JPEG) como imagen de Compose. */
@OptIn(ExperimentalResourceApi::class)
internal fun ByteArray.aImagen(): ImageBitmap? = runCatching { decodeToImageBitmap() }.getOrNull()

// ---- Conversión desde y hacia Firestore, con los mismos campos que Android ----

internal fun DocumentSnapshot.texto(campo: String): String? =
    if (!exists || !contains(campo)) null else runCatching { get<String?>(campo) }.getOrNull()

private fun DocumentSnapshot.booleano(campo: String): Boolean? =
    if (!exists || !contains(campo)) null else runCatching { get<Boolean?>(campo) }.getOrNull()

private fun DocumentSnapshot.entero(campo: String): Long? =
    if (!exists || !contains(campo)) null
    else runCatching { get<Long?>(campo) }.getOrNull() ?: runCatching { get<Double?>(campo) }.getOrNull()?.toLong()

private fun DocumentSnapshot.decimal(campo: String): Double? =
    if (!exists || !contains(campo)) null
    else runCatching { get<Double?>(campo) }.getOrNull() ?: runCatching { get<Long?>(campo) }.getOrNull()?.toDouble()

private fun DocumentSnapshot.instante(campo: String): Long? =
    if (!exists || !contains(campo)) null
    else runCatching { get<Timestamp?>(campo) }.getOrNull()?.let { it.seconds * 1000 + it.nanoseconds / 1_000_000 }

private fun DocumentSnapshot.mapaTextos(campo: String): Map<String, String> =
    if (!exists || !contains(campo)) emptyMap() else runCatching { get<Map<String, String>?>(campo) }.getOrNull().orEmpty()

private fun DocumentSnapshot.listaTextos(campo: String): List<String>? =
    if (!exists || !contains(campo)) null else runCatching { get<List<String>?>(campo) }.getOrNull()

@Serializable
private data class DocNovedad(
    val tipo: String? = null,
    val fecha: Long = 0,
    val cripto: String? = null,
    val texto: String? = null,
    val semanas: Int? = null,
    val estilo: String? = null
)

@Serializable
private data class DocPorcentaje(val cripto: String? = null, val porcentaje: Int = 0)

private fun DocumentSnapshot.novedades(): List<Novedad> =
    (if (!exists || !contains("novedades")) null else runCatching { get<List<DocNovedad>?>("novedades") }.getOrNull())
        .orEmpty()
        .mapNotNull { n -> n.tipo?.let { Novedad(it, n.fecha, n.cripto, n.texto, n.semanas, n.estilo) } }

internal fun DocumentSnapshot.aPerfil(): Perfil? {
    if (!exists) return null
    return Perfil(
        nombre = texto("nombre").orEmpty(),
        apellidos = texto("apellidos").orEmpty(),
        usuario = texto("usuario") ?: return null,
        avatar = texto("avatar"),
        avatarColor = texto("avatarColor"),
        avatarFondo = texto("avatarFondo")
    )
}

private fun DocumentSnapshot.aConfig(): ConfigAmigos {
    if (!exists) return ConfigAmigos()
    return ConfigAmigos(
        nivel = NivelPrivacidad.desdeId(texto("nivel")),
        mostrarRendimiento = booleano("mostrarRendimiento") ?: false,
        mostrarWatchlist = booleano("mostrarWatchlist") ?: true,
        avisarWatchlist = booleano("avisarWatchlist") ?: true,
        tesis = mapaTextos("tesis"),
        watchlist = listaTextos("watchlist").orEmpty(),
        novedades = novedades(),
        privacidadVista = booleano("privacidadVista") ?: false
    )
}

private fun DocumentSnapshot.aEstadisticas(): EstadisticasAmigo? {
    if (!exists) return null
    val composicion = (if (contains("composicion")) runCatching { get<List<DocPorcentaje>?>("composicion") }.getOrNull() else null)
        .orEmpty()
        .mapNotNull { p -> p.cripto?.let { PorcentajeCripto(it, p.porcentaje) } }
    return EstadisticasAmigo(
        nivel = NivelPrivacidad.desdeId(texto("nivel")),
        composicion = composicion,
        estilo = EstiloInversor.desdeId(texto("estilo")),
        mesesMedios = entero("mesesMedios")?.toInt(),
        rachaSemanas = entero("rachaSemanas")?.toInt() ?: 0,
        semanas = (if (contains("semanas")) runCatching { get<List<Boolean>?>("semanas") }.getOrNull() else null).orEmpty(),
        diaHabitual = entero("diaHabitual")?.toInt(),
        inicioRacha = entero("inicioRacha"),
        rendimiento = decimal("rendimiento"),
        tesis = mapaTextos("tesis"),
        watchlist = listaTextos("watchlist"),
        novedades = novedades()
    )
}

private fun ConfigAmigos.aMapa(): Map<String, Any?> = mapOf(
    "nivel" to nivel.id,
    "mostrarRendimiento" to mostrarRendimiento,
    "mostrarWatchlist" to mostrarWatchlist,
    "avisarWatchlist" to avisarWatchlist,
    "tesis" to tesis,
    "watchlist" to watchlist,
    "novedades" to novedades.map { it.aMapa() },
    "privacidadVista" to privacidadVista
)
