package com.josemanuel.monera.data

import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Datos del usuario con la sesión abierta. */
data class Usuario(val nombre: String, val email: String)

/** Resultado de registrarse o iniciar sesión. */
sealed interface ResultadoCuenta {
    data object Correcto : ResultadoCuenta
    data class Error(val mensaje: String) : ResultadoCuenta
}

/**
 * Cuentas de usuario con Firebase Authentication (correo y contraseña).
 * Firebase guarda la sesión en el móvil, así que no hay que volver a entrar cada vez que se abre la app.
 */
class CuentaRepository(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    private val _usuarioActual = MutableStateFlow(auth.currentUser?.aUsuario())

    /** Usuario con la sesión abierta, o null si no hay sesión. */
    val usuarioActual: StateFlow<Usuario?> = _usuarioActual.asStateFlow()

    init {
        auth.addAuthStateListener { _usuarioActual.value = it.currentUser?.aUsuario() }
    }

    fun haySesion(): Boolean = auth.currentUser != null

    suspend fun registrar(nombre: String, email: String, contrasena: String): ResultadoCuenta =
        ejecutar {
            val usuario = auth.createUserWithEmailAndPassword(email.trim(), contrasena).esperar().user
                ?: return@ejecutar ResultadoCuenta.Error(ERROR_GENERICO)
            usuario.updateProfile(
                UserProfileChangeRequest.Builder().setDisplayName(nombre.trim()).build()
            ).esperar()
            // El cambio de nombre no avisa al listener, así que se actualiza a mano
            _usuarioActual.value = usuario.aUsuario()
            ResultadoCuenta.Correcto
        }

    suspend fun iniciarSesion(email: String, contrasena: String): ResultadoCuenta =
        ejecutar {
            auth.signInWithEmailAndPassword(email.trim(), contrasena).esperar()
            ResultadoCuenta.Correcto
        }

    fun cerrarSesion() = auth.signOut()

    private suspend fun ejecutar(accion: suspend () -> ResultadoCuenta): ResultadoCuenta =
        try {
            accion()
        } catch (e: Exception) {
            ResultadoCuenta.Error(traducirError(e))
        }

    private fun traducirError(e: Exception): String = when (e) {
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo"
        is FirebaseAuthWeakPasswordException -> "La contraseña es demasiado débil"
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos"
        is FirebaseNetworkException -> "No hay conexión a internet. Inténtalo de nuevo"
        is FirebaseAuthException ->
            if (e.errorCode == "ERROR_TOO_MANY_REQUESTS") "Demasiados intentos. Espera un momento"
            else ERROR_GENERICO
        else -> ERROR_GENERICO
    }

    private fun FirebaseUser.aUsuario() = Usuario(nombre = displayName.orEmpty(), email = email.orEmpty())

    private companion object {
        const val ERROR_GENERICO = "No se ha podido completar. Inténtalo de nuevo"
    }
}

/** Espera a que termine una tarea de Firebase sin bloquear el hilo principal. */
private suspend fun <T> Task<T>.esperar(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { tarea ->
        val error = tarea.exception
        if (error != null) cont.resumeWithException(error)
        else if (tarea.isCanceled) cont.cancel()
        else cont.resume(tarea.result)
    }
}
