package com.josemanuel.monera.app

import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.nuevoIdOperacion
import com.josemanuel.monera.viewmodel.ResultadoGuardado
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable

private const val ESPERA_STAKING_MS = 3_000L

/**
 * El documento de un staking tal como lo escribe Android (StakingRepository.aMapa): los campos opcionales
 * que faltan no se escriben (por eso valen null por defecto y se guarda sin valores por defecto).
 */
@Serializable
internal data class DocumentoStaking(
    val tipo: String,
    val cantidad: Double,
    val fechaInicio: Long,
    val salidaCartera: Double,
    val devueltoACartera: Boolean,
    val cripto: String? = null,
    val netuid: Long? = null,
    val nombreSubnet: String? = null,
    val idCoinGecko: String? = null,
    val plataforma: String? = null,
    val taoAportados: Double? = null,
    val fechaRetiro: Long? = null,
    val cantidadRecibida: Double? = null
) {
    companion object {
        fun de(s: Staking) = DocumentoStaking(
            tipo = s.tipo.name,
            cantidad = s.cantidad,
            fechaInicio = s.fechaInicio,
            salidaCartera = s.salidaCartera,
            devueltoACartera = s.devueltoACartera,
            cripto = s.cripto,
            netuid = s.netuid?.toLong(),
            nombreSubnet = s.nombreSubnet,
            idCoinGecko = s.idCoinGecko,
            plataforma = s.plataforma,
            taoAportados = s.taoAportados,
            fechaRetiro = s.fechaRetiro,
            cantidadRecibida = s.cantidadRecibida
        )
    }
}

private fun stakingDoc(uid: String, id: String) =
    Firebase.firestore.collection("usuarios").document(uid).collection("staking").document(id)

/** Espera la respuesta del servidor como mucho 3 s; sin red, Firestore lo sube solo al volver la conexión. */
private suspend fun conEspera(escritura: suspend () -> Unit): ResultadoGuardado = try {
    withTimeout(ESPERA_STAKING_MS) { escritura() }
    ResultadoGuardado.SUBIDO
} catch (e: TimeoutCancellationException) {
    ResultadoGuardado.EN_EL_MOVIL
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    ResultadoGuardado.RECHAZADO
}

/** Crea (sin id) o reemplaza un staking en usuarios/{uid}/staking/{id}, como StakingRepository.guardar. */
suspend fun guardarStaking(uid: String, staking: Staking): ResultadoGuardado {
    val id = staking.id.ifEmpty { nuevoIdOperacion() }
    return conEspera { stakingDoc(uid, id).set(DocumentoStaking.de(staking)) { encodeDefaults = false } }
}

/** Marca un staking como retirado: se reescribe entero con la fecha, lo recibido y si vuelve a la cartera. */
suspend fun retirarStaking(uid: String, staking: Staking, fecha: Long, recibida: Double?, devolver: Boolean): ResultadoGuardado =
    guardarStaking(uid, staking.copy(fechaRetiro = fecha, cantidadRecibida = recibida, devueltoACartera = devolver))

suspend fun eliminarStaking(uid: String, id: String): ResultadoGuardado = conEspera { stakingDoc(uid, id).delete() }
