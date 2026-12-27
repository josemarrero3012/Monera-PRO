package com.josemanuel.monera.app

import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.estadoCarga

/** Stakings de la cuenta en usuarios/{uid}/staking, con los mismos campos y filtros que Android. */
fun stakingsDe(uid: String): Flow<List<Staking>> =
    Firebase.firestore.collection("usuarios").document(uid).collection("staking").snapshots.deLaSesion(uid)
        // Una caché vacía no demuestra que no tengas staking: se espera al servidor, como en Android
        .filter { estadoCarga(it.metadata.isFromCache, it.documents.isEmpty()) == EstadoCarga.LISTA }
        .map { snap -> snap.documents.mapNotNull { it.aStaking() }.sortedByDescending { it.fechaInicio } }

private fun DocumentSnapshot.aStaking(): Staking? {
    fun doble(campo: String): Double? = if (!contains(campo)) null
        else runCatching { get<Double?>(campo) }.getOrNull() ?: runCatching { get<Long?>(campo) }.getOrNull()?.toDouble()
    fun largo(campo: String): Long? = if (!contains(campo)) null
        else runCatching { get<Long?>(campo) }.getOrNull() ?: runCatching { get<Double?>(campo) }.getOrNull()?.toLong()
    fun texto(campo: String): String? = if (!contains(campo)) null else runCatching { get<String?>(campo) }.getOrNull()
    fun logico(campo: String): Boolean? = if (!contains(campo)) null else runCatching { get<Boolean?>(campo) }.getOrNull()

    val tipo = runCatching { TipoStaking.valueOf(texto("tipo").orEmpty()) }.getOrNull() ?: return null
    return Staking(
        id = id,
        tipo = tipo,
        cripto = texto("cripto"),
        netuid = largo("netuid")?.toInt(),
        nombreSubnet = texto("nombreSubnet"),
        idCoinGecko = texto("idCoinGecko"),
        cantidad = doble("cantidad")?.takeIf { it.isFinite() && it > 0 } ?: return null,
        plataforma = texto("plataforma"),
        fechaInicio = largo("fechaInicio") ?: return null,
        salidaCartera = doble("salidaCartera")?.takeIf { it.isFinite() && it >= 0 } ?: 0.0,
        taoAportados = doble("taoAportados")?.takeIf { it.isFinite() && it >= 0 },
        fechaRetiro = largo("fechaRetiro"),
        cantidadRecibida = doble("cantidadRecibida")?.takeIf { it.isFinite() && it >= 0 },
        devueltoACartera = logico("devueltoACartera") ?: false
    )
}
