package com.josemanuel.monera.data.amigos

/**
 * Qué campos de estadisticas/{uid} puede ver un amigo con cada configuración. Sirve para retirar al momento lo
 * que deja de estar autorizado, sin esperar a recalcular la cartera (que necesita precios de mercado).
 */
object Retirada {

    private val CAMPOS_VISIBLE = setOf(
        "composicion", "estilo", "mesesMedios", "rachaSemanas", "semanas", "diaHabitual", "inicioRacha", "tesis"
    )

    /** Campos autorizados. «nivel» siempre lo está: es lo que indica a los amigos que no hay nada más. */
    fun camposPermitidos(config: ConfigAmigos): Set<String> = when (config.nivel) {
        NivelPrivacidad.PRIVADO -> setOf("nivel")
        NivelPrivacidad.COMPOSICION -> setOf("nivel", "composicion")
        NivelPrivacidad.VISIBLE -> buildSet {
            add("nivel")
            addAll(CAMPOS_VISIBLE)
            add("novedades")
            if (config.mostrarRendimiento) add("rendimiento")
            if (config.mostrarWatchlist) add("watchlist")
        }
    }

    /**
     * Campos que hay que borrar ya al pasar de [antes] a [despues]. Vacío si el cambio no restringe nada.
     * Además de los campos que dejan de estar autorizados, se retiran las tesis si se ha quitado alguna,
     * y las novedades si dejan de poder incluir la watchlist o una tesis quitada: se vuelven a publicar
     * filtradas en cuanto haya precios.
     */
    fun camposARetirar(antes: ConfigAmigos, despues: ConfigAmigos): Set<String> {
        val permitidos = camposPermitidos(despues)
        val retirar = (camposPermitidos(antes) - permitidos).toMutableSet()
        val tesisQuitada = antes.tesis.any { (cripto, texto) -> texto.isNotBlank() && despues.tesis[cripto].isNullOrBlank() }
        if (tesisQuitada) retirar += setOf("tesis", "novedades")
        val watchlistEnNovedades = { c: ConfigAmigos -> c.mostrarWatchlist && c.avisarWatchlist }
        if (watchlistEnNovedades(antes) && !watchlistEnNovedades(despues)) retirar += "novedades"
        return retirar - "nivel"
    }
}

/**
 * Los ajustes tras el cambio de [antes] a [despues], con lo que tus amigos deberían ver anotado en Novedades
 * (criptos nuevas en la watchlist y tesis nuevas o cambiadas). Lo usan Android y el iPhone.
 */
fun conNovedadesDelCambio(antes: ConfigAmigos, despues: ConfigAmigos, ahora: Long): ConfigAmigos {
    val nuevas = mutableListOf<Novedad>()
    (despues.watchlist - antes.watchlist.toSet()).forEach { nuevas += Novedad(Novedad.WATCHLIST, ahora, cripto = it) }
    despues.tesis.forEach { (cripto, texto) ->
        if (texto.isNotBlank() && antes.tesis[cripto] != texto) nuevas += Novedad(Novedad.TESIS, ahora, cripto, texto)
    }
    if (nuevas.isEmpty()) return despues
    return despues.copy(novedades = recortarNovedades(despues.novedades.filterNot { n ->
        nuevas.any { it.tipo == n.tipo && it.cripto == n.cripto }
    } + nuevas, ahora))
}

/** Novedades de los últimos 30 días (15 como mucho), sin perder el último estilo, que sirve para detectar cambios. */
fun recortarNovedades(novedades: List<Novedad>, ahora: Long): List<Novedad> {
    val ultimoEstilo = novedades.lastOrNull { it.tipo == Novedad.ESTILO }
    val recientes = novedades.filter { it.fecha >= ahora - 30L * 24 * 60 * 60 * 1000 }.takeLast(15)
    return if (ultimoEstilo != null && ultimoEstilo !in recientes) listOf(ultimoEstilo) + recientes else recientes
}
