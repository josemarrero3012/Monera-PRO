package com.josemanuel.monera.data.amigos

import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.FECHA_DESCONOCIDA
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.Posicion
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor

private const val DIA_MS = 24L * 60 * 60 * 1000
private const val SEMANA_MS = 7 * DIA_MS
const val SEMANAS_RACHA = 16

/** Reparte 100 entre las posiciones según su valor, en enteros que siempre suman 100. */
fun calcularComposicion(posiciones: List<Posicion>): List<PorcentajeCripto> {
    val conValor = posiciones.filter { it.cripto != null && it.valor > 0 }
    val total = MotorFinanciero.patrimonio(conValor)
    if (total <= 0) return emptyList()
    val exactos = conValor.map { it.cripto!!.name to it.valor / total * 100 }
    val enteros = exactos.map { it.first to floor(it.second).toInt() }.toMutableList()
    var resto = 100 - enteros.sumOf { it.second }
    exactos.withIndex().sortedByDescending { it.value.second - floor(it.value.second) }.forEach { (i, _) ->
        if (resto > 0) { enteros[i] = enteros[i].first to enteros[i].second + 1; resto-- }
    }
    return enteros.filter { it.second > 0 }
        .map { PorcentajeCripto(it.first, it.second) }
        .sortedByDescending { it.porcentaje }
}

/** Activo si vende o mueve mucho la cartera; Holder si compra y mantiene. */
fun calcularEstilo(operaciones: List<OperacionEntity>, ahora: Long = System.currentTimeMillis()): EstiloInversor? {
    val reales = operaciones.filter { !it.esSaldoInicial }
    if (operaciones.isEmpty()) return null
    val ventas90 = reales.count { it.esVenta && it.fecha >= ahora - 90 * DIA_MS }
    val ops30 = reales.count { it.fecha >= ahora - 30 * DIA_MS }
    return if (ventas90 >= 3 || ops30 >= 8) EstiloInversor.ACTIVO else EstiloInversor.HOLDER
}

/** Meses que lleva de media con las criptos que aún tiene (según la fecha de sus compras, ponderada por valor). */
fun calcularMesesMedios(
    operaciones: List<OperacionEntity>,
    posiciones: List<Posicion>,
    ahora: Long = System.currentTimeMillis()
): Int? {
    var sumaPeso = 0.0
    var sumaEdad = 0.0
    posiciones.forEach { pos ->
        val compras = operaciones.filter {
            !it.esVenta && it.nombreCriptomoneda.equals(pos.nombreGuardado, ignoreCase = true) &&
                it.fecha != FECHA_DESCONOCIDA
        }
        val unidades = compras.sumOf { it.totalUnidades }
        if (unidades <= 0 || pos.valor <= 0) return@forEach
        val edad = compras.sumOf { (ahora - it.fecha).toDouble() * it.totalUnidades } / unidades
        sumaEdad += edad * pos.valor
        sumaPeso += pos.valor
    }
    if (sumaPeso <= 0) return null
    return (sumaEdad / sumaPeso / (30 * DIA_MS)).toInt().coerceAtLeast(0)
}

/** Número de semana (que empieza en lunes, hora local) de un instante. */
fun semanaDe(instante: Long, zona: TimeZone = TimeZone.getDefault()): Long {
    val local = instante + zona.getOffset(instante)
    // El 1 de enero de 1970 fue jueves: se desplaza para que las semanas empiecen en lunes
    return Math.floorDiv(local + 3 * DIA_MS, SEMANA_MS)
}

data class Racha(val semanas: Int, val historial: List<Boolean>, val diaHabitual: Int?, val inicio: Long?)

/**
 * Semanas seguidas con al menos una compra (sin contar saldos iniciales).
 * Si esta semana aún no ha comprado, la racha cuenta hasta la semana pasada.
 */
fun calcularRacha(operaciones: List<OperacionEntity>, ahora: Long = System.currentTimeMillis()): Racha {
    val compras = operaciones.filter { !it.esVenta && !it.esSaldoInicial && it.fecha > 0 }
    val semanasConCompra = compras.map { semanaDe(it.fecha) }.toSet()
    val actual = semanaDe(ahora)
    var semana = if (actual in semanasConCompra) actual else actual - 1
    var racha = 0
    while (semana in semanasConCompra) { racha++; semana-- }
    val historial = (SEMANAS_RACHA - 1 downTo 0).map { (actual - it) in semanasConCompra }

    var dia: Int? = null
    var inicio: Long? = null
    if (racha > 0) {
        val desde = semana + 1
        val enRacha = compras.filter { semanaDe(it.fecha) >= desde }
        inicio = enRacha.minOfOrNull { it.fecha }
        val dias = enRacha.map { Calendar.getInstance().apply { timeInMillis = it.fecha }.get(Calendar.DAY_OF_WEEK) }
        val (masComun, veces) = dias.groupingBy { it }.eachCount().maxByOrNull { it.value }?.toPair() ?: (0 to 0)
        if (racha >= 2 && veces >= racha * 0.7) dia = masComun
    }
    return Racha(racha, historial, dia, inicio)
}

/** Rendimiento total en %: (valor actual + lo recuperado en ventas − lo invertido) / lo invertido. */
fun calcularRendimiento(operaciones: List<OperacionEntity>, posiciones: List<Posicion>): Double? {
    val balance = MotorFinanciero.balance(operaciones)
    if (!balance.baseConocida || operaciones.groupBy { it.nombreCriptomoneda.uppercase() }.values.any {
            !MotorFinanciero.coste(it).ventasCompletas
        }) return null
    val base = MotorFinanciero.suma(balance.aportado, balance.saldosIniciales)
    val resultado = MotorFinanciero.suma(MotorFinanciero.suma(MotorFinanciero.patrimonio(posiciones), balance.recuperado), -base)
    return MotorFinanciero.porcentaje(resultado, base)
}

fun calcularEstadisticas(
    operaciones: List<OperacionEntity>,
    posiciones: List<Posicion>,
    ahora: Long = System.currentTimeMillis()
): EstadisticasCalculadas {
    val racha = calcularRacha(operaciones, ahora)
    return EstadisticasCalculadas(
        composicion = calcularComposicion(posiciones),
        estilo = calcularEstilo(operaciones, ahora),
        mesesMedios = calcularMesesMedios(operaciones, posiciones, ahora),
        rachaSemanas = racha.semanas,
        semanas = racha.historial,
        diaHabitual = racha.diaHabitual,
        inicioRacha = racha.inicio,
        rendimiento = calcularRendimiento(operaciones, posiciones)
    )
}
