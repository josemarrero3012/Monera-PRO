package com.josemanuel.monera.data

/** Documentos por lote: Firestore admite 500 escrituras juntas. */
private const val MAXIMO_LOTE = 450

/** Lo que cuelga de usuarios/{uid} y solo es de esa cuenta. Las amistades van aparte: también están en el otro lado. */
private val COLECCIONES_PROPIAS = listOf("operaciones", "staking", "alertas", "dispositivos", "privado")

/** Cómo lee y borra cada app en Firestore. Siempre contra el servidor: sin red falla y no se da nada por borrado. */
interface BaseCuenta {
    /** Los id de los documentos de [coleccion]; con [campo], solo los que valen [valor] en ese campo. */
    suspend fun ids(coleccion: String, campo: String? = null, valor: String? = null): List<String>

    /** Borra a la vez los documentos de [rutas]: todos o ninguno. */
    suspend fun borrar(rutas: List<String>)
}

/**
 * Borra todo lo que Monera guarda de [uid]. Lo último es la ficha, junto con lo que ven los demás: si algo falla antes,
 * la cuenta sigue entera a la vista de su dueño y se puede volver a intentar.
 */
suspend fun borrarDatosDeCuenta(uid: String, base: BaseCuenta) {
    val propios = COLECCIONES_PROPIAS.flatMap { c -> base.ids("usuarios/$uid/$c").map { "usuarios/$uid/$c/$it" } }
    val contacto = base.ids("contacto", "uid", uid).map { "contacto/$it" }
    val amistades = base.ids("usuarios/$uid/amigos").flatMap { listOf("usuarios/$it/amigos/$uid", "usuarios/$uid/amigos/$it") }
    val solicitudes = (base.ids("solicitudes", "de", uid) + base.ids("solicitudes", "para", uid)).map { "solicitudes/$it" }
    val nombres = base.ids("nombresUsuario", "uid", uid).map { "nombresUsuario/$it" }
    val ficha = listOf("estadisticas/$uid", "configAmigos/$uid", "fotosPerfil/$uid") + nombres + "usuarios/$uid"
    (propios + contacto + amistades + solicitudes + ficha).distinct().chunked(MAXIMO_LOTE).forEach { base.borrar(it) }
}
