package com.josemanuel.monera.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.josemanuel.monera.ui.theme.TemaMonera

/**
 * Guarda las preferencias de la app (modo claro u oscuro y el tema elegido) en SharedPreferences.
 * El modo claro es el predeterminado.
 */
class PreferenciasRepository(context: Context) {

    private val prefs = context.getSharedPreferences("preferencias_monera", Context.MODE_PRIVATE)

    private val _modoOscuro = MutableStateFlow(prefs.getBoolean(CLAVE_MODO_OSCURO, false))
    val modoOscuro: StateFlow<Boolean> = _modoOscuro.asStateFlow()

    fun cambiarModoOscuro(activado: Boolean) {
        prefs.edit().putBoolean(CLAVE_MODO_OSCURO, activado).apply()
        _modoOscuro.value = activado
    }

    private val _tema = MutableStateFlow(TemaMonera.desdeId(prefs.getString(CLAVE_TEMA, null)))
    val tema: StateFlow<TemaMonera> = _tema.asStateFlow()

    fun cambiarTema(tema: TemaMonera) {
        prefs.edit().putString(CLAVE_TEMA, tema.name).apply()
        _tema.value = tema
    }

    /** Ocultar los importes (el ojo de Cartera): útil para enseñar la app sin mostrar cuánto tienes. */
    private val _importesOcultos = MutableStateFlow(prefs.getBoolean(CLAVE_OCULTAR, false))
    val importesOcultos: StateFlow<Boolean> = _importesOcultos.asStateFlow()

    fun cambiarImportesOcultos() {
        val nuevo = !_importesOcultos.value
        prefs.edit().putBoolean(CLAVE_OCULTAR, nuevo).apply()
        _importesOcultos.value = nuevo
    }

    /** En Mis activos: false muestra el cambio en 24 h y true el peso de cada activo en la cartera. */
    private val _verPeso = MutableStateFlow(prefs.getBoolean(CLAVE_VER_PESO, false))
    val verPeso: StateFlow<Boolean> = _verPeso.asStateFlow()

    fun cambiarVerPeso() {
        val nuevo = !_verPeso.value
        prefs.edit().putBoolean(CLAVE_VER_PESO, nuevo).apply()
        _verPeso.value = nuevo
    }

    /** Hasta cuándo ha visto esta cuenta los avisos de sus alertas. La primera vez se apunta ahora: lo de antes ya pasó. */
    fun alertasVistas(uid: String): Long {
        val clave = CLAVE_ALERTAS_VISTAS + uid
        if (!prefs.contains(clave)) guardarAlertasVistas(uid, System.currentTimeMillis())
        return prefs.getLong(clave, 0)
    }

    fun guardarAlertasVistas(uid: String, hasta: Long) = prefs.edit().putLong(CLAVE_ALERTAS_VISTAS + uid, hasta).apply()

    fun olvidarAlertasVistas(uid: String) = prefs.edit().remove(CLAVE_ALERTAS_VISTAS + uid).apply()

    private companion object {
        const val CLAVE_ALERTAS_VISTAS = "alertas_vistas_"
        const val CLAVE_OCULTAR = "ocultar_importes"
        const val CLAVE_VER_PESO = "ver_peso"
        const val CLAVE_MODO_OSCURO = "modo_oscuro"
        const val CLAVE_TEMA = "tema"
    }
}
