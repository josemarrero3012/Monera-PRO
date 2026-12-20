package com.josemanuel.monera.data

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
)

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

    fun unidadesNetas(operaciones: List<OperacionEntity>): Double =
        operaciones.sumaDecimal { if (it.esVenta) -it.totalUnidades else it.totalUnidades }

    /** Para fechas iguales se incorporan primero los saldos y compras. Después, el orden de alta (B4). */
    fun coste(operaciones: List<OperacionEntity>): CostePosicion {
        var unidades = DECIMAL_CERO
        var coste = DECIMAL_CERO
        var realizada = DECIMAL_CERO
        var conocida = true
        var ventasConocidas = true
        val orden = compareBy<OperacionEntity>({ it.fecha }, { it.esVenta }).then(ORDEN_ALTA)
        for (op in operaciones.sortedWith(orden)) {
            val cantidad = op.totalUnidades.decimal()
            if (cantidad.signo() <= 0) continue
            if (!op.esVenta) {
                unidades += cantidad
                coste += if (op.esSaldoInicial) op.importeEuros.decimal() else flujo(op)
                if (op.esSaldoInicial && (!op.precioMedioConocido || op.importeEuros <= 0)) conocida = false
                continue
            }
            val vendidas = menor(cantidad, unidades)
            if (vendidas < cantidad || !conocida) ventasConocidas = false
            if (vendidas.signo() == 0) continue
            val base = if (vendidas.compareTo(unidades) == 0) coste else (coste * vendidas).entre(unidades)
            realizada += (flujo(op) * vendidas).entre(cantidad) - base
            coste -= base
            unidades -= vendidas
            if (unidades.signo() == 0) conocida = true
        }
        return CostePosicion(unidades.doble(), coste.doble(), realizada.doble(),
            operaciones.any { it.esVenta }, conocida, ventasConocidas)
    }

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
