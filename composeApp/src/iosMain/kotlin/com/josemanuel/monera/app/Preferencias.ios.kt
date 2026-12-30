package com.josemanuel.monera.app

import platform.Foundation.NSUserDefaults

private const val CLAVE_TEMA = "tema"
private const val CLAVE_MODO_OSCURO = "modoOscuro"
private const val CLAVE_OCULTAR = "importesOcultos"
private const val CLAVE_VER_PESO = "verPeso"

actual fun temaGuardado(): String? = NSUserDefaults.standardUserDefaults.stringForKey(CLAVE_TEMA)

actual fun guardarTema(id: String) = NSUserDefaults.standardUserDefaults.setObject(id, forKey = CLAVE_TEMA)

actual fun modoOscuroGuardado(): Boolean? = NSUserDefaults.standardUserDefaults.let { preferencias ->
    if (preferencias.objectForKey(CLAVE_MODO_OSCURO) == null) null else preferencias.boolForKey(CLAVE_MODO_OSCURO)
}

actual fun guardarModoOscuro(activo: Boolean) = NSUserDefaults.standardUserDefaults.setBool(activo, forKey = CLAVE_MODO_OSCURO)

actual fun importesOcultosGuardados(): Boolean = NSUserDefaults.standardUserDefaults.boolForKey(CLAVE_OCULTAR)

actual fun guardarImportesOcultos(ocultos: Boolean) = NSUserDefaults.standardUserDefaults.setBool(ocultos, forKey = CLAVE_OCULTAR)

actual fun verPesoGuardado(): Boolean = NSUserDefaults.standardUserDefaults.boolForKey(CLAVE_VER_PESO)

actual fun guardarVerPeso(verPeso: Boolean) = NSUserDefaults.standardUserDefaults.setBool(verPeso, forKey = CLAVE_VER_PESO)

actual fun alertasVistas(uid: String): Long? = NSUserDefaults.standardUserDefaults.stringForKey("alertasVistas.$uid")?.toLongOrNull()

actual fun guardarAlertasVistas(uid: String, hasta: Long) =
    NSUserDefaults.standardUserDefaults.setObject(hasta.toString(), forKey = "alertasVistas.$uid")

actual fun olvidarAlertasVistas(uid: String) = NSUserDefaults.standardUserDefaults.removeObjectForKey("alertasVistas.$uid")

/** Resúmenes en NSUserDefaults, con claves propias (resumenes_monera.*) para no mezclarse con otras preferencias. */
actual fun almacenResumenes(): com.josemanuel.monera.data.amigos.AlmacenResumenes =
    object : com.josemanuel.monera.data.amigos.AlmacenResumenes {
        private val preferencias = NSUserDefaults.standardUserDefaults
        override fun leer(clave: String): String? = preferencias.stringForKey("resumenes_monera.$clave")
        override fun escribir(clave: String, valor: String) = preferencias.setObject(valor, forKey = "resumenes_monera.$clave")
        override fun borrar(clave: String) = preferencias.removeObjectForKey("resumenes_monera.$clave")
    }

actual fun textoPreciosGuardados(): String? = NSUserDefaults.standardUserDefaults.stringForKey("precios")

actual fun guardarTextoPrecios(texto: String) = NSUserDefaults.standardUserDefaults.setObject(texto, forKey = "precios")
