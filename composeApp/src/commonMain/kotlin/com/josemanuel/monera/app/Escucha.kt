package com.josemanuel.monera.app

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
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
