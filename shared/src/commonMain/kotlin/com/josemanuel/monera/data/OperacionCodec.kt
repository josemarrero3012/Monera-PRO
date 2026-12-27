package com.josemanuel.monera.data

/**
 * Cómo se guarda una operación en Firestore (B4), igual en Android y en iOS.
 *
 * Lee los dos esquemas: los documentos antiguos (id numérico, sin revisión ni fecha de alta) y los nuevos
 * (cualquier id, con [OperacionEntity.revision] y [OperacionEntity.creada]). No hace falta migrar nada:
 * un documento antiguo se lee tal cual y pasa al esquema nuevo la próxima vez que se edita.
 */
object OperacionCodec {
    /** Versión del esquema que escribe esta app. Los documentos antiguos no llevan el campo (versión 1). */
    const val VERSION = 2

    fun codificar(operacion: OperacionEntity): Map<String, Any> = mapOf(
        "nombreCriptomoneda" to operacion.nombreCriptomoneda,
        "importeEuros" to operacion.importeEuros,
        "precioUnidad" to operacion.precioUnidad,
        "fecha" to operacion.fecha,
        "esVenta" to operacion.esVenta,
        "totalUnidades" to operacion.totalUnidades,
        "esSaldoInicial" to operacion.esSaldoInicial,
        "precioMedioConocido" to operacion.precioMedioConocido,
        "comisionEuros" to operacion.comisionEuros,
        // La nota solo se guarda si hay texto (Firestore no admite null en un mapa de Any)
        "nota" to (operacion.nota ?: ""),
        "revision" to operacion.revision,
        "creada" to operacion.creada,
        "version" to VERSION
    )

    /** null si al documento le falta algo imprescindible o tiene una cifra imposible. */
    fun decodificar(id: String, datos: Map<String, Any?>): OperacionEntity? {
        if (id.isBlank()) return null
        fun cifra(campo: String): Double? = (datos[campo] as? Number)?.toDouble()?.takeIf { it.isFinite() && it >= 0 }
        fun entero(campo: String): Long? = when (val v = datos[campo]) {
            is Long -> v
            is Int -> v.toLong()
            is Double -> v.takeIf { it.isFinite() && it == kotlin.math.floor(it) }?.toLong()
            else -> null
        }
        return OperacionEntity(
            id = id,
            nombreCriptomoneda = datos["nombreCriptomoneda"] as? String ?: return null,
            importeEuros = cifra("importeEuros") ?: return null,
            precioUnidad = cifra("precioUnidad") ?: return null,
            fecha = entero("fecha") ?: return null,
            esVenta = datos["esVenta"] as? Boolean ?: false,
            totalUnidades = cifra("totalUnidades") ?: return null,
            esSaldoInicial = datos["esSaldoInicial"] as? Boolean ?: false,
            precioMedioConocido = datos["precioMedioConocido"] as? Boolean ?: true,
            // Campos del rediseño: las operaciones de antes no los tienen y se leen como 0 y sin nota
            comisionEuros = if (datos["comisionEuros"] == null) 0.0 else cifra("comisionEuros") ?: return null,
            nota = (datos["nota"] as? String)?.takeIf { it.isNotBlank() },
            revision = entero("revision")?.takeIf { it >= 0 } ?: 0,
            creada = entero("creada")?.takeIf { it >= 0 } ?: 0
        )
    }

    /**
     * Lo que se escribe al guardar: la revisión siguiente a la que hay ahora ([actual], la que ve este móvil)
     * y, en un alta, la fecha de alta. Si otro móvil ya guardó esa revisión, las reglas rechazan esta escritura.
     */
    fun siguiente(operacion: OperacionEntity, actual: OperacionEntity?, ahora: Long): OperacionEntity = operacion.copy(
        revision = (actual?.revision ?: 0) + 1,
        creada = actual?.creada?.takeIf { it > 0 } ?: operacion.creada.takeIf { it > 0 } ?: if (actual == null) ahora else 0
    )

    /** true si guardar [operacion] no cambiaría nada de lo que ya hay: una segunda pulsación, o un reintento de algo que sí llegó. */
    fun yaGuardada(operacion: OperacionEntity, actual: OperacionEntity?): Boolean =
        actual != null && actual.revision > 0 && operacion.copy(revision = actual.revision, creada = actual.creada) == actual
}
