package com.josemanuel.monera.app

/** Tema elegido en este iPhone (como en Android, es una preferencia del móvil, no de la cuenta). */
expect fun temaGuardado(): String?

expect fun guardarTema(id: String)

/** Modo oscuro elegido en el perfil; null si aún no se ha tocado (se sigue al sistema). */
expect fun modoOscuroGuardado(): Boolean?

expect fun guardarModoOscuro(activo: Boolean)

/** Si se han ocultado los importes con el ojo de Cartera (preferencia del móvil, como en Android). */
expect fun importesOcultosGuardados(): Boolean

expect fun guardarImportesOcultos(ocultos: Boolean)

/** Dónde guarda el iPhone los resúmenes semanales de cada cuenta (como SharedPreferences en Android). */
expect fun almacenResumenes(): com.josemanuel.monera.data.amigos.AlmacenResumenes

/** true si la lista de la Cartera enseña el peso de cada activo en lugar de su cambio en 24 h. */
expect fun verPesoGuardado(): Boolean

expect fun guardarVerPeso(verPeso: Boolean)

/** Hasta cuándo ha visto esta cuenta los avisos de sus alertas en este dispositivo; null si nunca se ha apuntado. */
expect fun alertasVistas(uid: String): Long?

expect fun guardarAlertasVistas(uid: String, hasta: Long)

expect fun olvidarAlertasVistas(uid: String)

/** La última copia de los precios de mercado en este dispositivo (ver PreciosGuardados). */
expect fun textoPreciosGuardados(): String?

expect fun guardarTextoPrecios(texto: String)
