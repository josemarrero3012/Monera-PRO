package com.josemanuel.monera.data.amigos

import kotlin.math.floor

// Lo que cada móvil publica en estadisticas/{uid} para tus amigos. Lo usan Android y el iPhone, así los dos
// suben exactamente lo mismo y la deduplicación (no escribir si no ha cambiado nada) funciona entre ambos.

/** Los campos de estadisticas/{uid} según tu nivel de privacidad (sin «actualizado», que pone el servidor). */
fun construirPublicacion(config: ConfigAmigos, c: EstadisticasCalculadas): Map<String, Any?> {
    val base = mutableMapOf<String, Any?>("nivel" to config.nivel.id)
    if (config.nivel == NivelPrivacidad.PRIVADO) return base
    base["composicion"] = c.composicion.map { mapOf("cripto" to it.cripto, "porcentaje" to it.porcentaje) }
    if (config.nivel == NivelPrivacidad.COMPOSICION) return base

    base["mesesMedios"] = c.mesesMedios
    // Una cifra decimal, con el medio hacia arriba (como Math.round)
    if (config.mostrarRendimiento) base["rendimiento"] = c.rendimiento?.let { floor(it * 10 + 0.5) / 10.0 }
    // Solo las tesis de criptos que aún tiene
    val enCartera = c.composicion.map { it.cripto }.toSet()
    base["tesis"] = config.tesis.filter { it.key in enCartera && it.value.isNotBlank() }
    if (config.mostrarWatchlist) base["watchlist"] = config.watchlist
    base["novedades"] = config.novedades
        .filter { it.fecha > 0 && it.tipo in Novedad.TIPOS }
        .filter { it.tipo != Novedad.WATCHLIST || (config.mostrarWatchlist && config.avisarWatchlist) }
        .filter { it.tipo != Novedad.TESIS || (it.cripto in enCartera && config.tesis[it.cripto] == it.texto) }
        .map { it.aMapa() }
    return base
}

/** Una novedad como mapa de Firestore, sin los campos vacíos. */
fun Novedad.aMapa(): Map<String, Any?> = mapOf(
    "tipo" to tipo, "fecha" to fecha, "cripto" to cripto, "texto" to texto
).filterValues { it != null }
