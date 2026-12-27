package com.josemanuel.monera.app

import com.josemanuel.monera.data.OperacionCodec
import com.josemanuel.monera.data.OperacionEntity
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.estadoCarga

/** Operaciones de la cuenta en usuarios/{uid}/operaciones, leídas con el mismo códec que Android (B4). */
fun operacionesDe(uid: String): Flow<List<OperacionEntity>> =
    Firebase.firestore.collection("usuarios").document(uid).collection("operaciones").snapshots.deLaSesion(uid)
        // Una caché vacía no demuestra que no tengas operaciones: se espera al servidor, como en Android
        .filter { estadoCarga(it.metadata.isFromCache, it.documents.isEmpty()) == EstadoCarga.LISTA }
        .map { snap -> snap.documents.mapNotNull { it.aOperacion() } }

private fun DocumentSnapshot.aOperacion(): OperacionEntity? {
    fun numero(campo: String): Any? = if (!contains(campo)) null
        else runCatching { get<Double?>(campo) }.getOrNull() ?: runCatching { get<Long?>(campo) }.getOrNull()
    fun entero(campo: String): Any? = if (!contains(campo)) null
        else runCatching { get<Long?>(campo) }.getOrNull() ?: runCatching { get<Double?>(campo) }.getOrNull()
    fun texto(campo: String): String? = if (!contains(campo)) null else runCatching { get<String?>(campo) }.getOrNull()
    fun logico(campo: String): Boolean? = if (!contains(campo)) null else runCatching { get<Boolean?>(campo) }.getOrNull()
    val campos = mapOf(
        "nombreCriptomoneda" to texto("nombreCriptomoneda"),
        "importeEuros" to numero("importeEuros"),
        "precioUnidad" to numero("precioUnidad"),
        "fecha" to entero("fecha"),
        "esVenta" to logico("esVenta"),
        "totalUnidades" to numero("totalUnidades"),
        "esSaldoInicial" to logico("esSaldoInicial"),
        "precioMedioConocido" to logico("precioMedioConocido"),
        "comisionEuros" to numero("comisionEuros"),
        "nota" to texto("nota"),
        "revision" to entero("revision"),
        "creada" to entero("creada")
    )
    return OperacionCodec.decodificar(id, campos)
}
