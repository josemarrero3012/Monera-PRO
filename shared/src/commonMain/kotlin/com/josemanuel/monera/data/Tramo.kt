package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.earn.precioStakingEn
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Un tramo cualquiera de tu historia: desde el instante [desde], incluido, hasta [hasta], también incluido.
 * Sin [hasta] llega hasta ahora mismo. Los días van enteros: de las 0:00 a las 23:59.
 */
data class Tramo(val desde: Long, val hasta: Long? = null) {
    fun fin(ahora: Long): Long = minOf(hasta ?: ahora, ahora)
}

/** Instante con el que se piden y se guardan los precios de un extremo: al minuto, para que 23:59:59 y 0:00 sean el mismo. */
fun instanteDePrecio(t: Long): Long = (t + 30_000).floorDiv(60_000L) * 60_000L

enum class TipoLinea { ANTES, COMPRA, SALDO_INICIAL, VENTA, STAKING, RECOMPENSA }

/** Lo que ha dado una operación (o lo que ya se tenía) dentro de un tramo. */
data class LineaTramo(
    val tipo: TipoLinea,
    val fecha: Long,
    /** Ganado (+) o perdido (−), al céntimo. Todas las líneas suman lo ganado con la criptomoneda en el tramo. */
    val ganado: Double,
    /** Lo que costó lo que hay detrás de [ganado]: el porcentaje se calcula sobre esto. */
    val base: Double,
    /** Qué parte de la compra sigue sin vender al terminar el tramo, de 0 a 1. */
    val queda: Double = 1.0,
    val operacion: OperacionEntity? = null,
    val staking: Staking? = null,
    /** Una venta de unidades que no constan en ninguna compra: no se puede saber lo que dio. */
    val sinCompra: Boolean = false
) {
    val rentabilidad: Double? get() = if (base >= 0.005) ganado / base * 100 else null
}

/**
 * Reparte el redondeo: los [importes], al céntimo, suman exactamente [total] al céntimo.
 * El céntimo que falta o sobra se lo llevan los que más cerca estaban de cambiar.
 */
fun repartirCentimos(importes: List<Double>, total: Double): List<Double> {
    if (importes.isEmpty()) return emptyList()
    val centimos = importes.map { floor(it * 100 + 1e-6).toLong() }.toMutableList()
    val orden = importes.indices.sortedByDescending { importes[it] * 100 - centimos[it] }
    var falta = (total * 100).roundToLong() - centimos.sum()
    // Más de un céntimo por línea no es redondeo: se deja como está
    if (abs(falta) > importes.size) return importes
    var i = 0
    while (falta > 0) { centimos[orden[i++ % orden.size]]++; falta-- }
    while (falta < 0) { centimos[orden[orden.lastIndex - i++ % orden.size]]--; falta++ }
    return centimos.map { it / 100.0 }
}

/**
 * De dónde sale lo ganado con una criptomoneda entre [desde] (sin incluir) y [hasta]: una línea por lo que ya se tenía
 * y otra por cada operación. Una venta se lleva la misma parte de cada compra (precio medio) y lo ganado hasta ese día
 * queda en la línea de la venta. Los TAO de una subnet llevan su coste a la línea de su staking.
 *
 * [operaciones] y [stakings] son solo los de esa criptomoneda, y [resultado] lo ganado con ella en el tramo: las líneas
 * lo suman siempre, al céntimo.
 */
