package com.josemanuel.monera.data.amigos

/**
 * Lo único que sale del móvil hacia la IA cuando el usuario la activa (A3 del plan maestro).
 *
 * Se envían porcentajes, composición, estilo, racha, experiencia y objetivo. No salen importes en euros (solo si
 * añadió o retiró dinero, sin cantidad), ni nombres ni identificadores de amigos (pasan a «Amigo 1», «Amigo 2»…),
 * ni el texto de sus tesis. Al volver, los alias se sustituyen otra vez por los nombres en el móvil.
 */
internal object DatosParaIA {

    /** Datos ya acotados y la tabla para deshacer los alias: alias de uid → (uid real, nombre real). */
    data class Preparados(val datos: DatosSemana, val alias: Map<String, Pair<String, String>>)

    private val CITA = Regex(":? «[^»]*»")

    fun preparar(d: DatosSemana): Preparados {
        val alias = linkedMapOf<String, Pair<String, String>>()
        val porUid = mutableMapOf<String, String>()
        val hechos = d.hechosAmigos.map { h ->
            if (h.uid == VARIOS) return@map h.copy(hecho = h.hecho.replace(CITA, ""))
            val id = porUid.getOrPut(h.uid) {
                val n = porUid.size + 1
                "amigo$n".also { alias[it] = h.uid to h.nombre }
            }
            h.copy(uid = id, nombre = nombreAlias(id), hecho = h.hecho.replace(CITA, ""))
        }
        val aportacion = d.aportacion?.takeIf { kotlin.math.abs(it) >= 1 }?.let { if (it > 0) 1.0 else -1.0 }
        return Preparados(
            d.copy(cambioEuros = null, aportacion = aportacion, hechosAmigos = hechos),
            alias
        )
    }

    /** Devuelve los nombres y uids reales y las cifras en euros que no se enviaron. */
    fun restaurar(r: ResumenSemanal, p: Preparados, original: DatosSemana): ResumenSemanal {
        // «Amigo 10» antes que «Amigo 1», para no sustituir a medias
        val cambios = p.alias.entries.sortedByDescending { it.key.length }
        fun texto(t: String) = cambios.fold(t) { acc, (id, real) -> acc.replace(nombreAlias(id), real.second) }
        return r.copy(
            cambioEuros = original.cambioEuros,
            tuSemana = texto(r.tuSemana),
            pregunta = texto(r.pregunta),
            amigos = r.amigos.map { l -> LineaAmigo(l.uid?.let { p.alias[it]?.first ?: it.takeIf { u -> u == VARIOS } }, texto(l.texto)) }
        )
    }

    private fun nombreAlias(id: String) = "Amigo " + id.removePrefix("amigo")

    private const val VARIOS = "varios"
}
