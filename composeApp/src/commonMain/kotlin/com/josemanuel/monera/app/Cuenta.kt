package com.josemanuel.monera.app

import com.josemanuel.monera.data.ResultadoCuenta
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseNetworkException
import dev.gitlive.firebase.auth.FirebaseAuthException
import dev.gitlive.firebase.auth.FirebaseAuthInvalidCredentialsException
import dev.gitlive.firebase.auth.FirebaseAuthInvalidUserException
import dev.gitlive.firebase.auth.FirebaseAuthUserCollisionException
import dev.gitlive.firebase.auth.FirebaseAuthWeakPasswordException
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException

private const val LONGITUD_MINIMA = 6

/** Como android.util.Patterns.EMAIL_ADDRESS, que usa Android para validar el correo al registrarse. */
private val CORREO = Regex(
    "[a-zA-Z0-9+._%\\-]{1,256}@[a-zA-Z0-9][a-zA-Z0-9\\-]{0,64}(\\.[a-zA-Z0-9][a-zA-Z0-9\\-]{0,25})+"
)

/** Lo que comprueba CuentaViewModel.registrar de Android antes de crear la cuenta; null si todo está bien. */
fun errorRegistro(email: String, contrasena: String, repetir: String): String? = when {
    !CORREO.matches(email.trim()) -> "El correo no es válido"
    contrasena.length < LONGITUD_MINIMA -> "La contraseña debe tener al menos $LONGITUD_MINIMA caracteres"
    contrasena != repetir -> "Las contraseñas no coinciden"
    else -> null
}

/** Crea la cuenta en Firebase. El nombre, el usuario y el avatar se piden después, en el formulario de perfil. */
suspend fun registrar(email: String, contrasena: String): ResultadoCuenta = try {
    Firebase.auth.createUserWithEmailAndPassword(email.trim(), contrasena)
    ResultadoCuenta.Correcto
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    ResultadoCuenta.Error(mensajeErrorCuenta(e))
}

/** Los mismos mensajes que CuentaRepository de Android. */
internal fun mensajeErrorCuenta(e: Exception): String = when (e) {
    is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo"
    is FirebaseAuthWeakPasswordException -> "La contraseña es demasiado débil"
    is FirebaseAuthInvalidUserException,
    is FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos"
    is FirebaseNetworkException -> "No hay conexión a internet. Inténtalo de nuevo"
    is FirebaseAuthException ->
        if (e.errorCode == "ERROR_TOO_MANY_REQUESTS") "Demasiados intentos. Espera un momento"
        else "No se ha podido completar. Inténtalo de nuevo"
    else -> "No se ha podido completar. Inténtalo de nuevo"
}
