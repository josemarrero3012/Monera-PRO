package com.josemanuel.monera.data.alertas

import com.josemanuel.monera.data.Decimal
import com.josemanuel.monera.data.doble

/** Si con el valor de ahora la alerta ya se cumple: avisará en cuanto se revise. null si no se sabe el valor. */
fun Alerta.yaSeCumple(actual: Double?): Boolean? {
    if (actual == null || !actual.isFinite()) return null
    // Las de staking se comparan con el valor de toda la posición, que es lo que se enseña
    val meta = (if (tipo == TipoAlerta.STAKING || tipo == TipoAlerta.CARTERA) objetivo ?: umbral else umbral).doble()
    return if (direccion == DireccionAlerta.ARRIBA) actual >= meta else actual <= meta
}

/** Si las dos vigilan lo mismo y avisarían a la vez: tener las dos solo duplicaría el aviso. */
fun Alerta.vigilaLoMismoQue(otra: Alerta): Boolean =
    tipo == otra.tipo && moneda == otra.moneda && stakingId == otra.stakingId && when (tipo) {
        // El precio medio y la dirección se recalculan solos: basta con que sea la misma cripto
        TipoAlerta.PRECIO_MEDIO -> true
        TipoAlerta.CARTERA, TipoAlerta.STAKING -> direccion == otra.direccion && iguales(objetivo, otra.objetivo)
        TipoAlerta.PRECIO, TipoAlerta.VARIACION -> direccion == otra.direccion && iguales(umbral, otra.umbral)
    }

/** Con compareTo, porque 60000 y 60000.00 son el mismo importe pero no el mismo objeto. */
private fun iguales(a: Decimal?, b: Decimal?): Boolean = if (a == null || b == null) a == b else a.compareTo(b) == 0

/** Las alertas que han avisado después de [vistoHasta], de la más reciente a la más antigua. */
fun avisosSinVer(alertas: List<Alerta>, vistoHasta: Long): List<Alerta> =
    alertas.filter { (it.ultimoAviso ?: 0) > vistoHasta }.sortedByDescending { it.ultimoAviso }

/**
 * La alerta tal como se puede volver a guardar tras borrarla: el estado de «ya avisó» solo lo pone el servidor, así que
 * la que avisó una vez vuelve en pausa y la repetible, vigilando.
 */
fun Alerta.paraRestaurar(): Alerta = when (estado) {
    EstadoAlerta.AVISADA -> copy(estado = EstadoAlerta.PAUSADA)
    EstadoAlerta.DISPARADA -> copy(estado = EstadoAlerta.ACTIVA)
    EstadoAlerta.ACTIVA, EstadoAlerta.PAUSADA -> this
}
