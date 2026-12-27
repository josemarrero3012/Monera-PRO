package com.josemanuel.monera.app

import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.EstadoAlerta
import com.josemanuel.monera.data.nuevoIdOperacion
import com.josemanuel.monera.data.doble
import com.josemanuel.monera.data.textoExacto
import com.google.firebase.serialization.updateData
import kotlinx.coroutines.tasks.await
import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.viewmodel.ResultadoGuardado
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.Timestamp
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable

private fun alertas(uid: String) = Firebase.firestore.collection("usuarios").document(uid).collection("alertas")

/** Alertas de la cuenta en usuarios/{uid}/alertas, leídas con Alerta.desdeMapa como en Android. */
fun alertasDe(uid: String): Flow<List<Alerta>> = alertas(uid).snapshots.deLaSesion(uid)
    .map { snap -> snap.documents.mapNotNull { it.aAlerta() }.sortedByDescending { it.creada } }

private fun DocumentSnapshot.aAlerta(): Alerta? {
    fun texto(campo: String): String? = if (!contains(campo)) null else runCatching { get<String?>(campo) }.getOrNull()
    fun numero(campo: String): Any? = if (!contains(campo)) null
        else runCatching { get<Long?>(campo) }.getOrNull()
            ?: runCatching { get<Double?>(campo) }.getOrNull()
            ?: runCatching { get<String?>(campo) }.getOrNull()
    // El backend puede guardar el último aviso como Timestamp de Firestore: se pasa a milisegundos
    fun instante(campo: String): Long? = if (!contains(campo)) null
        else runCatching { get<Long?>(campo) }.getOrNull()
            ?: runCatching { get<Double?>(campo) }.getOrNull()?.toLong()
            ?: runCatching { get<Timestamp?>(campo) }.getOrNull()?.let { it.seconds * 1000 + it.nanoseconds / 1_000_000 }
    val campos = mapOf(
        "tipo" to texto("tipo"),
        "direccion" to texto("direccion"),
        "umbral" to numero("umbral"),
        "estado" to texto("estado"),
        "moneda" to texto("moneda"),
        "nombre" to texto("nombre"),
        "cripto" to texto("cripto"),
        "unaVez" to (if (contains("unaVez")) runCatching { get<Boolean?>("unaVez") }.getOrNull() else null),
        "porcentaje" to numero("porcentaje"),
        "precioReferencia" to numero("precioReferencia"),
        "objetivo" to numero("objetivo"),
        "posiciones" to (if (contains("posiciones")) runCatching { get<Map<String, String>?>("posiciones") }.getOrNull() else null),
        "stakingId" to texto("stakingId"),
        "netuid" to numero("netuid"),
        "creada" to instante("creada"),
        "ultimoAviso" to instante("ultimoAviso"),
        "envio" to texto("envio"),
        "envioMoviles" to numero("envioMoviles")
    )
    return Alerta.desdeMapa(id, campos)
}

/** Los campos de Alerta.aMapa(); los que faltan no se escriben (se guarda con merge, como Android). */
@Serializable
internal data class DocumentoAlerta(
    val tipo: String,
    val direccion: String,
    val umbral: String,
    val umbralNum: Double,
    val estado: String,
    val unaVez: Boolean,
    val nombre: String,
    val creada: Long,
    val moneda: String? = null,
    val cripto: String? = null,
    val porcentaje: String? = null,
    val precioReferencia: String? = null,
    val objetivo: String? = null,
    val posiciones: Map<String, String>? = null,
    val stakingId: String? = null,
    val netuid: Long? = null
) {
    companion object {
        @Suppress("UNCHECKED_CAST")
        fun de(alerta: Alerta): DocumentoAlerta {
            val m = alerta.aMapa()
            return DocumentoAlerta(
                tipo = m["tipo"] as String,
                direccion = m["direccion"] as String,
                umbral = m["umbral"] as String,
                umbralNum = m["umbralNum"] as Double,
                estado = m["estado"] as String,
                unaVez = m["unaVez"] as Boolean,
                nombre = m["nombre"] as String,
                creada = (m["creada"] as Number).toLong(),
                moneda = m["moneda"] as String?,
                cripto = m["cripto"] as String?,
                porcentaje = m["porcentaje"] as String?,
                precioReferencia = m["precioReferencia"] as String?,
                objetivo = m["objetivo"] as String?,
                posiciones = m["posiciones"] as Map<String, String>?,
                stakingId = m["stakingId"] as String?,
                netuid = (m["netuid"] as Number?)?.toLong()
            )
        }
    }
}

private suspend fun conEsperaAlerta(escritura: suspend () -> Unit): ResultadoGuardado = try {
    withTimeout(3_000L) { escritura() }
    ResultadoGuardado.SUBIDO
} catch (e: TimeoutCancellationException) {
    guardadoSinRed()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    ResultadoGuardado.RECHAZADO
}

/** Crea la alerta, o guarda los cambios de una existente sin tocar lo que escribe el backend (merge). */
suspend fun guardarAlerta(uid: String, alerta: Alerta): ResultadoGuardado {
    val id = alerta.id.ifEmpty { nuevoIdOperacion() }
    val creada = if (alerta.creada == 0L) ahoraMs() else alerta.creada
    return conEsperaAlerta {
        alertas(uid).document(id).set(DocumentoAlerta.de(alerta.copy(creada = creada)), merge = true) { encodeDefaults = false }
    }
}

/** Activa (también una que ya avisó) o pausa una alerta. */
suspend fun activarAlerta(uid: String, id: String, activa: Boolean): ResultadoGuardado = conEsperaAlerta {
    alertas(uid).document(id).update(*arrayOf<Pair<String, Any?>>("estado" to (if (activa) EstadoAlerta.ACTIVA.name else EstadoAlerta.PAUSADA.name)))
}

suspend fun eliminarAlerta(uid: String, id: String): ResultadoGuardado = conEsperaAlerta { alertas(uid).document(id).delete() }

/**
 * Guarda los valores recalculados de una alerta que depende de tus datos (precio medio, staking, cartera), como
 * AlertasRepository.recalcular de Android: solo esos campos, y las posiciones se sustituyen enteras.
 */
suspend fun recalcularAlerta(uid: String, alerta: Alerta) {
    if (alerta.id.isEmpty()) return
    val campos = buildMap<String, Any?> {
        put("umbral", alerta.umbral.textoExacto())
        put("umbralNum", alerta.umbral.doble())
        if (alerta.posiciones.isNotEmpty()) put("posiciones", alerta.posiciones.mapValues { it.value.textoExacto() })
        if (alerta.estado == EstadoAlerta.PAUSADA) put("estado", EstadoAlerta.PAUSADA.name)
    }
    Firebase.firestore.compat.collection("usuarios").document(uid).collection("alertas").document(alerta.id)
        .updateData(campos).await()
}
