package com.josemanuel.monera.app

import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
import com.google.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.Source
import com.josemanuel.monera.data.amigos.ResumenRepository
import com.josemanuel.monera.data.borrarDatosDeCuenta
import com.josemanuel.monera.data.BaseCuenta
import com.josemanuel.monera.data.AccionesCuenta
import com.josemanuel.monera.data.DatosAcceso
import com.josemanuel.monera.data.LONGITUD_CONTRASENA
import com.josemanuel.monera.data.ResultadoCuenta
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseNetworkException
import dev.gitlive.firebase.FirebaseTooManyRequestsException
import dev.gitlive.firebase.auth.EmailAuthProvider
import dev.gitlive.firebase.auth.FirebaseAuthException
import dev.gitlive.firebase.auth.FirebaseAuthInvalidCredentialsException
import dev.gitlive.firebase.auth.FirebaseAuthInvalidUserException
import dev.gitlive.firebase.auth.FirebaseAuthRecentLoginRequiredException
import dev.gitlive.firebase.auth.FirebaseAuthUserCollisionException
import dev.gitlive.firebase.auth.FirebaseAuthWeakPasswordException
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException

/** Un fallo de la ventana de Google que ya trae el texto para la persona. */
internal class ErrorGoogle(mensaje: String) : Exception(mensaje)

/** Abre la ventana de Google y entra con la cuenta elegida (la crea si es nueva). false si se cancela. */
internal expect suspend fun entrarEnFirebaseConGoogle(): Boolean

/** Vuelve a pedir la cuenta de Google de quien ya tiene la sesión abierta, para confirmar que es ella. false si se cancela. */
internal expect suspend fun confirmarConGoogle(usuario: FirebaseUser): Boolean

/**
 * Crea la cuenta en Firebase y le manda el correo de confirmación. El nombre, el usuario y el avatar se piden
 * después de confirmarlo, en el formulario de perfil.
 */
suspend fun registrar(email: String, contrasena: String): ResultadoCuenta = intentar {
    val usuario = Firebase.auth.createUserWithEmailAndPassword(email.trim(), contrasena).user
    // La cuenta ya existe aunque este correo falle: se puede volver a pedir en la pantalla siguiente
    intentar { usuario?.sendEmailVerification() }
}

suspend fun iniciarSesion(email: String, contrasena: String): ResultadoCuenta = intentar {
    Firebase.auth.signInWithEmailAndPassword(email.trim(), contrasena)
}

/** Cómo entra en su cuenta quien tiene la sesión abierta, según lo último que se sabe. */
internal fun datosAcceso(): DatosAcceso? = Firebase.auth.currentUser?.let { usuario ->
    val proveedores = usuario.providerData.map { it.providerId }
    DatosAcceso(
        correo = usuario.email.orEmpty(),
        verificado = usuario.isEmailVerified,
        conContrasena = "password" in proveedores,
        conGoogle = "google.com" in proveedores
    )
}

/** Las acciones de la cuenta con el SDK multiplataforma, para el iPhone y la web. */
object CuentaFirebase : AccionesCuenta {
    override suspend fun entrarConGoogle(): ResultadoCuenta? {
        var hecho = false
        val resultado = intentar { hecho = entrarEnFirebaseConGoogle() }
        return resultado.takeIf { hecho || it is ResultadoCuenta.Error }
    }

    override suspend fun enviarCambioContrasena(correo: String): ResultadoCuenta = intentar {
        try {
            Firebase.auth.sendPasswordResetEmail(correo.trim())
        } catch (_: FirebaseAuthInvalidUserException) {
            // No hay cuenta con ese correo: no se cuenta, para que nadie pueda averiguar quién usa Monera
        }
    }

    override suspend fun enviarVerificacion(): ResultadoCuenta = intentar {
        Firebase.auth.currentUser?.sendEmailVerification()
    }

    override suspend fun actualizar(): DatosAcceso? {
        val usuario = Firebase.auth.currentUser ?: return null
        val antes = usuario.isEmailVerified
        val resultado = intentar {
            usuario.reload()
            // El token guardado aún dice que el correo está sin confirmar
            if (!antes && Firebase.auth.currentUser?.isEmailVerified == true) Firebase.auth.currentUser?.getIdToken(true)
        }
        return if (resultado == ResultadoCuenta.Correcto) datosAcceso() else null
    }

    override suspend fun cambiarCorreo(nuevo: String, contrasena: String?): ResultadoCuenta? =
        trasConfirmar(contrasena) { usuario -> intentar { usuario.verifyBeforeUpdateEmail(nuevo.trim()) } }

