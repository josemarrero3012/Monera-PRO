package com.josemanuel.monera.data.amigos

import com.josemanuel.monera.data.Criptomoneda

enum class NivelPrivacidad(val id: String, val titulo: String, val descripcion: String) {
    VISIBLE("visible", "Perfil visible", "Composición, motivos y criptos que sigues."),
    COMPOSICION("composicion", "Solo composición", "Solo el donut con el % de cada cripto."),
    PRIVADO("privado", "Privado", "Seguís siendo amigos, pero no ven nada.");

    companion object {
        fun desdeId(id: String?): NivelPrivacidad = entries.find { it.id == id } ?: VISIBLE
    }
}

/** Algo que un amigo ha hecho y que aparece en Novedades (nunca importes). */
data class Novedad(
    val tipo: String,
    val fecha: Long,
    val cripto: String? = null,
    val texto: String? = null
) {
    companion object {
        const val WATCHLIST = "watchlist"
        const val TESIS = "tesis"

        /** Los tipos que se enseñan. Versiones anteriores publicaban además rachas y estilos: se ignoran. */
        val TIPOS = setOf(WATCHLIST, TESIS)
    }
}

/**
 * Tus ajustes de Amigos, guardados en Firestore en configAmigos/{uid} (solo los lees tú).
 * [tesis] y [watchlist] usan el nombre del enum [Criptomoneda].
 */
data class ConfigAmigos(
    val nivel: NivelPrivacidad = NivelPrivacidad.VISIBLE,
    val mostrarRendimiento: Boolean = false,
    val mostrarWatchlist: Boolean = true,
    val avisarWatchlist: Boolean = true,
    val tesis: Map<String, String> = emptyMap(),
    val watchlist: List<String> = emptyList(),
    val novedades: List<Novedad> = emptyList(),
    val privacidadVista: Boolean = false
)

data class PorcentajeCripto(val cripto: String, val porcentaje: Int) {
    val criptomoneda: Criptomoneda? get() = Criptomoneda.desdeNombreGuardado(cripto)
}

/** Estadísticas calculadas en el móvil a partir de tus operaciones. Todo en porcentajes. */
data class EstadisticasCalculadas(
    val composicion: List<PorcentajeCripto>,
    val mesesMedios: Int?,
    val rendimiento: Double?
)

/** Lo que un amigo comparte contigo (estadisticas/{uid}). Lo que no comparte llega a null. */
data class EstadisticasAmigo(
    val nivel: NivelPrivacidad,
    val composicion: List<PorcentajeCripto> = emptyList(),
    val mesesMedios: Int? = null,
    val rendimiento: Double? = null,
    val tesis: Map<String, String> = emptyMap(),
    val watchlist: List<String>? = null,
    val novedades: List<Novedad> = emptyList()
)
