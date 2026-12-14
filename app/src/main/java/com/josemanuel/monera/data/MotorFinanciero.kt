package com.josemanuel.monera.data

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** La frontera con Firestore y Compose sigue siendo Double. No se redondean los importes a céntimos al sumar. */
internal fun Double.decimal(): BigDecimal = BigDecimal.valueOf(this)
internal fun BigDecimal.entre(divisor: BigDecimal): BigDecimal = divide(divisor, MathContext.DECIMAL128)
internal inline fun <T> Iterable<T>.sumaDecimal(valor: (T) -> Double): Double =
    fold(BigDecimal.ZERO) { total, elemento -> total + valor(elemento).decimal() }.toDouble()

data class BalanceOperaciones(
    val aportado: Double,
    val recuperado: Double,
    val inversionNeta: Double,
    val comisiones: Double,
    val saldosIniciales: Double,
    val baseConocida: Boolean
)

object MotorFinanciero {
    fun producto(a: Double, b: Double) = (a.decimal() * b.decimal()).toDouble()
    fun suma(a: Double, b: Double) = (a.decimal() + b.decimal()).toDouble()
    fun unidades(importe: Double, precio: Double): Double {
        require(precio > 0 && importe >= 0)
        return importe.decimal().divide(precio.decimal(), 18, RoundingMode.HALF_EVEN).toDouble()
    }

    fun porcentaje(resultado: Double, base: Double): Double? =
        if (base > 0) (resultado.decimal() * 100.toBigDecimal()).entre(base.decimal()).toDouble() else null

    fun neto(importe: Double, comision: Double, venta: Boolean) = suma(importe, if (venta) -comision else comision)

    internal fun flujo(op: OperacionEntity) =
        op.importeEuros.decimal() + (if (op.esVenta) -op.comisionEuros else op.comisionEuros).decimal()

    fun balance(operaciones: List<OperacionEntity>): BalanceOperaciones {
        var compras = BigDecimal.ZERO
        var ventas = BigDecimal.ZERO
        var comisiones = BigDecimal.ZERO
        var inicial = BigDecimal.ZERO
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
        return BalanceOperaciones(compras.toDouble(), ventas.toDouble(), (compras - ventas).toDouble(),
            comisiones.toDouble(), inicial.toDouble(), conocido)
    }

    fun patrimonio(posiciones: List<Posicion>, earn: Double = 0.0): Double =
        posiciones.fold(earn.decimal()) { total, p -> total + p.unidades.decimal() * p.precio.decimal() }.toDouble()

    fun unidadesNetas(operaciones: List<OperacionEntity>): Double =
        operaciones.sumaDecimal { if (it.esVenta) -it.totalUnidades else it.totalUnidades }

    /** Para fechas iguales se incorporan primero los saldos y compras. El id desempata las ventas. */
    fun coste(operaciones: List<OperacionEntity>): CostePosicion {
        var unidades = BigDecimal.ZERO
        var coste = BigDecimal.ZERO
        var realizada = BigDecimal.ZERO
        var conocida = true
        var ventasConocidas = true
        val orden = compareBy<OperacionEntity>({ it.fecha }, { it.esVenta }, { it.id })
        for (op in operaciones.sortedWith(orden)) {
            val cantidad = op.totalUnidades.decimal()
            if (cantidad.signum() <= 0) continue
            if (!op.esVenta) {
                unidades += cantidad
                coste += if (op.esSaldoInicial) op.importeEuros.decimal() else flujo(op)
                if (op.esSaldoInicial && (!op.precioMedioConocido || op.importeEuros <= 0)) conocida = false
                continue
            }
            val vendidas = cantidad.min(unidades)
            if (vendidas < cantidad || !conocida) ventasConocidas = false
            if (vendidas.signum() == 0) continue
            val base = if (vendidas == unidades) coste else (coste * vendidas).entre(unidades)
            realizada += (flujo(op) * vendidas).entre(cantidad) - base
            coste -= base
            unidades -= vendidas
            if (unidades.signum() == 0) conocida = true
        }
        return CostePosicion(unidades.toDouble(), coste.toDouble(), realizada.toDouble(),
            operaciones.any { it.esVenta }, conocida, ventasConocidas)
    }

    fun variacion(serie: List<PuntoEvolucion>, flujos: List<Pair<Long, Double>>): DesgloseVariacion? {
        if (serie.size < 2) return null
        val inicio = serie.first()
        val fin = serie.last()
        if (fin.instante <= inicio.instante) return null
        var aportacion = BigDecimal.ZERO
        var ponderada = BigDecimal.ZERO
        for ((t, importe) in flujos) {
            if (t <= inicio.instante || t > fin.instante) continue
            aportacion += importe.decimal()
            ponderada += importe.decimal() * (fin.instante - t).toBigDecimal()
        }
        val base = inicio.valor.decimal() + ponderada.entre((fin.instante - inicio.instante).toBigDecimal())
        return DesgloseVariacion(inicio.valor, fin.valor, aportacion.toDouble(), inicio.instante, fin.instante, base.toDouble())
    }
}
