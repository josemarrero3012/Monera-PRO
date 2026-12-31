package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.DIA_MS
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.FECHA_DESCONOCIDA
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.ui.components.porcentajeConSigno
import kotlin.math.abs

/** Los verbos de una cuenta, según el signo: siempre los mismos cuatro en toda la app. */
fun verboPuesto(importe: Double, total: Boolean): String = when {
    total -> if (importe < 0) "Has sacado" else "Has puesto"
    else -> if (importe < 0) "Sacaste" else "Pusiste"
}

fun verboGanado(resultado: Double, total: Boolean): String = when {
    total -> if (resultado < 0) "Has perdido" else "Has ganado"
    else -> if (resultado < 0) "Perdiste" else "Ganaste"
}

/**
 * Las palabras con las que se cuenta un tramo: «El 1 mar 2025» tenías tanto, «Pusiste», «Ganaste» y «El 30 abr 2026
 * tenías» tanto. Si termina ahora, «Tienes»; y si es la cuenta entera, «Has puesto» y «Has ganado».
 */
data class PalabrasCuenta(
    /** Lo que va sobre la cifra grande. */
    val final: String,
    /** La fecha del principio, o null si antes no tenías nada. */
    val inicio: String?,
    /** El tramo entero, para un título: «Del 1 mar 2025 al 30 abr 2026». */
    val tramo: String,
    val puesto: String,
    val ganado: String,
    /** Desde la primera operación hasta ahora mismo. */
    val total: Boolean,
    val ahora: Boolean
)

/** La fecha de un extremo: con el año si algún extremo no es de este, y con la hora si no es un día entero. */
private fun fechaDe(t: Long, conAnio: Boolean, conHora: Boolean): String =
    formatearFechaPatron(t, (if (conAnio) "d MMM yyyy" else "d MMM") + if (conHora) ", HH:mm" else "")

private fun anio(t: Long) = formatearFechaPatron(t, "yyyy")

/** Lo que se dice del tramo que va de [desde] a [hasta], los dos incluidos; con [desdeCero], antes no había nada. */
fun palabrasDe(
    tramo: Tramo,
    desglose: DesgloseVariacion,
    desdeCero: Boolean,
    ahora: Long,
    /** Es la cuenta entera. La de una cripto puede empezar de cero dentro de un tramo y no serlo. */
    total: Boolean = desdeCero && tramo.fin(ahora) >= ahora
): PalabrasCuenta {
    val desde = tramo.desde
    val hasta = tramo.fin(ahora)
    val esAhora = hasta >= ahora
    val conAnio = anio(desde) != anio(ahora) || anio(hasta) != anio(ahora)
    // En un tramo corto que no empieza a las 0:00, la hora es parte de la fecha
    val corto = hasta - desde < 9 * DIA_MS
    val horaA = corto && !desdeCero && instanteLocal(diaLocal(desde)) != desde
    val horaB = corto && !esAhora && finDelDia(hasta) != hasta
    val a = fechaDe(desde, conAnio, horaA)
    val b = fechaDe(hasta, conAnio, horaB)
    // Un saldo que ya se tenía y se apuntó sin fecha
    val sinPrincipio = desde <= FECHA_DESCONOCIDA
    return PalabrasCuenta(
        final = if (esAhora) "Tienes" else "El $b tenías",
        inicio = if (desdeCero) null else "El $a",
        tramo = when {
            sinPrincipio -> if (esAhora) "Desde el principio" else "Hasta el $b"
            esAhora -> "Desde el $a"
            diaLocal(desde) == diaLocal(hasta) && !horaA && !horaB -> "El $a"
            else -> "Del $a al $b"
        },
        puesto = verboPuesto(desglose.aportacion, total),
        ganado = verboGanado(desglose.resultado, total),
        total = total, ahora = esAhora
    )
}

/** El porcentaje de la cuenta entera dice sobre qué se calcula. */
fun textoRentabilidad(rentabilidad: Double?, total: Boolean): String? =
    rentabilidad?.let { porcentajeConSigno(it) + if (total) " de lo comprado" else "" }

/**
 * Solo cuando el saldo engaña: subió y has perdido, o bajó y has ganado. [importe] escribe un importe sin signo
 * (o lo tapa, si los importes están ocultos).
 */
