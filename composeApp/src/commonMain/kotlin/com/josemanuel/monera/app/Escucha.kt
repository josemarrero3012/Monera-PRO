package com.josemanuel.monera.app

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

/**
 * Una escucha de Firestore de esta cuenta. Al cerrar sesión, Firestore rechaza las que siguen abiertas; sin capturarlo,
 * ese error cerraba la app en el iPhone. Se queda el último dato que llegó: un error no significa «no hay nada».
 * Si la sesión sigue abierta, se vuelve a escuchar pasado un momento.
 */
internal fun <T> Flow<T>.deLaSesion(uid: String): Flow<T> = mientras { Firebase.auth.currentUser?.uid == uid }

internal fun <T> Flow<T>.mientras(primeraEspera: Long = 2_000, sigue: () -> Boolean): Flow<T> =
    retryWhen { _, intento ->
        if (sigue()) delay(primeraEspera shl intento.toInt().coerceAtMost(5))
        sigue()
    }.catch { }

/**
 * Una lectura que no se fía de una caché vacía y espera a que el servidor la confirme. Hay que abrirla con los cambios
 * de metadatos: si el servidor confirma que no hay nada, los datos no cambian y Firestore no vuelve a avisar sin ellos.
 * Los avisos de más que eso trae, con los mismos datos, no pasan.
 */
internal fun <S, T> confirmada(abrir: (conMetadatos: Boolean) -> Flow<S>, sirve: (S) -> Boolean, leer: (S) -> T): Flow<T> =
    abrir(true).filter(sirve).map(leer).distinctUntilChanged()
