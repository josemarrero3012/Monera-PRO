package com.josemanuel.monera.viewmodel

/** Cómo acabó un guardado, para avisar con la verdad (B1). Igual en Android y en iOS. */
enum class ResultadoGuardado {
    /** El servidor lo aceptó. */
    SUBIDO,
    /** Está en el móvil y se subirá solo cuando haya conexión. */
    EN_EL_MOVIL,
    /** El servidor no lo aceptó (o no hay sesión). Queda en «No se ha guardado» para reintentar. */
    RECHAZADO
}
