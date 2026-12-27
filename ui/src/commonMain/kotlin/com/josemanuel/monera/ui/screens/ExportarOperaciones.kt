package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.ORDEN_CRONOLOGICO
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.data.textoPlano

/** «operaciones-monera-2026-12-25.csv» */
fun nombreFicheroOperaciones(ahora: Long = ahoraMs()): String = "operaciones-monera-${formatearFechaPatron(ahora, "yyyy-MM-dd")}.csv"

/**
 * Todas las operaciones, de la más antigua a la más reciente, para abrirlas en una hoja de cálculo. Con punto y coma y
 * coma decimal, que es lo que Excel y Numbers esperan en español, y todos los decimales guardados.
 */
fun operacionesEnCsv(operaciones: List<OperacionEntity>): String = buildString {
    // La marca de UTF-8: sin ella, Excel estropea las tildes
    append('\uFEFF')
    fila("Fecha", "Tipo", "Criptomoneda", "Símbolo", "Unidades", "Precio por unidad (EUR)", "Importe (EUR)", "Comisión (EUR)", "Nota")
    operaciones.sortedWith(ORDEN_CRONOLOGICO).forEach { op ->
        val cripto = buscarCripto(op.nombreCriptomoneda)
        fila(
            if (op.sinFecha()) "" else formatearFechaPatron(op.fecha, "dd/MM/yyyy"),
            if (op.esSaldoInicial) "Saldo inicial" else if (op.esVenta) "Venta" else "Compra",
            cripto?.nombre ?: op.nombreCriptomoneda,
            cripto?.simbolo.orEmpty(),
            numero(op.totalUnidades),
            // Sin precio medio no se sabe lo que costó: un 0 parecería que fue gratis
            if (op.precioMedioConocido) numero(op.precioUnidad) else "",
            if (op.precioMedioConocido) numero(op.importeEuros) else "",
            numero(op.comisionEuros),
            texto(op.nota.orEmpty())
        )
    }
}

private fun StringBuilder.fila(vararg celdas: String) {
    append(celdas.joinToString(";")).append("\r\n")
}

private fun numero(valor: Double): String = valor.decimal().textoPlano().replace('.', ',')

/** Una nota que empieza como una fórmula se abre como texto: la hoja de cálculo no la ejecuta. */
private fun texto(nota: String): String {
    val segura = if (nota.firstOrNull()?.let { it in "=+-@\t\r" } == true) "'$nota" else nota
    return if (segura.any { it in ";\"\r\n" }) "\"" + segura.replace("\"", "\"\"") + "\"" else segura
}
