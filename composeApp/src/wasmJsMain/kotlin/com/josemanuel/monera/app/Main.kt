@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.josemanuel.monera.ui.theme.cargarFuentes
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.initialize
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** La configuración web de Firebase, con los mismos nombres que da la consola. */
@Serializable
private data class ConfigFirebase(
    val apiKey: String,
    val appId: String,
    val projectId: String,
    val authDomain: String? = null,
    val storageBucket: String? = null,
    val messagingSenderId: String? = null,
    /** Solo para probar en local: usa los emuladores de Firebase de este ordenador en vez del servidor. */
    val emulador: Boolean = false
)

private val json = Json { ignoreUnknownKeys = true }

private fun direccionBase(): String = js("document.baseURI")
private fun origen(): String = js("location.origin")
private fun quitarCarga() { js("document.getElementById('carga')?.remove()") }
private fun avisarFallo() { js("document.body.classList.add('fallo')") }

/**
 * Un firebase-config.json junto a la página (en local, sin versionar) o, ya publicada, el que Firebase Hosting
 * sirve solo en /__/firebase/init.json.
 */
private suspend fun configuracionFirebase(): ConfigFirebase {
    val cliente = HttpClient { expectSuccess = true }
    val sitios = listOf(direccionBase().substringBeforeLast('/') + "/firebase-config.json", origen() + "/__/firebase/init.json")
    return cliente.use {
        sitios.firstNotNullOfOrNull { sitio ->
            runCatching { json.decodeFromString<ConfigFirebase>(cliente.get(sitio).bodyAsText()) }.getOrNull()
        } ?: error("No se ha encontrado la configuración de Firebase")
    }
}

private fun iniciarFirebase(config: ConfigFirebase) {
    Firebase.initialize(
        context = null,
        options = FirebaseOptions(
            applicationId = config.appId,
            apiKey = config.apiKey,
            projectId = config.projectId,
            authDomain = config.authDomain,
            storageBucket = config.storageBucket,
            gcmSenderId = config.messagingSenderId
        )
    )
    if (config.emulador) {
        Firebase.auth.useEmulator("localhost", 9099)
        Firebase.firestore.useEmulator("localhost", 8080)
    }
}

/** Punto de entrada de la app web: descarga fuentes y configuración, y después pinta la misma app que el iPhone. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    MainScope().launch {
        try {
            // A la vez que las fuentes; el fallo se guarda para contarlo aquí en vez de cortar esa otra descarga
            val config = async { runCatching { configuracionFirebase() } }
            cargarFuentes()
            iniciarFirebase(config.await().getOrThrow())
        } catch (fallo: Throwable) {
            println("Monera no ha podido arrancar: ${fallo.message}")
            avisarFallo()
            return@launch
        }
        quitarCarga()
        ComposeViewport("app") { AppMonera() }
    }
}
