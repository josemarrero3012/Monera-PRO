package com.josemanuel.monera.app

/** Tema elegido en este iPhone (como en Android, es una preferencia del móvil, no de la cuenta). */
expect fun temaGuardado(): String?

expect fun guardarTema(id: String)
