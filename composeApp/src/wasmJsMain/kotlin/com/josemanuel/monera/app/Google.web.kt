@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.app

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.auth.externals.AuthProvider
import dev.gitlive.firebase.auth.externals.OAuthProvider
import dev.gitlive.firebase.auth.externals.signInWithPopup
import dev.gitlive.firebase.auth.js
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.js.Promise
import kotlinx.coroutines.suspendCancellableCoroutine

private fun codigo(error: JsAny): String = js("String((error && error.code) || '')")
private fun elegirCuenta(): JsAny = js("({ prompt: 'select_account' })")
private fun confirmarEnVentana(usuario: JsAny, proveedor: AuthProvider): Promise<JsAny?> = reauthenticateWithPopup(usuario, proveedor)

/** Google en una ventana del navegador. true si se completa y false si se cierra. */
private suspend fun ventana(abrir: (AuthProvider) -> Promise<JsAny?>): Boolean = suspendCancellableCoroutine { espera ->
    val google = OAuthProvider("google.com").apply {
        addScope("email")
        addScope("profile")
        setCustomParameters(elegirCuenta())
    }
    abrir(google).then(
        onFulfilled = { if (espera.isActive) espera.resume(true); null },
        onRejected = { error ->
            if (espera.isActive) when (codigo(error)) {
                "auth/popup-closed-by-user", "auth/cancelled-popup-request", "auth/user-cancelled" -> espera.resume(false)
                "auth/popup-blocked" -> espera.resumeWithException(ErrorGoogle("El navegador ha bloqueado la ventana de Google. Permítela y vuelve a intentarlo"))
                "auth/user-mismatch" -> espera.resumeWithException(ErrorGoogle("Esa no es la cuenta de Google con la que entras"))
                "auth/network-request-failed" -> espera.resumeWithException(ErrorGoogle("No hay conexión a internet. Inténtalo de nuevo"))
                "auth/operation-not-allowed" -> espera.resumeWithException(ErrorGoogle("El acceso con Google aún no está activado"))
                else -> espera.resumeWithException(ErrorGoogle("Google no ha podido completar el acceso. Inténtalo de nuevo"))
            }
            null
        }
    )
}

internal actual suspend fun entrarEnFirebaseConGoogle(): Boolean =
    ventana { signInWithPopup(Firebase.auth.js, it) }

internal actual suspend fun confirmarConGoogle(usuario: FirebaseUser): Boolean =
    ventana { confirmarEnVentana(usuario.js, it) }
