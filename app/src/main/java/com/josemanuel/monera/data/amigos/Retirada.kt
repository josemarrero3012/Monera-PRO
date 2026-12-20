package com.josemanuel.monera.data.amigos

/**
 * Qué campos de estadisticas/{uid} puede ver un amigo con cada configuración. Sirve para retirar al momento lo
 * que deja de estar autorizado, sin esperar a recalcular la cartera (que necesita precios de mercado).
 */
internal object Retirada {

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
