package com.josemanuel.monera.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Dónde se guardan los cambios aún sin resolver, por cuenta, para que sobrevivan al cierre de la app
 * (B1). Solo los guarda el móvil: no van a la copia de seguridad (ver backup_rules) y cada cuenta tiene su clave.
 */
interface AlmacenCambios {
    fun leer(uid: String): List<CambioOperacion>
    fun escribir(uid: String, cambios: Collection<CambioOperacion>)
}

class AlmacenCambiosPreferencias(context: Context) : AlmacenCambios {
    private val prefs = context.getSharedPreferences("cambios_monera", Context.MODE_PRIVATE)

    override fun leer(uid: String): List<CambioOperacion> = CodecCambios.decodificar(prefs.getString(clave(uid), null))

    override fun escribir(uid: String, cambios: Collection<CambioOperacion>) {
        prefs.edit().apply {
            if (cambios.isEmpty()) remove(clave(uid)) else putString(clave(uid), CodecCambios.codificar(cambios))
        }.apply()
    }

    private fun clave(uid: String) = "cambios_$uid"
}

/** Paso a texto y vuelta. Un texto dañado o de otra versión se ignora en lugar de romper la app. */
object CodecCambios {
    private val gson = Gson()
    private val tipo = object : TypeToken<List<CambioOperacion>>() {}.type

    fun codificar(cambios: Collection<CambioOperacion>): String = gson.toJson(cambios.toList(), tipo)

    fun decodificar(texto: String?): List<CambioOperacion> {
        if (texto.isNullOrBlank()) return emptyList()
        val leidos: List<CambioOperacion?> = runCatching { gson.fromJson<List<CambioOperacion?>>(texto, tipo) }.getOrNull() ?: return emptyList()
        // Gson no respeta la nulabilidad de Kotlin: se descarta lo que venga incompleto
        @Suppress("SENSELESS_COMPARISON", "USELESS_ELVIS")
        return leidos.filterNotNull().filter {
            it.tipo != null && it.estado != null && it.operacion != null && it.operacion.nombreCriptomoneda != null
        }
    }
}
