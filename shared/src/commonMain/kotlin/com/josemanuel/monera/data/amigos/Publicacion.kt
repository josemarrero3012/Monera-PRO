package com.josemanuel.monera.data.amigos

import kotlin.math.floor

// Lo que cada móvil publica en estadisticas/{uid} para tus amigos. Lo usan Android y el iPhone, así los dos
// suben exactamente lo mismo y la deduplicación (no escribir si no ha cambiado nada) funciona entre ambos.

/** Hitos de la racha (cada 4 semanas) y cambios de estilo que pasan a Novedades al publicar. */
fun novedadesAlPublicar(config: ConfigAmigos, calculadas: EstadisticasCalculadas, ahora: Long): List<Novedad> {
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
    return nuevas
}

/** Los campos de estadisticas/{uid} según tu nivel de privacidad (sin «actualizado», que pone el servidor). */
fun construirPublicacion(config: ConfigAmigos, c: EstadisticasCalculadas): Map<String, Any?> {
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
    // Una cifra decimal, con el medio hacia arriba (como Math.round)
    if (config.mostrarRendimiento) base["rendimiento"] = c.rendimiento?.let { floor(it * 10 + 0.5) / 10.0 }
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

/** Una novedad como mapa de Firestore, sin los campos vacíos. */
fun Novedad.aMapa(): Map<String, Any?> = mapOf(
    "tipo" to tipo, "fecha" to fecha, "cripto" to cripto, "texto" to texto, "semanas" to semanas, "estilo" to estilo
).filterValues { it != null }