fun saldoEnganoso(desglose: DesgloseVariacion, importe: (Double) -> String = ::formatearEuros): String? {
    if (desglose.inicial < 1) return null
    val cambio = desglose.alCentimo().variacion
    return when {
        cambio > 1 && desglose.resultado < -1 -> "El saldo subió ${importe(cambio)}, pero perdiste dinero. Subió por lo que pusiste."
        cambio < -1 && desglose.resultado > 1 -> "El saldo bajó ${importe(abs(cambio))}, pero ganaste dinero. Bajó por lo que sacaste."
        else -> null
    }
}

/** Un tramo con nombre, para elegirlo sin escribir fechas. */
data class TramoConNombre(val nombre: String, val tramo: Tramo, val detalle: String)

/**
 * Los tramos que más se buscan, del más corto al más largo: las últimas 24 horas, desde la última visita, esta semana y
 * la pasada, este mes, este año y cada uno de los anteriores. Solo los que tienen algo que contar.
 */
fun tramosConNombre(
    primera: Long,
    ahora: Long,
    ultimaVisita: Long?,
    /** Desde cuándo hay precios: un año anterior no se puede contar. */
    principio: Long = primera
): List<TramoConNombre> {
    fun dia(t: Long) = formatearFechaPatron(t, "d MMM")
    fun conHora(t: Long) = formatearFechaPatron(t, "d MMM, HH:mm")
    val hoy = diaLocal(ahora)
    // El 1/1/1970 fue jueves: así el lunes es el día 0
    val lunes = hoy - (hoy + 3).mod(7L)
    val mes = instanteLocal(hoy - (formatearFechaPatron(ahora, "d").toLong() - 1))
    fun enero(ano: Long): Long {
        // Días desde 1970 hasta el 1 de enero de [ano]
        val a = ano - 1
        return instanteLocal(365 * (ano - 1970) + (a / 4 - a / 100 + a / 400) - (1969 / 4 - 1969 / 100 + 1969 / 400))
    }
    val este = anio(ahora).toLong()
    val lista = buildList {
        add(TramoConNombre("Últimas 24 horas", Tramo(ahora - DIA_MS), "desde el ${conHora(ahora - DIA_MS)}"))
        if (ultimaVisita != null) add(TramoConNombre("Desde tu última visita", Tramo(ultimaVisita), "desde el ${conHora(ultimaVisita)}"))
        val inicioSemana = instanteLocal(lunes)
        add(TramoConNombre("Esta semana", Tramo(inicioSemana), "desde el lunes, ${dia(inicioSemana)}"))
        val pasada = instanteLocal(lunes - 7)
        add(TramoConNombre("La semana pasada", Tramo(pasada, inicioSemana - 1), "del ${dia(pasada)} al ${dia(inicioSemana - 1)}"))
        add(TramoConNombre("Este mes", Tramo(mes), "desde el ${dia(mes)}"))
        add(TramoConNombre("Este año", Tramo(enero(este)), "desde el 1 ene"))
        var ano = este - 1
        while (enero(ano + 1) > primera && (principio == primera || enero(ano) >= principio)) {
            add(TramoConNombre(ano.toString(), Tramo(enero(ano), enero(ano + 1) - 1), if (enero(ano) < primera) "desde el ${dia(primera)}" else "de enero a diciembre"))
            ano--
        }
    }
    return lista.filter { it.tramo.fin(ahora) > primera }
}

/**
 * Unas fechas elegidas se ven dentro de toda la historia, salvo que sean tan pocos días que no se distingan: entonces
 * la gráfica se acerca y deja aire a los lados.
 */
fun ventanaPara(tramo: Tramo, todo: Tramo, ahora: Long): Tramo {
    val desde = tramo.desde
    val hasta = tramo.fin(ahora)
    val largo = hasta - desde
    if (largo > (ahora - todo.desde) * 0.12) return todo
    if (largo < 9 * DIA_MS && hasta >= ahora) return Tramo(maxOf(todo.desde, desde))
    val aire = maxOf(3 * DIA_MS, (largo * 0.8).toLong())
    val a = maxOf(todo.desde, instanteLocal(diaLocal(desde - aire)))
    val b = finDelDia(hasta + aire)
    return Tramo(a, b.takeIf { it < ahora })
}

/** Los periodos que se ofrecen junto a la gráfica: los más cortos que la historia que hay, y toda ella. */
fun periodosDe(primera: Long?, ahora: Long): List<PeriodoGrafica> =
    listOf(PeriodoGrafica.SEMANA, PeriodoGrafica.MES, PeriodoGrafica.ANO).filter { primera != null && it.inicio(ahora) > primera } + PeriodoGrafica.TODO
