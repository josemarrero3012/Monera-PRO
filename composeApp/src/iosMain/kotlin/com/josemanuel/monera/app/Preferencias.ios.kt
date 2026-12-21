package com.josemanuel.monera.app

import platform.Foundation.NSUserDefaults

private const val CLAVE_TEMA = "tema"
private const val CLAVE_MODO_OSCURO = "modoOscuro"

actual fun temaGuardado(): String? = NSUserDefaults.standardUserDefaults.stringForKey(CLAVE_TEMA)

actual fun guardarTema(id: String) = NSUserDefaults.standardUserDefaults.setObject(id, forKey = CLAVE_TEMA)

actual fun modoOscuroGuardado(): Boolean? = NSUserDefaults.standardUserDefaults.let { preferencias ->
    if (preferencias.objectForKey(CLAVE_MODO_OSCURO) == null) null else preferencias.boolForKey(CLAVE_MODO_OSCURO)
}

actual fun guardarModoOscuro(activo: Boolean) = NSUserDefaults.standardUserDefaults.setBool(activo, forKey = CLAVE_MODO_OSCURO)
