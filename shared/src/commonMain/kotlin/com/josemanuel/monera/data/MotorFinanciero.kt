package com.josemanuel.monera.data

import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking

/*
 * La frontera con Firestore y la interfaz sigue siendo Double. No se redondean los importes a céntimos al sumar.
 * Las operaciones con Decimal están en Decimal.kt (BigDecimal en Android, NSDecimalNumber en iOS).
 */

/** Algo con unidades y precio que suma al patrimonio (una posición de la cartera). */
interface ConValor {
    val unidades: Double
    val precio: Double
}

data class BalanceOperaciones(
    val aportado: Double,
    val recuperado: Double,
    val inversionNeta: Double,
    val comisiones: Double,
    val saldosIniciales: Double,
    val baseConocida: Boolean
) {
    /** «Has puesto»: compras con su comisión, más lo que ya tenías al empezar, menos lo recibido al vender. */
    val puesto: Double get() = MotorFinanciero.suma(inversionNeta, saldosIniciales)
}

object MotorFinanciero {
    fun producto(a: Double, b: Double) = (a.decimal() * b.decimal()).doble()
    fun suma(a: Double, b: Double) = (a.decimal() + b.decimal()).doble()
    fun unidades(importe: Double, precio: Double): Double {
        require(precio > 0 && importe >= 0)
        return importe.decimal().entre(precio.decimal(), 18).doble()
    }

    fun porcentaje(resultado: Double, base: Double): Double? =
        if (base > 0) (resultado.decimal() * 100L.decimal()).entre(base.decimal()).doble() else null

    fun neto(importe: Double, comision: Double, venta: Boolean) = suma(importe, if (venta) -comision else comision)

    fun flujo(op: OperacionEntity): Decimal =
        op.importeEuros.decimal() + (if (op.esVenta) -op.comisionEuros else op.comisionEuros).decimal()

    fun balance(operaciones: List<OperacionEntity>): BalanceOperaciones {
        var compras = DECIMAL_CERO
        var ventas = DECIMAL_CERO
        var comisiones = DECIMAL_CERO
        var inicial = DECIMAL_CERO
        var conocido = true
        for (op in operaciones) {
            when {
                op.esSaldoInicial -> {
                    inicial += op.importeEuros.decimal()
                    conocido = conocido && op.precioMedioConocido && op.importeEuros > 0
                }
                op.esVenta -> ventas += flujo(op)
                else -> compras += flujo(op)
            }
            comisiones += op.comisionEuros.decimal()
        }
        return BalanceOperaciones(compras.doble(), ventas.doble(), (compras - ventas).doble(),
            comisiones.doble(), inicial.doble(), conocido)
    }

    fun patrimonio(posiciones: List<ConValor>, earn: Double = 0.0): Double =
        posiciones.fold(earn.decimal()) { total, p -> total + p.unidades.decimal() * p.precio.decimal() }.doble()

    /**
     * Unidades de una cripto que quedan después de todas las [operaciones]. Nunca se tiene menos que nada: lo vendido
     * sin una compra anterior no se descuenta de lo que se compre después, igual que en [coste].
     */
    fun unidadesQueQuedan(operaciones: List<OperacionEntity>): Double =
        operaciones.sortedWith(ORDEN_CUENTAS).fold(DECIMAL_CERO) { saldo, op -> saldoTras(saldo, op) }.doble()

    /** Las unidades que quedan al aplicar [op] a [saldo]. */
    internal fun saldoTras(saldo: Decimal, op: OperacionEntity): Decimal {
        val unidades = op.totalUnidades.decimal()
        return if (!op.esVenta) saldo + unidades else saldo - menor(unidades, saldo)
    }

