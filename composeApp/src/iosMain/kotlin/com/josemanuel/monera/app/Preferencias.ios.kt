package com.josemanuel.monera.app

import platform.Foundation.NSUserDefaults

private const val CLAVE_TEMA = "tema"

actual fun temaGuardado(): String? = NSUserDefaults.standardUserDefaults.stringForKey(CLAVE_TEMA)

actual fun guardarTema(id: String) = NSUserDefaults.standardUserDefaults.setObject(id, forKey = CLAVE_TEMA)
