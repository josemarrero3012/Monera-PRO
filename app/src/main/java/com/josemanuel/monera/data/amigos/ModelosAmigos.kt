package com.josemanuel.monera.data.amigos

import android.graphics.Bitmap
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.Perfil

/** Qué ven tus amigos de tu cartera. Nunca se comparten importes en euros ni cantidades. */
enum class NivelPrivacidad(val id: String, val titulo: String, val descripcion: String) {
    VISIBLE("visible", "Perfil visible", "Composición, estilo inversor, racha, tesis y watchlist."),
    COMPOSICION("composicion", "Solo composición", "Solo el donut con el % de cada cripto."),
    PRIVADO("privado", "Privado", "Seguís siendo amigos, pero no ven nada.");

    companion object {
        fun desdeId(id: String?): NivelPrivacidad = entries.find { it.id == id } ?: VISIBLE
    }
}

enum class EstiloInversor(val id: String, val etiqueta: String) {
    HOLDER("holder", "Holder"),
    ACTIVO("activo", "Activo");

    companion object {
        fun desdeId(id: String?): EstiloInversor? = entries.find { it.id == id }
    }
}

/** Algo que un amigo ha hecho y que aparece en Novedades (nunca importes). */
data class Novedad(
    val tipo: String,
    val fecha: Long,
    val cripto: String? = null,
    val texto: String? = null,
    val semanas: Int? = null,
    val estilo: String? = null
) {
    companion object {
        const val WATCHLIST = "watchlist"
        const val TESIS = "tesis"
        const val RACHA = "racha"
        const val ESTILO = "estilo"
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
    val estilo: EstiloInversor?,
    val mesesMedios: Int?,
    val rachaSemanas: Int,
    val semanas: List<Boolean>,
    val diaHabitual: Int?,
    val inicioRacha: Long?,
    val rendimiento: Double?
)

/** Lo que un amigo comparte contigo (estadisticas/{uid}). Lo que no comparte llega a null. */
data class EstadisticasAmigo(
    val nivel: NivelPrivacidad,
    val composicion: List<PorcentajeCripto> = emptyList(),
    val estilo: EstiloInversor? = null,
    val mesesMedios: Int? = null,
    val rachaSemanas: Int = 0,
    val semanas: List<Boolean> = emptyList(),
    val diaHabitual: Int? = null,
    val inicioRacha: Long? = null,
    val rendimiento: Double? = null,
    val tesis: Map<String, String> = emptyMap(),
    val watchlist: List<String>? = null,
    val novedades: List<Novedad> = emptyList()
)

data class Amigo(
    val uid: String,
    val perfil: Perfil?,
    val foto: Bitmap? = null,
    val desde: Long? = null,
    val estadisticas: EstadisticasAmigo? = null
) {
    val nombre: String get() = perfil?.nombreCompleto?.ifBlank { null } ?: perfil?.usuario?.let { "@$it" } ?: "Amigo"
    val nombreCorto: String get() = perfil?.nombre?.ifBlank { null } ?: nombre
}

data class Solicitud(val uid: String, val perfil: Perfil?, val foto: Bitmap? = null)

enum class Relacion { NINGUNA, AMIGO, ENVIADA, RECIBIDA, TU }

data class UsuarioEncontrado(val uid: String, val perfil: Perfil, val foto: Bitmap?, val relacion: Relacion)
