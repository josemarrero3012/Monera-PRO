package com.josemanuel.monera.data

/*
 * B2 · Revisión inmutable. Lo que se enseña en la hoja «Revisa la operación» se congela en un
 * [BorradorOperacion] y es exactamente lo que se guarda: si el precio de mercado cambia mientras
 * se revisa, o se toca el botón dos veces, no cambia nada. Funciones puras, comunes a Android e iOS.
 */

enum class TipoEntrada { COMPRA, VENTA, SALDO_INICIAL }

/** Lo que hay escrito en el formulario, ya leído como números (null = vacío o ilegible). */
data class EntradaOperacion(
    val cripto: String,
    val tipo: TipoEntrada,
    /** Euros (o unidades, si [enUnidades]) del campo grande. En el saldo inicial, las unidades que se tienen. */
    val cantidad: Double?,
    val enUnidades: Boolean = false,
    /** Precio por unidad; en el saldo inicial, el precio medio (opcional). */
    val precio: Double?,
    /** true si el precio lo escribió el usuario; false si es el de mercado de ahora. */
    val precioManual: Boolean,
    /** null: hoy en una compra o venta, sin fecha en un saldo inicial. */
    val fecha: Long?,
    /** null si el texto de la comisión no se puede leer (vacío cuenta como 0). */
    val comision: Double? = 0.0,
    val nota: String = "",
    /** Precio de mercado de ahora: punto de partida de un saldo sin precio medio. */
    val precioMercado: Double? = null,
    /** Textos escritos, solo para detectar lecturas ambiguas («1.234»). */
    val textos: List<String> = emptyList()
)

/** Lo que se va a guardar, tal como se ha revisado. */
data class BorradorOperacion(
    val operacion: OperacionEntity,
    /** Avisos que no impiden guardar: se enseñan en la revisión. */
    val avisos: List<AvisoRevision> = emptyList()
)

enum class AvisoRevision(val texto: String) {
    PRECIO_DE_HOY("El precio es el de hoy, no el del día de la operación. Si lo sabes, escribe el precio de esa compra o venta."),
    VENTA_SIN_ORIGEN("En esa fecha no tenías registradas tantas unidades. Puedes guardarla igualmente si te falta alguna compra por apuntar."),
    LECTURA_AMBIGUA("Uno de los números se puede leer de dos maneras (1.234 como mil doscientos treinta y cuatro o como 1,234). Comprueba las cifras antes de guardar."),
    PRECIO_LEJANO("El precio que has escrito se aleja mucho del precio de mercado de ahora. Comprueba que no sobra ni falta un cero o una coma."),
    SALDO_SIN_PRECIO("Sin precio medio no se puede saber cuánto ganabas ya. El resultado de cada periodo contará desde hoy."),
    SALDO_SIN_PRECIO_CON_FECHA("Sin precio medio no se puede saber cuánto ganabas ya. El resultado de cada periodo contará desde la fecha que has puesto.")
}

sealed interface Revision {
    data class Lista(val borrador: BorradorOperacion) : Revision
    data class Errores(val errores: List<String>) : Revision
}

/**
 * Valida la entrada y construye el borrador con un [id] estable (el mismo en cada intento de guardar).
 *
 * - Editar sin tocar cifras (por ejemplo, solo la nota) conserva importe, precio y unidades exactos de [original].
 * - [ahora] fija la fecha de «hoy» al abrir la revisión; [finDeHoy] es el último instante del día local:
 *   no se aceptan operaciones futuras.
 * - [mismasCripto] son las operaciones de esa cripto sin la que se edita, para avisar de ventas sin origen
 *   con las unidades que había **en esa fecha**, no las de hoy.
 */
