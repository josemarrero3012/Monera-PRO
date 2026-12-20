package com.josemanuel.monera.data.amigos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.esperar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Amigos en Cloud Firestore (sin servidor: todo lo calcula y publica cada móvil).
 * - solicitudes/{de}_{para}: una solicitud de amistad pendiente.
 * - usuarios/{uid}/amigos/{amigo}: la amistad, una copia en cada lado. La crea quien acepta.
 * - configAmigos/{uid}: tus ajustes de privacidad, tesis y watchlist (solo los lees tú).
 * - estadisticas/{uid}: lo que publicas para tus amigos según tu nivel de privacidad.
 *   Solo lo pueden leer tus amigos, y lo que no compartes ni siquiera se sube.
 */
class AmigosRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val _config = MutableStateFlow(ConfigAmigos())
    val config: StateFlow<ConfigAmigos> = _config.asStateFlow()

    private val _amigos = MutableStateFlow<List<Amigo>>(emptyList())
    val amigos: StateFlow<List<Amigo>> = _amigos.asStateFlow()

    private val _recibidas = MutableStateFlow<List<Solicitud>>(emptyList())
    val recibidas: StateFlow<List<Solicitud>> = _recibidas.asStateFlow()

    private val _enviadas = MutableStateFlow<Set<String>>(emptySet())
    val enviadas: StateFlow<Set<String>> = _enviadas.asStateFlow()

    private var uid: String? = null
    private val escuchas = mutableListOf<ListenerRegistration>()
    private val escuchasAmigo = mutableMapOf<String, List<ListenerRegistration>>()
    private val datosAmigos = linkedMapOf<String, Amigo>()
    private val perfiles = mutableMapOf<String, Perfil>()
    private val fotos = mutableMapOf<String, Bitmap?>()
    private var ultimaPublicacion: Map<String, Any?>? = null

    /** Hasta saber tus ajustes reales no se publica nada, para no enseñar de más si eres privado. */
    private val _configCargada = MutableStateFlow(false)
    val configCargada: StateFlow<Boolean> = _configCargada.asStateFlow()

    init {
        auth.addAuthStateListener { escuchar(it.currentUser?.uid) }
    }

    private fun escuchar(nuevo: String?) {
        if (nuevo == uid) return
        uid = nuevo
        escuchas.forEach { it.remove() }
        escuchas.clear()
        escuchasAmigo.values.flatten().forEach { it.remove() }
        escuchasAmigo.clear()
        datosAmigos.clear()
        // Perfiles y fotos de los amigos y solicitudes de la cuenta anterior: la nueva no debe heredarlos
        perfiles.clear()
        fotos.clear()
        ultimaPublicacion = null
        _configCargada.value = false
        _config.value = ConfigAmigos()
        _amigos.value = emptyList()
        _recibidas.value = emptyList()
        _enviadas.value = emptySet()
        if (nuevo == null) return

        escuchas += db.collection(CONFIG).document(nuevo).addSnapshotListener { doc, error ->
            if (error != null || doc == null) return@addSnapshotListener
            // Sin conexión la caché puede decir que no existe: solo se cree al servidor
            if (!doc.exists() && doc.metadata.isFromCache) return@addSnapshotListener
            _config.value = doc.aConfig()
            _configCargada.value = true
        }
        escuchas += db.collection(USUARIOS).document(nuevo).collection(AMIGOS).addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            val actuales = snap.documents.associate { it.id to (it.getTimestamp("desde")?.toDate()?.time) }
            (escuchasAmigo.keys - actuales.keys).forEach { quitarAmigo(it) }
            actuales.forEach { (amigo, desde) -> if (amigo !in escuchasAmigo) escucharAmigo(amigo, desde) }
            publicarAmigos()
        }
        escuchas += db.collection(SOLICITUDES).whereEqualTo("para", nuevo).addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            val de = snap.documents.mapNotNull { it.getString("de") }
            _recibidas.value = de.map { Solicitud(it, perfiles[it], fotos[it]) }
            de.filter { it !in perfiles }.forEach { cargarPerfil(it) }
        }
        escuchas += db.collection(SOLICITUDES).whereEqualTo("de", nuevo).addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            _enviadas.value = snap.documents.mapNotNull { it.getString("para") }.toSet()
        }
    }

    private fun escucharAmigo(amigo: String, desde: Long?) {
        datosAmigos[amigo] = Amigo(amigo, perfiles[amigo], fotos[amigo], desde)
        val perfil = db.collection(USUARIOS).document(amigo).addSnapshotListener { doc, error ->
            if (error != null || doc == null) return@addSnapshotListener
            val p = doc.aPerfil() ?: return@addSnapshotListener
            perfiles[amigo] = p
            actualizarAmigo(amigo) { it.copy(perfil = p) }
            if (p.avatar == Perfil.AVATAR_FOTO && amigo !in fotos) cargarFoto(amigo)
        }
        val estadisticas = db.collection(ESTADISTICAS).document(amigo).addSnapshotListener { doc, error ->
            // Si deja de ser tu amigo, Firestore deja de darte permiso: se queda sin datos
            if (error != null) { actualizarAmigo(amigo) { it.copy(estadisticas = null) }; return@addSnapshotListener }
            actualizarAmigo(amigo) { it.copy(estadisticas = doc?.aEstadisticas()) }
        }
        escuchasAmigo[amigo] = listOf(perfil, estadisticas)
    }

    private fun quitarAmigo(amigo: String) {
        escuchasAmigo.remove(amigo)?.forEach { it.remove() }
        datosAmigos.remove(amigo)
    }

    private fun actualizarAmigo(amigo: String, cambio: (Amigo) -> Amigo) {
        val actual = datosAmigos[amigo] ?: return
        datosAmigos[amigo] = cambio(actual)
        publicarAmigos()
    }

    private fun publicarAmigos() {
        _amigos.value = datosAmigos.values.sortedBy { it.nombre.lowercase() }
    }

    private fun cargarPerfil(otro: String) {
        val sesion = uid
        db.collection(USUARIOS).document(otro).get().addOnSuccessListener { doc ->
            // Llega tarde, cuando ya hay otra cuenta: no se mezcla con la suya
            if (uid != sesion) return@addOnSuccessListener
            val p = doc.aPerfil() ?: return@addOnSuccessListener
            perfiles[otro] = p
            _recibidas.value = _recibidas.value.map { if (it.uid == otro) it.copy(perfil = p) else it }
            if (p.avatar == Perfil.AVATAR_FOTO && otro !in fotos) cargarFoto(otro)
        }
    }

    private fun cargarFoto(otro: String) {
        val sesion = uid
        fotos[otro] = null
        db.collection(FOTOS).document(otro).get().addOnSuccessListener { doc ->
            if (uid != sesion) return@addOnSuccessListener
            val bytes = doc.getBlob("jpeg")?.toBytes() ?: return@addOnSuccessListener
            val foto = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            fotos[otro] = foto
            actualizarAmigo(otro) { it.copy(foto = foto) }
            _recibidas.value = _recibidas.value.map { if (it.uid == otro) it.copy(foto = foto) else it }
        }
    }

    /** Busca a alguien por su nombre de usuario exacto. null si no existe. */
    suspend fun buscar(texto: String): UsuarioEncontrado? {
        val yo = uid ?: return null
        val usuario = texto.trim().removePrefix("@").lowercase()
        if (!usuario.matches(Regex("^[a-z0-9_]{3,20}$"))) return null
        val otro = db.collection(NOMBRES).document(usuario).get().esperar().getString("uid") ?: return null
        val doc = db.collection(USUARIOS).document(otro).get().esperar()
        val perfil = doc.aPerfil() ?: return null
        val foto = if (perfil.avatar == Perfil.AVATAR_FOTO) {
            db.collection(FOTOS).document(otro).get().esperar().getBlob("jpeg")?.toBytes()
                ?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        } else null
        // Si la sesión ha cambiado mientras se buscaba, el resultado ya no es de esta cuenta
        if (uid != yo) return null
        perfiles[otro] = perfil
        val relacion = when {
            otro == yo -> Relacion.TU
            otro in datosAmigos -> Relacion.AMIGO
            otro in _enviadas.value -> Relacion.ENVIADA
            _recibidas.value.any { it.uid == otro } -> Relacion.RECIBIDA
            else -> Relacion.NINGUNA
        }
        return UsuarioEncontrado(otro, perfil, foto, relacion)
    }

    suspend fun enviarSolicitud(otro: String) {
        val yo = uid ?: return
        if (_recibidas.value.any { it.uid == otro }) return aceptar(otro)
        db.collection(SOLICITUDES).document("${yo}_$otro").set(
            mapOf("de" to yo, "para" to otro, "creada" to FieldValue.serverTimestamp())
        ).esperar()
    }

    /** Aceptar crea la amistad en los dos lados y borra la solicitud, todo de una vez. */
    suspend fun aceptar(otro: String) {
        val yo = uid ?: return
        val desde = mapOf("desde" to FieldValue.serverTimestamp())
        db.batch()
            .set(db.collection(USUARIOS).document(yo).collection(AMIGOS).document(otro), desde)
            .set(db.collection(USUARIOS).document(otro).collection(AMIGOS).document(yo), desde)
            .delete(db.collection(SOLICITUDES).document("${otro}_$yo"))
            .commit().esperar()
    }

    suspend fun rechazar(otro: String) {
        val yo = uid ?: return
        db.collection(SOLICITUDES).document("${otro}_$yo").delete().esperar()
    }

    suspend fun eliminarAmigo(otro: String) {
        val yo = uid ?: return
        db.batch()
            .delete(db.collection(USUARIOS).document(yo).collection(AMIGOS).document(otro))
            .delete(db.collection(USUARIOS).document(otro).collection(AMIGOS).document(yo))
            .commit().esperar()
    }

    /** Cambia tus ajustes y anota en Novedades lo que tus amigos deberían ver (watchlist y tesis nuevas). */
    fun cambiarConfig(cambio: (ConfigAmigos) -> ConfigAmigos) {
        val yo = uid ?: return
        if (!_configCargada.value) return
        val antes = _config.value
        var despues = cambio(antes)
        val ahora = System.currentTimeMillis()
        val nuevas = mutableListOf<Novedad>()
        (despues.watchlist - antes.watchlist.toSet()).forEach { nuevas += Novedad(Novedad.WATCHLIST, ahora, cripto = it) }
        despues.tesis.forEach { (cripto, texto) ->
            if (texto.isNotBlank() && antes.tesis[cripto] != texto) nuevas += Novedad(Novedad.TESIS, ahora, cripto, texto)
        }
        if (nuevas.isNotEmpty()) despues = despues.copy(novedades = recortar(despues.novedades.filterNot { n ->
            nuevas.any { it.tipo == n.tipo && it.cripto == n.cripto }
        } + nuevas, ahora))
        _config.value = despues
        val retirar = Retirada.camposARetirar(antes, despues)
        if (retirar.isEmpty()) {
            db.collection(CONFIG).document(yo).set(despues.aMapa()).addOnFailureListener { }
            return
        }
        // Se restringe lo que ven tus amigos: se retira ya, en la misma escritura que tus ajustes y sin esperar a
        // tener precios. Lo autorizado se vuelve a publicar en la siguiente publicación normal
        ultimaPublicacion = null
        val retirada = retirar.associateWith<String, Any> { FieldValue.delete() } +
            mapOf("nivel" to despues.nivel.id, "actualizado" to FieldValue.serverTimestamp())
        db.batch()
            .set(db.collection(CONFIG).document(yo), despues.aMapa())
            .set(db.collection(ESTADISTICAS).document(yo), retirada, SetOptions.merge())
            .commit()
            .addOnFailureListener { }
    }

    /**
     * Sube lo que tus amigos pueden ver. Se llama cada vez que cambian tus operaciones, los precios o tus ajustes;
     * solo escribe en Firestore si algo ha cambiado de verdad.
     */
    fun publicar(calculadas: EstadisticasCalculadas) {
        val yo = uid ?: return
        if (!_configCargada.value) return
        val config = _config.value
        val ahora = System.currentTimeMillis()

        // Hitos de la racha (cada 4 semanas) y cambios de estilo pasan a Novedades
        val previas = config.novedades
        val nuevas = mutableListOf<Novedad>()
        val racha = calculadas.rachaSemanas
        if (racha >= 4 && racha % 4 == 0 && previas.none { it.tipo == Novedad.RACHA && it.semanas == racha }) {
            nuevas += Novedad(Novedad.RACHA, ahora, semanas = racha)
        }
        val ultimoEstilo = previas.lastOrNull { it.tipo == Novedad.ESTILO }?.estilo
        val estilo = calculadas.estilo?.id
        if (estilo != null && ultimoEstilo != null && ultimoEstilo != estilo) {
            nuevas += Novedad(Novedad.ESTILO, ahora, estilo = estilo)
        } else if (estilo != null && ultimoEstilo == null) {
            // El primer estilo se apunta sin fecha visible para poder detectar cambios después
            nuevas += Novedad(Novedad.ESTILO, 0L, estilo = estilo)
        }
        if (nuevas.isNotEmpty()) cambiarConfig { it.copy(novedades = recortar(it.novedades + nuevas, ahora)) }

        val datos = construirPublicacion(_config.value, calculadas)
        if (datos == ultimaPublicacion) return
        ultimaPublicacion = datos
        db.collection(ESTADISTICAS).document(yo)
            .set(datos + ("actualizado" to FieldValue.serverTimestamp()))
            .addOnFailureListener { ultimaPublicacion = null }
    }

    private fun construirPublicacion(config: ConfigAmigos, c: EstadisticasCalculadas): Map<String, Any?> {
        val base = mutableMapOf<String, Any?>("nivel" to config.nivel.id)
        if (config.nivel == NivelPrivacidad.PRIVADO) return base
        base["composicion"] = c.composicion.map { mapOf("cripto" to it.cripto, "porcentaje" to it.porcentaje) }
        if (config.nivel == NivelPrivacidad.COMPOSICION) return base

        base["estilo"] = c.estilo?.id
        base["mesesMedios"] = c.mesesMedios
        base["rachaSemanas"] = c.rachaSemanas
        base["semanas"] = c.semanas
        base["diaHabitual"] = c.diaHabitual
        base["inicioRacha"] = c.inicioRacha
        if (config.mostrarRendimiento) base["rendimiento"] = c.rendimiento?.let { Math.round(it * 10) / 10.0 }
        // Solo las tesis de criptos que aún tiene
        val enCartera = c.composicion.map { it.cripto }.toSet()
        base["tesis"] = config.tesis.filter { it.key in enCartera && it.value.isNotBlank() }
        if (config.mostrarWatchlist) base["watchlist"] = config.watchlist
        base["novedades"] = config.novedades
            .filter { it.fecha > 0 }
            .filter { it.tipo != Novedad.WATCHLIST || (config.mostrarWatchlist && config.avisarWatchlist) }
            .filter { it.tipo != Novedad.TESIS || (it.cripto in enCartera && config.tesis[it.cripto] == it.texto) }
            .map { it.aMapa() }
        return base
    }

    private fun recortar(novedades: List<Novedad>, ahora: Long): List<Novedad> {
        val ultimoEstilo = novedades.lastOrNull { it.tipo == Novedad.ESTILO }
        val recientes = novedades.filter { it.fecha >= ahora - 30L * 24 * 60 * 60 * 1000 }.takeLast(15)
        return if (ultimoEstilo != null && ultimoEstilo !in recientes) listOf(ultimoEstilo) + recientes else recientes
    }

    // ---- Conversión desde y hacia Firestore ----

    private fun DocumentSnapshot.aPerfil(): Perfil? {
        if (!exists()) return null
        return Perfil(
            nombre = getString("nombre").orEmpty(),
            apellidos = getString("apellidos").orEmpty(),
            usuario = getString("usuario") ?: return null,
            avatar = getString("avatar"),
            avatarColor = getString("avatarColor"),
            avatarFondo = getString("avatarFondo")
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.aConfig(): ConfigAmigos {
        if (!exists()) return ConfigAmigos()
        return ConfigAmigos(
            nivel = NivelPrivacidad.desdeId(getString("nivel")),
            mostrarRendimiento = getBoolean("mostrarRendimiento") ?: false,
            mostrarWatchlist = getBoolean("mostrarWatchlist") ?: true,
            avisarWatchlist = getBoolean("avisarWatchlist") ?: true,
            tesis = (get("tesis") as? Map<String, String>).orEmpty(),
            watchlist = (get("watchlist") as? List<String>).orEmpty(),
            novedades = (get("novedades") as? List<Map<String, Any?>>).orEmpty().mapNotNull { it.aNovedad() },
            privacidadVista = getBoolean("privacidadVista") ?: false
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.aEstadisticas(): EstadisticasAmigo? {
        if (!exists()) return null
        return EstadisticasAmigo(
            nivel = NivelPrivacidad.desdeId(getString("nivel")),
            composicion = (get("composicion") as? List<Map<String, Any?>>).orEmpty().mapNotNull {
                val cripto = it["cripto"] as? String ?: return@mapNotNull null
                PorcentajeCripto(cripto, (it["porcentaje"] as? Number)?.toInt() ?: 0)
            },
            estilo = EstiloInversor.desdeId(getString("estilo")),
            mesesMedios = getLong("mesesMedios")?.toInt(),
            rachaSemanas = getLong("rachaSemanas")?.toInt() ?: 0,
            semanas = (get("semanas") as? List<Boolean>).orEmpty(),
            diaHabitual = getLong("diaHabitual")?.toInt(),
            inicioRacha = getLong("inicioRacha"),
            rendimiento = getDouble("rendimiento"),
            tesis = (get("tesis") as? Map<String, String>).orEmpty(),
            watchlist = get("watchlist") as? List<String>,
            novedades = (get("novedades") as? List<Map<String, Any?>>).orEmpty().mapNotNull { it.aNovedad() }
        )
    }

    private fun Map<String, Any?>.aNovedad(): Novedad? {
        val tipo = this["tipo"] as? String ?: return null
        return Novedad(
        tipo = tipo,
        fecha = (this["fecha"] as? Number)?.toLong() ?: 0L,
        cripto = this["cripto"] as? String,
        texto = this["texto"] as? String,
        semanas = (this["semanas"] as? Number)?.toInt(),
        estilo = this["estilo"] as? String
        )
    }

    private fun Novedad.aMapa(): Map<String, Any?> = mapOf(
        "tipo" to tipo, "fecha" to fecha, "cripto" to cripto, "texto" to texto, "semanas" to semanas, "estilo" to estilo
    ).filterValues { it != null }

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
