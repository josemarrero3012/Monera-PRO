@file:OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class)

package com.josemanuel.monera.app

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.AuthCredential
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.GoogleAuthProvider
import dev.gitlive.firebase.auth.auth
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import platform.AuthenticationServices.ASPresentationAnchor
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.AuthenticationServices.ASWebAuthenticationSessionErrorCodeCanceledLogin
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSBundle
import platform.Foundation.NSDictionary
import platform.Foundation.NSURL
import platform.Foundation.dictionaryWithContentsOfFile
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.darwin.NSObject

/*
 * Entrar con Google en el iPhone: la ventana segura de Safari (ASWebAuthenticationSession) con OAuth 2.0 y PKCE, el
 * mismo camino que usa por dentro el SDK de Google. Monera nunca ve la contraseña de Google; recibe un código de un
 * solo uso, lo cambia por la identidad firmada por Google y se la da a Firebase, que comprueba la firma.
 */

internal actual suspend fun entrarEnFirebaseConGoogle(): Boolean {
    val credencial = credencialGoogle(correo = null) ?: return false
    Firebase.auth.signInWithCredential(credencial)
    return true
}

internal actual suspend fun confirmarConGoogle(usuario: FirebaseUser): Boolean {
    val credencial = credencialGoogle(correo = usuario.providerData.firstOrNull { it.providerId == "google.com" }?.email) ?: return false
    usuario.reauthenticate(credencial)
    return true
}

/** La identidad de Google de la cuenta que se elija; null si se cierra la ventana. */
private suspend fun credencialGoogle(correo: String?): AuthCredential? {
    val cliente = clienteGoogle() ?: throw ErrorGoogle("El acceso con Google aún no está activado en esta versión")
    // El esquema es el identificador del cliente al revés: lo reserva Google para esta app
    val esquema = cliente.split('.').reversed().joinToString(".")
    val vuelta = "$esquema:/oauth2redirect"
    val secreto = aleatorio()
    val estado = aleatorio()
    val direccion = URLBuilder("https://accounts.google.com/o/oauth2/v2/auth").apply {
        with(parameters) {
            append("client_id", cliente)
            append("redirect_uri", vuelta)
            append("response_type", "code")
            append("scope", "openid email profile")
            append("code_challenge", sha256(secreto))
            append("code_challenge_method", "S256")
            append("state", estado)
            if (correo != null) append("login_hint", correo) else append("prompt", "select_account")
            append("hl", "es")
        }
    }.buildString()

    val respuesta = Url(abrirVentana(direccion, esquema) ?: return null).parameters
    if (respuesta["error"] == "access_denied") return null
    // Una respuesta que no es de esta petición no vale, aunque traiga un código
    val codigo = respuesta["code"]?.takeIf { respuesta["state"] == estado } ?: throw ErrorGoogle(NO_COMPLETADO)
    val (identidad, acceso) = tokens(cliente, codigo, secreto, vuelta)
    return GoogleAuthProvider.credential(identidad, acceso)
}

private const val NO_COMPLETADO = "Google no ha podido completar el acceso. Inténtalo de nuevo"

/**
 * Cambia el código por la identidad (id_token) y el permiso de acceso (access_token): el SDK de Firebase para iOS
 * exige los dos. Va directo a Google por HTTPS y solo sirve con [secreto].
 */
private suspend fun tokens(cliente: String, codigo: String, secreto: String, vuelta: String): Pair<String, String> {
    val cuerpo = try {
        HttpClient().use { http ->
            val respuesta = http.submitForm(
                "https://oauth2.googleapis.com/token",
                parameters {
                    append("client_id", cliente)
                    append("code", codigo)
                    append("code_verifier", secreto)
                    append("grant_type", "authorization_code")
                    append("redirect_uri", vuelta)
                }
            )
            respuesta.bodyAsText().takeIf { respuesta.status.isSuccess() }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        throw ErrorGoogle("No hay conexión a internet. Inténtalo de nuevo")
    }
    val datos = cuerpo?.let { Json.parseToJsonElement(it).jsonObject } ?: throw ErrorGoogle(NO_COMPLETADO)
    val identidad = datos["id_token"]?.jsonPrimitive?.content ?: throw ErrorGoogle(NO_COMPLETADO)
    val acceso = datos["access_token"]?.jsonPrimitive?.content ?: throw ErrorGoogle(NO_COMPLETADO)
    return identidad to acceso
}

/** CLIENT_ID de GoogleService-Info.plist: Firebase lo pone ahí al activar el acceso con Google. */
private fun clienteGoogle(): String? {
    val fichero = NSBundle.mainBundle.pathForResource("GoogleService-Info", "plist") ?: return null
    return NSDictionary.dictionaryWithContentsOfFile(fichero)?.get("CLIENT_ID") as? String
}

/** Dónde se enseña la ventana. La sesión solo guarda una referencia débil, así que se retiene en [abrirVentana]. */
private class Ancla : NSObject(), ASWebAuthenticationPresentationContextProvidingProtocol {
    override fun presentationAnchorForWebAuthenticationSession(session: ASWebAuthenticationSession): ASPresentationAnchor =
        UIApplication.sharedApplication.keyWindow ?: UIWindow()
}

/** Lo que está abierto ahora; sin una referencia fuerte, iOS cerraría la ventana al momento. */
private var abierta: Pair<ASWebAuthenticationSession, Ancla>? = null

private suspend fun abrirVentana(direccion: String, esquema: String): String? = try {
    suspendCancellableCoroutine { espera ->
        val sesion = ASWebAuthenticationSession(NSURL(string = direccion), esquema) { vuelta, error ->
            if (!espera.isActive) return@ASWebAuthenticationSession
            when {
                vuelta != null -> espera.resume(vuelta.absoluteString)
                error == null || error.code == ASWebAuthenticationSessionErrorCodeCanceledLogin -> espera.resume(null)
                else -> espera.resumeWithException(ErrorGoogle("No se ha podido abrir la ventana de Google"))
            }
        }
        val ancla = Ancla()
        sesion.presentationContextProvider = ancla
        abierta = sesion to ancla
        espera.invokeOnCancellation { sesion.cancel() }
        if (!sesion.start() && espera.isActive) espera.resumeWithException(ErrorGoogle("No se ha podido abrir la ventana de Google"))
    }
} finally {
    abierta = null
}

private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

/** 256 bits del generador seguro del sistema, en texto. */
private fun aleatorio(): String {
    val bytes = ByteArray(32)
    val estado = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, bytes.size.toULong(), it.addressOf(0)) }
    if (estado != errSecSuccess) throw ErrorGoogle(NO_COMPLETADO)
    return base64.encode(bytes)
}

/** El resumen SHA-256 de [texto] que pide PKCE. */
internal fun sha256(texto: String): String {
    val entrada = texto.encodeToByteArray()
    val salida = UByteArray(CC_SHA256_DIGEST_LENGTH)
    entrada.usePinned { e -> salida.usePinned { s -> CC_SHA256(e.addressOf(0), entrada.size.toUInt(), s.addressOf(0)) } }
    return base64.encode(salida.toByteArray())
}
