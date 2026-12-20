package com.josemanuel.monera.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Datos del usuario con la sesión abierta. [uid] es el identificador estable de la cuenta en Firebase. */
data class Usuario(val uid: String, val nombre: String, val email: String)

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

    /** uid de la cuenta con la sesión abierta ahora mismo, o null. Se lee de Firebase en cada llamada. */
    fun uidActual(): String? = auth.currentUser?.uid

    /** Crea la cuenta. El nombre, el usuario y el avatar se piden después, en el formulario de perfil. */
    suspend fun registrar(email: String, contrasena: String): ResultadoCuenta =
        ejecutar {
            auth.createUserWithEmailAndPassword(email.trim(), contrasena).esperar()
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

    private fun FirebaseUser.aUsuario() = Usuario(uid = uid, nombre = displayName.orEmpty(), email = email.orEmpty())

    private companion object {
        const val ERROR_GENERICO = "No se ha podido completar. Inténtalo de nuevo"
    }
}