    override suspend fun eliminarCuenta(contrasena: String?): ResultadoCuenta? = trasConfirmar(contrasena) { usuario ->
        // Desde aquí se termina aunque se cierre la pantalla: a medias quedaría una cuenta sin datos
        withContext(NonCancellable) {
            intentar {
                borrarDatosDeCuenta(usuario.uid, BaseCuentaFirestore)
                ResumenRepository(almacenResumenes(), { usuario.uid }).olvidar(usuario.uid)
                olvidarAlertasVistas(usuario.uid)
                usuario.delete()
            }
        }
    }

    /** Lo delicado pide antes la contraseña, o la cuenta de Google si es null. Devuelve null si se cancela. */
    private suspend fun trasConfirmar(contrasena: String?, accion: suspend (FirebaseUser) -> ResultadoCuenta): ResultadoCuenta? {
        val usuario = Firebase.auth.currentUser ?: return ResultadoCuenta.Error("Vuelve a iniciar sesión")
        var confirmado = false
        val identidad = intentar {
            if (contrasena == null) confirmado = confirmarConGoogle(usuario)
            else {
                usuario.reauthenticate(EmailAuthProvider.credential(usuario.email.orEmpty(), contrasena))
                confirmado = true
            }
        }
        if (identidad is ResultadoCuenta.Error) {
            return if (identidad.mensaje == CREDENCIALES) ResultadoCuenta.Error("La contraseña no es correcta") else identidad
        }
        if (!confirmado) return null
        return accion(usuario)
    }
}

/** Cuánto se espera al servidor en cada paso del borrado: sin red, Firestore no contesta nunca. */
private const val ESPERA_BORRADO_MS = 20_000L

private object BaseCuentaFirestore : BaseCuenta {
    override suspend fun ids(coleccion: String, campo: String?, valor: String?): List<String> = esperar {
        val todos = Firebase.firestore.collection(coleccion)
        val consulta = if (campo == null) todos else todos.where { campo equalTo valor }
        consulta.get(Source.SERVER).documents.map { it.id }
    }

    override suspend fun borrar(rutas: List<String>) = esperar {
        val lote = Firebase.firestore.batch()
        rutas.forEach { lote.delete(Firebase.firestore.document(it)) }
        lote.commit()
    }

    private suspend fun <T> esperar(accion: suspend () -> T): T =
        withTimeoutOrNull(ESPERA_BORRADO_MS) { Respuesta(accion()) }?.valor ?: throw SinRespuesta()

    private class Respuesta<T>(val valor: T)
}

private class SinRespuesta : Exception()

private suspend fun intentar(accion: suspend () -> Unit): ResultadoCuenta = try {
    accion()
    ResultadoCuenta.Correcto
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    ResultadoCuenta.Error(mensajeErrorCuenta(e))
}

private const val CREDENCIALES = "Correo o contraseña incorrectos"
private const val GENERICO = "No se ha podido completar. Inténtalo de nuevo"
private const val DEBIL = "La contraseña debe ser $LONGITUD_CONTRASENA"

/** Los mismos mensajes que CuentaRepository de Android. */
internal fun mensajeErrorCuenta(e: Exception): String = when (e) {
    is ErrorGoogle -> e.message ?: GENERICO
    is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo"
    is FirebaseAuthWeakPasswordException -> DEBIL
    is FirebaseAuthRecentLoginRequiredException -> "Por seguridad, cierra sesión y vuelve a entrar antes de hacerlo"
    is SinRespuesta, is FirebaseNetworkException -> "No hay conexión a internet. Inténtalo de nuevo"
    is FirebaseTooManyRequestsException -> "Demasiados intentos. Espera un momento"
    is FirebaseAuthException -> when (e.errorCode) {
        "ERROR_USER_MISMATCH" -> "Esa no es la cuenta de Google con la que entras"
        "ERROR_USER_DISABLED" -> "Esta cuenta está desactivada"
        "ERROR_USER_TOKEN_EXPIRED", "ERROR_INVALID_USER_TOKEN" -> "Tu sesión ha caducado. Vuelve a entrar"
        "ERROR_PASSWORD_DOES_NOT_MEET_REQUIREMENTS" -> DEBIL
        "ERROR_INVALID_EMAIL", "ERROR_INVALID_NEW_EMAIL", "ERROR_INVALID_RECIPIENT_EMAIL" -> "El correo no es válido"
        else -> if (e is FirebaseAuthInvalidUserException || e is FirebaseAuthInvalidCredentialsException) CREDENCIALES else GENERICO
    }
    is FirebaseFirestoreException ->
        if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) "No hay conexión a internet. Inténtalo de nuevo" else GENERICO
    else -> GENERICO
}