fun lineasDelTramo(
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    precios: PreciosEarn,
    desde: Long,
    hasta: Long,
    /** Antes del tramo no había nada: cuentan todas las operaciones, también las de antes de [desde]. */
    desdeCero: Boolean,
    actualAlFinal: Boolean,
    actualizado: Long,
    inicial: Double,
    resultado: Double,
    precioEn: (idCoinGecko: String, instante: Long) -> Double?
): List<LineaTramo> {
    val cripto = operaciones.firstNotNullOfOrNull { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }
        ?: stakings.firstNotNullOfOrNull { it.criptoCartera } ?: return emptyList()
    val id = cripto.idCoinGecko
    val inicio = if (desdeCero) -1L else desde
    val alEmpezar = if (desdeCero) 0.0 else precioEn(id, desde) ?: 0.0
    val alFinal = (if (actualAlFinal) precios.monedas.find { it.id == id }?.precioActual else precioEn(id, hasta)) ?: 0.0
    val flujos = flujosPorOperacion(operaciones + ajustesCartera(stakings), inicio, hasta, desdeCero, {}, precioEn).toMap()

    class Fila(val tipo: TipoLinea, val fecha: Long, val op: OperacionEntity? = null, val staking: Staking? = null, var base: Double = 0.0) {
        var ganado = 0.0
        var queda = 1.0
        var sinCompra = false
    }
    class Lote(val fila: Fila, var unidades: Double, val coste: Double)

    val filas = mutableListOf<Fila>()
    val lotes = mutableListOf<Lote>()
    var libres = 0.0
    val enSubnet = mutableMapOf<Staking, Pair<Fila, Double>>()
    fun unidades() = lotes.sumOf { it.unidades }

    /** Saca unidades con la parte de coste que les toca, la misma de cada lote. */
    fun sacar(cantidad: Double, vendidas: Boolean): Double {
        val u = unidades()
        if (u <= 0 || cantidad <= 0) return 0.0
        val parte = minOf(1.0, cantidad / u)
        var coste = 0.0
        for (l in lotes) {
            coste += l.unidades * parte * l.coste
            l.unidades *= 1 - parte
        }
        // Una vez por fila: lo que ya se tenía puede venir de muchas compras
        if (vendidas) lotes.map { it.fila }.distinct().forEach { it.queda *= 1 - parte }
        return coste
    }
    fun entrar(fila: Fila, cantidad: Double, coste: Double) {
        if (fila !in filas) filas += fila
        if (cantidad > 0) lotes += Lote(fila, cantidad, coste / cantidad)
    }

    val previa = Fila(TipoLinea.ANTES, desde, base = inicial)
    fun dentro(fecha: Long) = fecha > inicio && fecha <= hasta

    fun operar(op: OperacionEntity) {
        val cantidad = op.totalUnidades
        if (cantidad <= 0) return
        if (!op.esVenta) {
            libres += cantidad
            if (!dentro(op.fecha)) return entrar(previa, cantidad, cantidad * alEmpezar)
            val pagado = flujos[op] ?: 0.0
            entrar(Fila(if (op.esSaldoInicial) TipoLinea.SALDO_INICIAL else TipoLinea.COMPRA, op.fecha, op, base = pagado), cantidad, pagado)
            return
        }
        val vendidas = minOf(cantidad, libres)
        libres -= vendidas
        if (!dentro(op.fecha)) { sacar(vendidas, vendidas = false); return }
        val coste = sacar(vendidas, vendidas = true)
        filas += Fila(TipoLinea.VENTA, op.fecha, op, base = coste).apply {
            ganado = if (vendidas > 0) -(flujos[op] ?: 0.0) - coste else 0.0
            sinCompra = cantidad - vendidas > cantidad * 1e-9
        }
    }

    fun valorDe(s: Staking, t: Long, ultimo: Boolean): Double? =
        (if (ultimo) precios.precio(s) else precioStakingEn(s, precios, t, actualizado, estimar = true, precioEn = precioEn))?.let { it * s.cantidad }

    fun empezar(s: Staking) {
        val salen = minOf(s.salidaCartera, libres)
        libres -= salen
        val esDentro = dentro(s.fechaInicio)
        if (s.tipo == TipoStaking.NORMAL) {
            val llegan = s.cantidad - salen
            if (llegan <= 1e-12) return
            if (!esDentro) return entrar(previa, llegan, llegan * alEmpezar)
            val pagado = llegan * (precioEn(id, s.fechaInicio) ?: 0.0)
            entrar(Fila(TipoLinea.STAKING, s.fechaInicio, staking = s, base = pagado), llegan, pagado)
            return
        }
        val propio = sacar(salen, vendidas = false)
        if (!esDentro) { enSubnet[s] = previa to 0.0; if (previa !in filas) filas += previa; return }
        // Lo que no salió de la cartera se cuenta a lo que valía ese día
        val sinApuntar = (s.salidaCartera - salen).coerceAtLeast(0.0) * (precioEn(id, s.fechaInicio) ?: 0.0)
        val principal = s.taoAportados
        val parteDeFuera = when {
            s.salidaCartera <= 0 -> 1.0
            principal == null || principal <= s.salidaCartera -> 0.0
            else -> (principal - s.salidaCartera) / principal
        }
        val deFuera = if (parteDeFuera > 0) parteDeFuera * (valorDe(s, s.fechaInicio, ultimo = false) ?: 0.0) else 0.0
        val coste = propio + sinApuntar + deFuera
        val fila = Fila(TipoLinea.STAKING, s.fechaInicio, staking = s, base = coste)
        filas += fila
        enSubnet[s] = fila to coste
    }

    fun retirar(s: Staking) {
        val fecha = s.fechaRetiro ?: return
        val vuelve = s.cantidadRecibida ?: if (s.tipo == TipoStaking.NORMAL) s.cantidad else s.salidaCartera
        val esDentro = dentro(fecha)
        if (s.tipo == TipoStaking.SUBNET) {
            val (fila, coste) = enSubnet.remove(s) ?: return
            if (s.devueltoACartera) {
                libres += vuelve
                // Lo que ya estaba en la subnet al empezar cuenta con lo que ya se tenía
                if (fila === previa) entrar(previa, vuelve, vuelve * alEmpezar) else entrar(fila, vuelve, coste)
            } else if (esDentro && fila !== previa) {
                val sale = if (s.cantidadRecibida != null) vuelve * (precioEn(id, fecha) ?: 0.0) else valorDe(s, fecha, ultimo = false) ?: 0.0
                fila.ganado += sale - coste
            }
            return
        }
        if (s.devueltoACartera) {
            libres += vuelve
            val extra = vuelve - s.cantidad
            when {
                abs(extra) <= 1e-12 -> Unit
                extra < 0 -> {
                    val coste = sacar(-extra, vendidas = false)
                    if (esDentro) filas += Fila(TipoLinea.STAKING, fecha, staking = s, base = coste).apply { ganado = -coste }
                }
                esDentro -> entrar(Fila(TipoLinea.RECOMPENSA, fecha, staking = s), extra, 0.0)
                else -> entrar(previa, extra, extra * alEmpezar)
            }
        } else {
            val coste = sacar(minOf(s.cantidad, unidades()), vendidas = esDentro)
            if (esDentro) filas += Fila(TipoLinea.STAKING, fecha, staking = s, base = coste).apply { ganado = vuelve * (precioEn(id, fecha) ?: 0.0) - coste }
        }
    }

    class Suceso(val fecha: Long, val turno: Int, val aplicar: () -> Unit)
    (operaciones.filter { it.fecha <= hasta }.sortedWith(ORDEN_CUENTAS).map { op -> Suceso(op.momento, if (op.esVenta) 3 else 0) { operar(op) } } +
        stakings.filter { it.fechaInicio <= hasta }.map { s -> Suceso(s.fechaInicio, 1) { empezar(s) } } +
        stakings.filter { s -> s.fechaRetiro.let { it != null && it <= hasta } }.map { s -> Suceso(maxOf(s.fechaRetiro ?: 0, s.fechaInicio), 2) { retirar(s) } })
        .sortedWith(compareBy({ it.fecha }, { it.turno })).forEach { it.aplicar() }

    for (l in lotes) l.fila.ganado += l.unidades * (alFinal - l.coste)
    for ((s, dato) in enSubnet) {
        val (fila, coste) = dato
        if (fila !== previa) fila.ganado += (valorDe(s, hasta, actualAlFinal) ?: coste) - coste
    }
    // Lo que ya se tenía se queda con lo que no es de ninguna operación: así cuentan también sus subnets
    val resto = resultado - filas.sumOf { it.ganado }
    val ajuste = filas.find { it === previa } ?: filas.lastOrNull { it.staking != null }
    if (ajuste != null) ajuste.ganado += resto
    val visibles = filas.filter { it !== previa || inicial >= 0.005 || abs(it.ganado) >= 0.005 }
    val ganado = repartirCentimos(visibles.map { it.ganado }, resultado)
    return visibles.mapIndexed { i, f ->
        LineaTramo(f.tipo, f.fecha, ganado[i], if (f.tipo == TipoLinea.VENTA || f.tipo == TipoLinea.STAKING) f.base else f.base * f.queda,
            f.queda, f.op, f.staking, f.sinCompra)
    }.sortedBy { it.fecha }
}
