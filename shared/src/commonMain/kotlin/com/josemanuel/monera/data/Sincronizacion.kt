package com.josemanuel.monera.data

/*
 * B1 · Escritura recuperable. Firestore aplica cada cambio en el móvil al momento y lo sube cuando puede;
 * si el servidor lo rechaza, el cambio desaparece sin más. Aquí se lleva la cuenta de cada cambio
 * hasta saber cómo acaba, para enseñarlo y no perder lo que escribió el usuario.
 * Funciones puras: el repositorio de Android (y el de iOS) solo les pasan lo que ven en Firestore.
 */

enum class TipoCambio { GUARDAR, BORRAR }

enum class EstadoCambio { PENDIENTE, RECHAZADO }

/** Estado de una operación tal como se enseña: subida, esperando al servidor o rechazada. */
enum class EstadoSync { CONFIRMADA, PENDIENTE, RECHAZADA }

/** Estado de la lectura de una lista de la cuenta. */
enum class EstadoCarga {
    /** Aún no se sabe qué hay: no se debe decir «no tienes operaciones». */
    CARGANDO,
    /** Lista conocida (puede estar vacía de verdad). */
    LISTA,
    /** No se pudo leer y no hay copia en el móvil. */
    ERROR
}

/**
 * Un cambio hecho por el usuario y aún sin resolver.
 * [operacion] es lo que quería guardar (el borrador) o lo que quería borrar; [anterior], lo que había antes
 * (null en un alta), para poder enseñarlo o recuperarlo.
 */
data class CambioOperacion(
    val tipo: TipoCambio,
    val operacion: OperacionEntity,
    val anterior: OperacionEntity? = null,
    val estado: EstadoCambio = EstadoCambio.PENDIENTE,
    val motivo: String? = null,
    val instante: Long = 0
) {
    val id: String get() = operacion.id
}

const val MOTIVO_SIN_CONFIRMAR = "El servidor no lo ha aceptado"

/** B4: otro móvil (o una versión antigua de la app) cambió la operación antes; reintentar guarda la tuya encima. */
const val MOTIVO_CONFLICTO = "Se cambió en otro dispositivo"

/**
 * Concilia los cambios pendientes con una lectura **del servidor** (no de la caché).
 * [servidor] son las operaciones de esa lectura por id y [conEscrituraLocal], los ids que Firestore marca
 * con cambios locales aún sin subir. Sirve sobre todo tras cerrar la app: entonces se pierde el aviso
 * de Firestore y solo queda comparar lo guardado con lo que hay en el servidor.
 *
 * - Un cambio con escritura local en curso sigue pendiente.
 * - Guardar: si el servidor tiene exactamente lo guardado, está confirmado y se olvida; si tiene otra cosa
 *   o nada, se rechazó (o lo cambió otro dispositivo) y queda rechazado con su borrador.
 * - Borrar: si ya no está, confirmado; si sigue, rechazado.
 * - Los rechazados se quedan hasta que el usuario decide (reintentar o descartar).
 */
fun conciliar(
    cambios: Map<String, CambioOperacion>,
    servidor: Map<String, OperacionEntity>,
    conEscrituraLocal: Set<String>
): Map<String, CambioOperacion> = cambios.mapNotNull { (id, cambio) ->
    when {
        cambio.estado == EstadoCambio.RECHAZADO -> id to cambio
        id in conEscrituraLocal -> id to cambio
        cambio.tipo == TipoCambio.GUARDAR && servidor[id] == cambio.operacion -> null
        cambio.tipo == TipoCambio.BORRAR && id !in servidor -> null
        else -> id to cambio.copy(estado = EstadoCambio.RECHAZADO, motivo = cambio.motivo ?: MOTIVO_SIN_CONFIRMAR)
    }
}.toMap()

/** Estado visible de cada operación que no está simplemente confirmada. */
fun estadosSync(cambios: Map<String, CambioOperacion>, conEscrituraLocal: Set<String>): Map<String, EstadoSync> {
    val estados = conEscrituraLocal.associateWith { EstadoSync.PENDIENTE }.toMutableMap()
    for ((id, cambio) in cambios) {
        estados[id] = if (cambio.estado == EstadoCambio.RECHAZADO) EstadoSync.RECHAZADA else EstadoSync.PENDIENTE
    }
    return estados
}

/** Registra un cambio nuevo; sustituye al anterior del mismo id (el último intento es el que cuenta). */
fun Map<String, CambioOperacion>.registrar(cambio: CambioOperacion): Map<String, CambioOperacion> = this + (cambio.id to cambio)

private fun CambioOperacion.mismoIntento(otro: CambioOperacion) =
    tipo == otro.tipo && operacion == otro.operacion && anterior == otro.anterior && instante == otro.instante

/** El servidor aceptó [cambio]: se olvida, salvo que ya haya otro intento más nuevo para el mismo id. */
fun Map<String, CambioOperacion>.confirmar(cambio: CambioOperacion): Map<String, CambioOperacion> {
    val actual = this[cambio.id] ?: return this
    return if (actual.mismoIntento(cambio)) this - cambio.id else this
}

/**
 * El servidor rechazó [cambio]: queda rechazado con su borrador, también si ya se había dado por bueno.
 * Si entretanto hay otro intento más nuevo para el mismo id, manda ese.
 */
fun Map<String, CambioOperacion>.rechazar(cambio: CambioOperacion, motivo: String): Map<String, CambioOperacion> {
    val actual = this[cambio.id]
    if (actual != null && !actual.mismoIntento(cambio)) return this
    return this + (cambio.id to cambio.copy(estado = EstadoCambio.RECHAZADO, motivo = motivo))
}

/**
 * Cómo se lee una lista de la cuenta. Una caché vacía no demuestra que no haya nada:
 * hasta que responda el servidor (o haya datos en la copia) se sigue cargando.
 */
fun estadoCarga(desdeCache: Boolean, vacia: Boolean): EstadoCarga =
    if (!desdeCache || !vacia) EstadoCarga.LISTA else EstadoCarga.CARGANDO
