package com.josemanuel.monera.app

import com.josemanuel.monera.data.OperacionCodec
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.viewmodel.ResultadoGuardado
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable

/** Lo que se espera al servidor antes de decir «guardado en el móvil», como en Android. */
private const val ESPERA_SERVIDOR_MS = 3_000L

/**
 * El documento de una operación tal como lo escribe Android (OperacionCodec.codificar, B4): mismos campos,
 * mismos tipos. Firestore en iOS necesita una clase serializable en lugar del mapa.
 */
@Serializable
internal data class DocumentoOperacion(
    val nombreCriptomoneda: String,
    val importeEuros: Double,
    val precioUnidad: Double,
    val fecha: Long,
    val esVenta: Boolean,
    val totalUnidades: Double,
    val esSaldoInicial: Boolean,
    val precioMedioConocido: Boolean,
    val comisionEuros: Double,
    val nota: String,
    val revision: Long,
    val creada: Long,
    val version: Int
) {
    companion object {
        /** Se construye desde el códec común, para que no se separe de lo que escribe Android. */
        fun de(operacion: OperacionEntity): DocumentoOperacion {
            val m = OperacionCodec.codificar(operacion)
            return DocumentoOperacion(
                nombreCriptomoneda = m.getValue("nombreCriptomoneda") as String,
                importeEuros = m.getValue("importeEuros") as Double,
                precioUnidad = m.getValue("precioUnidad") as Double,
                fecha = m.getValue("fecha") as Long,
                esVenta = m.getValue("esVenta") as Boolean,
                totalUnidades = m.getValue("totalUnidades") as Double,
                esSaldoInicial = m.getValue("esSaldoInicial") as Boolean,
                precioMedioConocido = m.getValue("precioMedioConocido") as Boolean,
                comisionEuros = m.getValue("comisionEuros") as Double,
                nota = m.getValue("nota") as String,
                revision = (m.getValue("revision") as Number).toLong(),
                creada = (m.getValue("creada") as Number).toLong(),
                version = m.getValue("version") as Int
            )
        }
    }
}

/**
 * Guarda la operación revisada en usuarios/{uid}/operaciones/{id} con la revisión siguiente a la que ve
 * este móvil ([actuales]), igual que OperacionRepository en Android. Si el servidor no responde en 3 s,
 * la escritura sigue en el móvil y Firestore la sube sola cuando vuelva la red.
 */
suspend fun guardarOperacion(uid: String, operacion: OperacionEntity, actuales: List<OperacionEntity>): ResultadoGuardado {
    val anterior = actuales.find { it.id == operacion.id }
    if (OperacionCodec.yaGuardada(operacion, anterior)) return ResultadoGuardado.SUBIDO
    val nueva = OperacionCodec.siguiente(operacion, anterior, ahoraMs())
    val documento = Firebase.firestore.collection("usuarios").document(uid).collection("operaciones").document(nueva.id)
    return try {
        withTimeout(ESPERA_SERVIDOR_MS) { documento.set(DocumentoOperacion.de(nueva)) }
        ResultadoGuardado.SUBIDO
    } catch (e: TimeoutCancellationException) {
        guardadoSinRed()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ResultadoGuardado.RECHAZADO
    }
}

/** Borra la operación de usuarios/{uid}/operaciones; sin red, Firestore la borra al volver la conexión. */
suspend fun eliminarOperacion(uid: String, operacion: OperacionEntity): ResultadoGuardado {
    val documento = Firebase.firestore.collection("usuarios").document(uid).collection("operaciones").document(operacion.id)
    return try {
        withTimeout(ESPERA_SERVIDOR_MS) { documento.delete() }
        ResultadoGuardado.SUBIDO
    } catch (e: TimeoutCancellationException) {
        guardadoSinRed()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ResultadoGuardado.RECHAZADO
    }
}