fun revisar(
    entrada: EntradaOperacion,
    id: String,
    ahora: Long,
    finDeHoy: Long,
    original: OperacionEntity? = null,
    cifrasTocadas: Boolean = true,
    mismasCripto: List<OperacionEntity> = emptyList()
): Revision {
    val errores = mutableListOf<String>()
    val avisos = mutableListOf<AvisoRevision>()
    if (entrada.textos.any(EntradaDecimal::esAmbiguo)) avisos += AvisoRevision.LECTURA_AMBIGUA

    val fecha = when {
        entrada.fecha != null -> entrada.fecha
        entrada.tipo == TipoEntrada.SALDO_INICIAL -> FECHA_DESCONOCIDA
        else -> ahora
    }
    if (fecha > finDeHoy) errores += "La fecha no puede ser futura"
    val nota = entrada.nota.trim().takeIf { it.isNotEmpty() }

    if (entrada.tipo == TipoEntrada.SALDO_INICIAL) {
        val unidades = entrada.cantidad
        if (unidades == null || unidades <= 0.0) errores += "Revisa la cantidad"
        if (entrada.precio != null && entrada.precio <= 0.0) errores += "Revisa el precio medio"
        if (errores.isNotEmpty() || unidades == null) return Revision.Errores(errores)
        val conservar = original != null && original.esSaldoInicial && !cifrasTocadas
        val precio = entrada.precio ?: entrada.precioMercado ?: 0.0
        if (entrada.precio == null) {
            avisos += if (fecha == FECHA_DESCONOCIDA) AvisoRevision.SALDO_SIN_PRECIO else AvisoRevision.SALDO_SIN_PRECIO_CON_FECHA
        }
        val operacion = if (conservar) {
            original!!.copy(fecha = fecha, nota = nota)
        } else {
            OperacionEntity(
                id = original?.id ?: id,
                nombreCriptomoneda = entrada.cripto,
                importeEuros = MotorFinanciero.producto(unidades, precio),
                precioUnidad = precio,
                fecha = fecha,
                esVenta = false,
                totalUnidades = unidades,
                esSaldoInicial = true,
                precioMedioConocido = entrada.precio != null,
                nota = nota,
                revision = original?.revision ?: 0,
                creada = original?.creada ?: ahora
            )
        }
        if (!operacion.importeEuros.isFinite()) return Revision.Errores(listOf("Revisa la cantidad y el precio medio"))
        return Revision.Lista(BorradorOperacion(operacion, avisos))
    }

    val esVenta = entrada.tipo == TipoEntrada.VENTA
    val precio = entrada.precio
    if (precio == null || precio <= 0.0) errores += "Revisa el precio"
    val cantidad = entrada.cantidad
    if (cantidad == null || cantidad <= 0.0) errores += if (entrada.enUnidades) "Revisa las unidades" else "Revisa el importe"
    if (errores.isNotEmpty() || precio == null || cantidad == null) return Revision.Errores(errores)

    val conservar = original != null && !original.esSaldoInicial && original.esVenta == esVenta && !cifrasTocadas
    val (importe, unidades) = when {
        conservar -> original!!.importeEuros to original.totalUnidades
        entrada.enUnidades -> MotorFinanciero.producto(cantidad, precio) to cantidad
        else -> cantidad to MotorFinanciero.unidades(cantidad, precio)
    }
    val precioFinal = if (conservar) original!!.precioUnidad else precio
    if (!importe.isFinite() || !unidades.isFinite() || unidades <= 0.0) return Revision.Errores(listOf("Revisa el importe y el precio"))

    val comision = entrada.comision
    if (comision == null || comision < 0.0 || (esVenta && comision > importe)) return Revision.Errores(listOf("Revisa la comisión"))

    // Un precio automático es el de ahora: en una fecha pasada no es el que se pagó
    if (!entrada.precioManual && !conservar && entrada.fecha != null && esDiaAnterior(entrada.fecha, finDeHoy)) {
        avisos += AvisoRevision.PRECIO_DE_HOY
    }
    // Solo en operaciones recientes: el precio de hace años no se parece al de hoy
    if (entrada.precioManual && !conservar && entrada.precioMercado != null && entrada.precioMercado > 0 &&
        fecha > finDeHoy - SIETE_DIAS_MS && precio / entrada.precioMercado !in 0.5..2.0) {
        avisos += AvisoRevision.PRECIO_LEJANO
    }

    val operacion = OperacionEntity(
        id = original?.id ?: id,
        nombreCriptomoneda = entrada.cripto,
        importeEuros = importe,
        precioUnidad = precioFinal,
        fecha = fecha,
        esVenta = esVenta,
        totalUnidades = unidades,
        comisionEuros = comision,
        nota = nota,
        revision = original?.revision ?: 0,
        creada = original?.creada ?: ahora
    )
    if (esVenta && MotorFinanciero.unidadesQueQuedan(mismasCripto.filter { it.fecha <= operacion.momento }) < unidades) {
        avisos += AvisoRevision.VENTA_SIN_ORIGEN
    }
    return Revision.Lista(BorradorOperacion(operacion, avisos))
}

/** true si [fecha] cae antes del día de hoy (hoy empieza un día antes de [finDeHoy]). */
private fun esDiaAnterior(fecha: Long, finDeHoy: Long) = fecha <= finDeHoy - DIA_MS
