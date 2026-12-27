package com.josemanuel.monera.data

import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestore
import android.annotation.SuppressLint
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Datos del usuario con la sesión abierta. [uid] es el identificador estable de la cuenta en Firebase. */
data class Usuario(val uid: String, val nombre: String, val email: String)

// ResultadoCuenta es común (:shared, ResultadoCuenta.kt).

/**
 * Cuentas de usuario con Firebase Authentication (Google, o correo y contraseña).
 * Firebase guarda la sesión en el móvil, así que no hay que volver a entrar cada vez que se abre la app.
 */
class CuentaRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    /** Borra lo que este móvil guarda de una cuenta que se acaba de eliminar. */
    private val olvidarEnElMovil: (uid: String) -> Unit = {}
) {

    private val _usuarioActual = MutableStateFlow(auth.currentUser?.aUsuario())

    /** Usuario con la sesión abierta, o null si no hay sesión. */
    val usuarioActual: StateFlow<Usuario?> = _usuarioActual.asStateFlow()

    init {
        // Los correos de la cuenta (confirmar, contraseña nueva, cambio de correo) salen en español
        auth.setLanguageCode("es")
        auth.addAuthStateListener { _usuarioActual.value = it.currentUser?.aUsuario() }
    }

    fun haySesion(): Boolean = auth.currentUser != null

    /** uid de la cuenta con la sesión abierta ahora mismo, o null. Se lee de Firebase en cada llamada. */
    fun uidActual(): String? = auth.currentUser?.uid

    /**
     * Crea la cuenta y le manda el correo de confirmación. El nombre, el usuario y el avatar se piden después de
     * confirmarlo, en el formulario de perfil.
     */
    suspend fun registrar(email: String, contrasena: String): ResultadoCuenta =
        ejecutar {
            auth.createUserWithEmailAndPassword(email.trim(), contrasena).esperar()
            // La cuenta ya existe aunque este correo falle: se puede volver a pedir en la pantalla siguiente
            ejecutar { auth.currentUser?.sendEmailVerification()?.esperar(); ResultadoCuenta.Correcto }
            ResultadoCuenta.Correcto
        }

    suspend fun iniciarSesion(email: String, contrasena: String): ResultadoCuenta =
        ejecutar {
            auth.signInWithEmailAndPassword(email.trim(), contrasena).esperar()
            ResultadoCuenta.Correcto
        }

    fun cerrarSesion() = auth.signOut()

    /** Al salir, para que Android no vuelva a ofrecer la última cuenta de Google sin preguntar. */
    suspend fun olvidarGoogle(contexto: Context) {
        try {
            CredentialManager.create(contexto).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Sin servicios de Google no hay nada que olvidar
        }
    }

    /** Cómo entra en su cuenta quien tiene la sesión abierta, según lo último que se sabe. */
    fun datosAcceso(): DatosAcceso? = auth.currentUser?.let { usuario ->
        val proveedores = usuario.providerData.map { it.providerId }
        DatosAcceso(
            correo = usuario.email.orEmpty(),
            verificado = usuario.isEmailVerified,
            conContrasena = EmailAuthProvider.PROVIDER_ID in proveedores,
            conGoogle = GoogleAuthProvider.PROVIDER_ID in proveedores
        )
    }

    /** Las acciones de la cuenta; [pantalla] es la actividad sobre la que Android abre la hoja de Google. */
    fun acciones(pantalla: Context): AccionesCuenta = object : AccionesCuenta {
        override suspend fun entrarConGoogle(): ResultadoCuenta? = cancelable {
            auth.signInWithCredential(credencialGoogle(pantalla)).esperar()
        }

        override suspend fun enviarCambioContrasena(correo: String): ResultadoCuenta = ejecutar {
            try {
                auth.sendPasswordResetEmail(correo.trim()).esperar()
            } catch (_: FirebaseAuthInvalidUserException) {
                // No hay cuenta con ese correo: no se cuenta, para que nadie pueda averiguar quién usa Monera
            }
            ResultadoCuenta.Correcto
        }

        override suspend fun enviarVerificacion(): ResultadoCuenta = ejecutar {
            auth.currentUser?.sendEmailVerification()?.esperar()
            ResultadoCuenta.Correcto
        }

        override suspend fun actualizar(): DatosAcceso? {
            val usuario = auth.currentUser ?: return null
            val antes = usuario.isEmailVerified
            val resultado = ejecutar {
                usuario.reload().esperar()
                // El token guardado aún dice que el correo está sin confirmar
                if (!antes && auth.currentUser?.isEmailVerified == true) auth.currentUser?.getIdToken(true)?.esperar()
                ResultadoCuenta.Correcto
            }
            return if (resultado == ResultadoCuenta.Correcto) datosAcceso() else null
        }

        override suspend fun cambiarCorreo(nuevo: String, contrasena: String?): ResultadoCuenta? =
            trasConfirmar(contrasena) { usuario ->
                ejecutar {
                    usuario.verifyBeforeUpdateEmail(nuevo.trim()).esperar()
                    ResultadoCuenta.Correcto
                }
            }

        override suspend fun eliminarCuenta(contrasena: String?): ResultadoCuenta? = trasConfirmar(contrasena) { usuario ->
            // Desde aquí se termina aunque se cierre la pantalla: a medias quedaría una cuenta sin datos
            withContext(NonCancellable) {
                ejecutar {
                    borrarDatosDeCuenta(usuario.uid, BaseCuentaFirestore)
                    olvidarEnElMovil(usuario.uid)
                    usuario.delete().esperar()
                    olvidarGoogle(pantalla)
                    ResultadoCuenta.Correcto
                }
            }
        }

        /** Lo delicado pide antes la contraseña, o la cuenta de Google si es null. Devuelve null si se cancela. */
        private suspend fun trasConfirmar(
            contrasena: String?,
            accion: suspend (FirebaseUser) -> ResultadoCuenta
        ): ResultadoCuenta? {
            val usuario = auth.currentUser ?: return ResultadoCuenta.Error("Vuelve a iniciar sesión")
            val identidad = cancelable {
                val credencial = if (contrasena == null) credencialGoogle(pantalla)
                else EmailAuthProvider.getCredential(usuario.email.orEmpty(), contrasena)
                usuario.reauthenticate(credencial).esperar()
            } ?: return null
            if (identidad is ResultadoCuenta.Error) {
                return if (identidad.mensaje == CREDENCIALES) ResultadoCuenta.Error("La contraseña no es correcta") else identidad
            }
            return accion(usuario)
        }
    }

    /** Abre la hoja de cuentas de Google y devuelve la identidad elegida, firmada por Google. */
    // El cliente web solo existe en google-services.json con el acceso con Google activado: se busca por su nombre
    @SuppressLint("DiscouragedApi")
    private suspend fun credencialGoogle(pantalla: Context): AuthCredential {
        val recurso = pantalla.resources.getIdentifier("default_web_client_id", "string", pantalla.packageName)
        if (recurso == 0) throw ErrorGoogle("El acceso con Google aún no está activado en esta versión")
        val peticion = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(pantalla.getString(recurso)).build())
            .build()
        val credencial = try {
            CredentialManager.create(pantalla).getCredential(pantalla, peticion).credential
        } catch (e: NoCredentialException) {
            throw ErrorGoogle("No hay ninguna cuenta de Google en este móvil. Añade una en los ajustes de Android", e)
        } catch (e: GetCredentialCancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            throw ErrorGoogle("Google no ha podido completar el acceso. Inténtalo de nuevo", e)
        }
        if (credencial !is CustomCredential || credencial.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw ErrorGoogle("Google no ha podido completar el acceso. Inténtalo de nuevo")
        }
        return GoogleAuthProvider.getCredential(GoogleIdTokenCredential.createFrom(credencial.data).idToken, null)
    }

    /** Un fallo de Google que ya trae el texto para la persona. */
    private class ErrorGoogle(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa)

    /** Como [ejecutar], pero null si se cierra la hoja de Google sin elegir cuenta. */
    private suspend fun cancelable(accion: suspend () -> Unit): ResultadoCuenta? = try {
        accion()
        ResultadoCuenta.Correcto
    } catch (e: CancellationException) {
        throw e
    } catch (_: GetCredentialCancellationException) {
        null
    } catch (e: Exception) {
        ResultadoCuenta.Error(traducirError(e))
    }

    private suspend fun ejecutar(accion: suspend () -> ResultadoCuenta): ResultadoCuenta =
        try {
            accion()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ResultadoCuenta.Error(traducirError(e))
        }

    /** Los mismos mensajes que mensajeErrorCuenta del iPhone y la web. */
    private fun traducirError(e: Exception): String = when (e) {
        is ErrorGoogle -> e.message ?: ERROR_GENERICO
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
            else -> if (e is FirebaseAuthInvalidUserException || e is FirebaseAuthInvalidCredentialsException) CREDENCIALES else ERROR_GENERICO
        }
        is FirebaseFirestoreException ->
            if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) "No hay conexión a internet. Inténtalo de nuevo" else ERROR_GENERICO
        else -> ERROR_GENERICO
    }

    private fun FirebaseUser.aUsuario() = Usuario(uid = uid, nombre = displayName.orEmpty(), email = email.orEmpty())

    private companion object {
        const val CREDENCIALES = "Correo o contraseña incorrectos"
        const val DEBIL = "La contraseña debe ser $LONGITUD_CONTRASENA"
        const val ERROR_GENERICO = "No se ha podido completar. Inténtalo de nuevo"
    }
}

/** Cuánto se espera al servidor en cada paso del borrado: sin red, Firestore no contesta nunca. */
private const val ESPERA_BORRADO_MS = 20_000L

private object BaseCuentaFirestore : BaseCuenta {
    private val db get() = FirebaseFirestore.getInstance()

    override suspend fun ids(coleccion: String, campo: String?, valor: String?): List<String> {
        val todos = db.collection(coleccion)
        val consulta = if (campo == null) todos else todos.whereEqualTo(campo, valor)
        return conLimite { consulta.get(Source.SERVER).esperar().documents.map { it.id } }
    }

    override suspend fun borrar(rutas: List<String>) = conLimite {
        val lote = db.batch()
        rutas.forEach { lote.delete(db.document(it)) }
        lote.commit().esperar()
        Unit
    }

    private suspend fun <T : Any> conLimite(accion: suspend () -> T): T =
        withTimeoutOrNull(ESPERA_BORRADO_MS) { accion() } ?: throw SinRespuesta()
}

private class SinRespuesta : Exception()
