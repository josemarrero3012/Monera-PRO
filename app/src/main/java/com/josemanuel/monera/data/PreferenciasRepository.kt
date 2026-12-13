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

    private companion object {
        const val CLAVE_MODO_OSCURO = "modo_oscuro"
        const val CLAVE_TEMA = "tema"
    }
}
