package com.josemanuel.monera.app

/** Tema elegido en este iPhone (como en Android, es una preferencia del móvil, no de la cuenta). */
expect fun temaGuardado(): String?

expect fun guardarTema(id: String)

/** Modo oscuro elegido en el perfil; null si aún no se ha tocado (se sigue al sistema). */
expect fun modoOscuroGuardado(): Boolean?

expect fun guardarModoOscuro(activo: Boolean)

/** Dónde guarda el iPhone los resúmenes semanales de cada cuenta (como SharedPreferences en Android). */
expect fun almacenResumenes(): com.josemanuel.monera.data.amigos.AlmacenResumenes