    /**
     * Coste medio de una cripto. Para fechas iguales se incorporan primero los saldos y compras. Después, el orden de alta (B4).
     *
     * [stakings] son los de esa misma cripto (en una subnet, TAO). Lo que está en staking sigue siendo tuyo y conserva
     * su coste; una recompensa entra con coste cero, y los TAO de una subnet se llevan el suyo hasta que vuelven.
     */
    fun coste(operaciones: List<OperacionEntity>, stakings: List<Staking> = emptyList()): CostePosicion {
        var unidades = DECIMAL_CERO
        var coste = DECIMAL_CERO
        // Las que están en la cartera, sin las que siguen en staking: solo esas se pueden vender
        var libres = DECIMAL_CERO
        var realizada = DECIMAL_CERO
        var sinCompra = DECIMAL_CERO
        var primeraSinCompra: Long? = null
        var conocida = true
        var ventasConocidas = true
        val enSubnets = mutableMapOf<Staking, Decimal?>()

        /** Saca [cantidad] unidades con la parte de coste que les toca. */
        fun sacar(cantidad: Decimal): Decimal {
            val base = when {
                unidades.signo() <= 0 -> DECIMAL_CERO
                cantidad.compareTo(unidades) == 0 -> coste
                else -> (coste * cantidad).entre(unidades)
            }
            coste -= base
            unidades -= cantidad
            return base
        }
        fun cerrarSiVacia() { if (unidades.signo() <= 0) conocida = true }

        fun operar(op: OperacionEntity) {
            val cantidad = op.totalUnidades.decimal()
            if (cantidad.signo() <= 0) return
            if (!op.esVenta) {
                unidades += cantidad
                libres += cantidad
                coste += if (op.esSaldoInicial) op.importeEuros.decimal() else flujo(op)
                if (op.esSaldoInicial && (!op.precioMedioConocido || op.importeEuros <= 0)) conocida = false
                return
            }
            val vendidas = menor(cantidad, libres)
            sinCompra += cantidad - vendidas
            if (vendidas < cantidad && primeraSinCompra == null) primeraSinCompra = op.fecha
            if (vendidas < cantidad || !conocida) ventasConocidas = false
            if (vendidas.signo() == 0) return
            realizada += (flujo(op) * vendidas).entre(cantidad) - sacar(vendidas)
            libres -= vendidas
            cerrarSiVacia()
        }

        fun empezar(s: Staking) {
            val salen = menor(s.salidaCartera.decimal(), libres)
            libres -= salen
            if (s.tipo == TipoStaking.SUBNET) {
                // Solo se sabe lo que costaron si salieron todos de la cartera y con coste conocido
                val completo = conocida && s.salidaCartera > 0 && salen.compareTo(s.salidaCartera.decimal()) == 0
                enSubnets[s] = sacar(salen).takeIf { completo }
                cerrarSiVacia()
            } else {
                unidades += s.cantidad.decimal() - salen
                if (s.cantidad.decimal() > salen) conocida = false
            }
        }

        fun retirar(s: Staking) {
            val vuelve = (s.cantidadRecibida ?: if (s.tipo == TipoStaking.NORMAL) s.cantidad else s.salidaCartera).decimal()
            if (s.tipo == TipoStaking.SUBNET) {
                val suCoste = enSubnets.remove(s)
                if (!s.devueltoACartera) return
                if (suCoste == null) conocida = false else coste += suCoste
                unidades += vuelve
                libres += vuelve
            } else if (s.devueltoACartera) {
                unidades += vuelve - s.cantidad.decimal()
                libres += vuelve
            } else {
                sacar(menor(s.cantidad.decimal(), unidades))
                cerrarSiVacia()
            }
        }

        val sucesos = operaciones.sortedWith(ORDEN_CUENTAS).map { op -> Suceso(op.momento, if (op.esVenta) 3 else 0) { operar(op) } } +
            stakings.map { s -> Suceso(s.fechaInicio, 1) { empezar(s) } } +
            stakings.mapNotNull { s -> s.fechaRetiro?.let { f -> Suceso(maxOf(f, s.fechaInicio), 2) { retirar(s) } } }
        // sortedWith es estable: dentro de la misma fecha y turno se conserva el orden de alta
        sucesos.sortedWith(compareBy({ it.fecha }, { it.turno })).forEach { it.aplicar() }

        return CostePosicion(unidades.doble(), coste.doble(), realizada.doble(),
            operaciones.any { it.esVenta }, conocida, ventasConocidas, sinCompra.doble(), primeraSinCompra)
    }

    private class Suceso(val fecha: Long, val turno: Int, val aplicar: () -> Unit)

    fun variacion(serie: List<PuntoEvolucion>, flujos: List<Pair<Long, Double>>): DesgloseVariacion? {
        if (serie.size < 2) return null
        val inicio = serie.first()
        val fin = serie.last()
        if (fin.instante <= inicio.instante) return null
        var aportacion = DECIMAL_CERO
        var ponderada = DECIMAL_CERO
        for ((t, importe) in flujos) {
            if (t <= inicio.instante || t > fin.instante) continue
            aportacion += importe.decimal()
            ponderada += importe.decimal() * (fin.instante - t).decimal()
        }
        val base = inicio.valor.decimal() + ponderada.entre((fin.instante - inicio.instante).decimal())
        return DesgloseVariacion(inicio.valor, fin.valor, aportacion.doble(), inicio.instante, fin.instante, base.doble())
    }
}
