package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.components.VigilarCambios
import com.josemanuel.monera.ui.components.UnaVez
import com.josemanuel.monera.ui.components.AccionAviso
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.josemanuel.monera.data.MotorFinanciero
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.nuevoIdOperacion
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.ui.components.Aviso
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.AvisoSuave
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.SeccionDesplegable
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.colorPanelHoja
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.data.AvisoRevision
import com.josemanuel.monera.data.BorradorOperacion
import com.josemanuel.monera.data.EntradaDecimal
import com.josemanuel.monera.data.EntradaOperacion
import com.josemanuel.monera.data.Revision
import com.josemanuel.monera.data.TipoEntrada
import com.josemanuel.monera.data.revisar
import com.josemanuel.monera.viewmodel.ResultadoGuardado
import kotlinx.coroutines.launch
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.doble
import com.josemanuel.monera.data.redondear
import com.josemanuel.monera.data.textoPlano

/** Tipos de operación que se pueden registrar en el formulario. */
enum class TipoOperacion(val etiqueta: String) {
    COMPRA("Comprar"),
    VENTA("Vender"),
    SALDO_INICIAL("Saldo inicial")
}

/** Lo que cabe en la nota de una operación. */
private const val MAXIMO_NOTA = 200

/** Importes rápidos del formulario, en euros. */
private val IMPORTES_RAPIDOS = listOf(50, 100, 250, 500)

/**
 * Formulario de operación: comprar, vender o registrar un saldo inicial. El importe se puede escribir
 * en euros o en unidades; la comisión y la nota son opcionales; antes de guardar se revisa en una hoja.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioNuevaOperacion(
    /** Guarda la operación revisada y avisa de cómo acabó (en Android, OperacionViewModel.guardar). */
    onGuardar: (OperacionEntity, (ResultadoGuardado) -> Unit) -> Unit,
    criptoInicial: Criptomoneda?,
    monedas: List<MonedaMercado>,
    onVolver: () -> Unit,
    onGuardada: () -> Unit,
    onAviso: (Aviso) -> Unit = {},
    /** Operación que se edita: el formulario sale relleno con sus datos y la guarda con el mismo id. */
    operacionEditar: OperacionEntity? = null,
    /** Operaciones guardadas y movimientos de staking, para avisar de lo que quedará disponible. */
    operaciones: List<OperacionEntity> = emptyList(),
    /** Lo que el servidor no acepta se queda en Mis operaciones para revisarlo (Android); si no, se reintenta desde el aviso. */
    rechazadasEnOperaciones: Boolean = false,
    /** Para quien llega diciendo que ya tiene criptos. */
    empezarPorSaldo: Boolean = false,
    /** Fecha de la venta a la que le falta la compra que se va a apuntar: sin ella, la compra no la cubre. */
    ventaSinCompra: Long? = null
) {
    val editando = operacionEditar
    val criptoEditada = editando?.let { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }
    var criptoSeleccionada by rememberSaveable {
        mutableStateOf(criptoEditada ?: criptoInicial ?: Criptomoneda.entries.first())
    }
    var tipo by rememberSaveable {
        mutableStateOf(
            when {
                editando == null -> if (empezarPorSaldo) TipoOperacion.SALDO_INICIAL else TipoOperacion.COMPRA
                editando.esSaldoInicial -> TipoOperacion.SALDO_INICIAL
                editando.esVenta -> TipoOperacion.VENTA
                else -> TipoOperacion.COMPRA
            }
        )
    }
    val esOperacion = editando != null && !editando.esSaldoInicial
    var importeEuros by rememberSaveable {
        mutableStateOf(if (esOperacion) formatearUnidadesEditable(editando!!.importeEuros) else "")
    }
    // El importe se puede escribir en unidades de la cripto; entonces este campo guarda las unidades
    var enUnidades by rememberSaveable { mutableStateOf(false) }
    var unidadesTexto by rememberSaveable { mutableStateOf("") }
    var precioUnidad by rememberSaveable {
        mutableStateOf(if (esOperacion) formatearUnidadesEditable(editando!!.precioUnidad) else "")
    }
    // Al editar se respeta el precio guardado: no se sustituye por el de mercado
    var precioEditado by rememberSaveable { mutableStateOf(editando != null) }
    // Campos del saldo inicial: unidades que ya se tienen y precio medio (opcional)
    var cantidadSaldo by rememberSaveable {
        mutableStateOf(if (editando?.esSaldoInicial == true) formatearUnidadesEditable(editando.totalUnidades) else "")
    }
    var precioMedio by rememberSaveable {
        mutableStateOf(
            if (editando?.esSaldoInicial == true && editando.precioMedioConocido) formatearUnidadesEditable(editando.precioUnidad) else ""
        )
    }
    var fecha by rememberSaveable { mutableStateOf(if (editando == null) ventaSinCompra else editando.takeUnless { it.sinFecha() }?.fecha) }
    var mostrarCalendario by rememberSaveable { mutableStateOf(false) }
    // Comisión y nota (opcionales); la sección se abre sola si la operación editada ya las tenía
    var comision by rememberSaveable {
        mutableStateOf(editando?.comisionEuros?.takeIf { it > 0 }?.let { formatearUnidadesEditable(it) } ?: "")
    }
    var nota by rememberSaveable { mutableStateOf(editando?.nota.orEmpty()) }
    var extrasAbiertos by rememberSaveable { mutableStateOf(comision.isNotEmpty() || nota.isNotEmpty()) }
    // B2: lo que se enseña en la revisión queda congelado aquí y es lo que se guarda
    var borrador by remember { mutableStateOf<BorradorOperacion?>(null) }
    // Id estable del alta: tocar dos veces «Confirmar» escribe el mismo documento, no dos
    val idBorrador = rememberSaveable { nuevoIdOperacion() }
    // Cripto a la que pertenece el precio escrito: al cambiar de cripto ese precio deja de valer
    var criptoDelPrecio by rememberSaveable { mutableStateOf(criptoSeleccionada) }

    val esVenta = tipo == TipoOperacion.VENTA
    val esSaldo = tipo == TipoOperacion.SALDO_INICIAL
    val precioMercado = monedas.find { it.id == criptoSeleccionada.idCoinGecko }?.precioActual

    // Rellena el precio con el de mercado mientras el usuario no lo haya cambiado a mano.
    // Un precio (o precio medio) escrito para otra cripto no se arrastra a la nueva.
    // Durante la revisión no se toca nada: lo revisado está congelado en el borrador.
    LaunchedEffect(criptoSeleccionada, precioMercado) {
        if (criptoSeleccionada != criptoDelPrecio) {
            criptoDelPrecio = criptoSeleccionada
            precioEditado = false
            precioMedio = ""
        }
        if (!precioEditado) {
            precioUnidad = precioMercado?.let { formatearDecimalEditable(it) } ?: ""
        }
    }

    val precioNumero = leerNumero(precioUnidad)
    // Con el importe en unidades, los euros se calculan con el precio
    val importeNumero = if (enUnidades) {
        val u = leerNumero(unidadesTexto)
        if (u != null && precioNumero != null) MotorFinanciero.producto(u, precioNumero).takeIf { it.isFinite() } else null
    } else leerNumero(importeEuros)
    val cantidadSaldoNumero = leerNumero(cantidadSaldo)
    val precioMedioNumero = leerNumero(precioMedio)
    val comisionNumero = if (comision.isBlank()) 0.0 else leerNumero(comision)
    val unidadesOperacion = when {
        enUnidades -> leerNumero(unidadesTexto)
        importeNumero != null && importeNumero > 0 && precioNumero != null && precioNumero > 0 ->
            MotorFinanciero.unidades(importeNumero, precioNumero).takeIf { it.isFinite() }
        else -> null
    }
    val formularioValido = if (esSaldo) {
        cantidadSaldoNumero != null && cantidadSaldoNumero > 0
    } else {
        (if (enUnidades) unidadesTexto.isNotBlank() else importeEuros.isNotBlank()) && precioUnidad.isNotBlank() && unidadesOperacion != null && unidadesOperacion > 0
    }

    // Unidades que tienes de esta cripto sin contar la operación que se edita
    val lasDemas = remember(operaciones, criptoSeleccionada, editando) {
        operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == criptoSeleccionada && (editando == null || it.id != editando.id) }
    }
    val unidadesActuales = remember(lasDemas) { MotorFinanciero.unidadesQueQuedan(lasDemas) }

    // Avisa sin bloquear: puede faltar por apuntar alguna compra
    val vendeDeMas = esVenta && unidadesOperacion != null && unidadesOperacion > unidadesActuales
    val ventaPorCubrir = ventaSinCompra?.takeIf { tipo == TipoOperacion.COMPRA && criptoSeleccionada == criptoInicial }
    val noLaCubre = ventaPorCubrir != null && diaLocal(fecha ?: ahoraMs()) > diaLocal(ventaPorCubrir)

    // Al editar, si no se toca ninguna cifra (solo la nota, la fecha o la comisión) se conservan
    // importe, precio y unidades exactos: no se recalculan desde los euros (C07)
    val textosIniciales = remember {
        listOf(importeEuros, precioUnidad, cantidadSaldo, precioMedio)
    }
    // Lo escrito, para preguntar antes de salir. El precio de mercado lo pone Monera: solo cuenta el escrito a mano
    val escrito = listOf(
        importeEuros, unidadesTexto, cantidadSaldo, precioMedio, comision, nota, fecha?.toString().orEmpty(),
        if (precioEditado) precioUnidad else "",
        if (editando != null) "$tipo ${criptoSeleccionada.name}" else ""
    ).joinToString("\n")
    val escritoAlAbrir = rememberSaveable { escrito }
    var guardado by remember { mutableStateOf(false) }
    val alGuardar = remember { UnaVez() }
    VigilarCambios(!guardado && escrito != escritoAlAbrir)

    val cifrasTocadas = editando == null || enUnidades || criptoSeleccionada != criptoEditada ||
        listOf(importeEuros, precioUnidad, cantidadSaldo, precioMedio) != textosIniciales ||
        (editando.esVenta != esVenta) || (editando.esSaldoInicial != esSaldo)

    fun abrirRevision() {
        val entrada = EntradaOperacion(
            cripto = criptoSeleccionada.name,
            tipo = when (tipo) {
                TipoOperacion.COMPRA -> TipoEntrada.COMPRA
                TipoOperacion.VENTA -> TipoEntrada.VENTA
                TipoOperacion.SALDO_INICIAL -> TipoEntrada.SALDO_INICIAL
            },
            cantidad = if (esSaldo) cantidadSaldoNumero else if (enUnidades) leerNumero(unidadesTexto) else leerNumero(importeEuros),
            enUnidades = !esSaldo && enUnidades,
            // Un precio medio escrito pero ilegible cuenta como inválido (-1), no como «sin indicar»
            precio = if (esSaldo) (if (precioMedio.isBlank()) null else precioMedioNumero ?: -1.0) else precioNumero,
            precioManual = esSaldo || precioEditado,
            fecha = fecha,
            comision = if (esSaldo) 0.0 else comisionNumero,
            nota = if (esSaldo) "" else nota,
            precioMercado = precioMercado,
            textos = if (esSaldo) listOf(cantidadSaldo, precioMedio).filter { cifrasTocadas } else listOf(if (enUnidades) unidadesTexto else importeEuros, if (precioEditado) precioUnidad else "", comision)
                .filter { cifrasTocadas }
        )
        val ahora = ahoraMs()
        val mismas = operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == criptoSeleccionada && it.id != editando?.id }
        when (val r = revisar(entrada, idBorrador, ahora, finDelDia(ahora), editando, cifrasTocadas, mismas)) {
            is Revision.Lista -> borrador = r.borrador
            is Revision.Errores -> onAviso(Aviso("No se puede guardar todavía", r.errores.joinToString(" · "), esError = true))
        }
    }

    /** Guarda y avisa cuando responde el servidor (o a los 3 s, si no hay conexión): B1. */
    fun enviar(op: OperacionEntity, titulo: String, detalle: String) {
        onGuardar(op) { resultado ->
            onAviso(
                when (resultado) {
                    ResultadoGuardado.SUBIDO -> Aviso(titulo, detalle)
                    ResultadoGuardado.EN_EL_MOVIL -> Aviso("Guardado sin conexión", "Se subirá cuando vuelva la red · $detalle")
                    ResultadoGuardado.RECHAZADO -> if (rechazadasEnOperaciones) {
                        Aviso("No se ha podido guardar", "Lo tienes en Mis operaciones para reintentarlo", esError = true)
                    } else {
                        Aviso("No se ha podido guardar", detalle, esError = true, accion = AccionAviso("Reintentar") { enviar(op, titulo, detalle) })
                    }
                }
            )
        }
    }

    /** Guarda exactamente lo revisado. */
    fun guardar(revisado: BorradorOperacion) {
        val op = revisado.operacion
        val cripto = Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)
        val simbolo = cripto?.simbolo ?: op.nombreCriptomoneda
        val (titulo, detalle) = when {
            op.esSaldoInicial -> (if (editando != null) "Cambios guardados" else "Saldo inicial guardado") to
                "${formatearUnidades(op.totalUnidades)} $simbolo"
            else -> (if (editando != null) "Cambios guardados" else "Operación guardada") to
                "${if (op.esVenta) "Venta" else "Compra"} de ${formatearUnidades(op.totalUnidades)} $simbolo · ${formatearEuros(op.importeEuros)}"
        }
        guardado = true
        enviar(op, titulo, detalle)
        onGuardada()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = if (editando != null) "Editar operación" else "Nueva operación", onVolver = onVolver)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = margenPantalla()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelectorSegmentado(
                opciones = TipoOperacion.entries.map { it.etiqueta },
                seleccion = tipo.ordinal,
                onSeleccion = { tipo = TipoOperacion.entries[it] }
            )

            SelectorCripto(
                seleccionada = criptoSeleccionada,
                precioMercado = precioMercado,
                onSeleccion = { criptoSeleccionada = it }
            )

            // Importe (o cantidad, en el saldo inicial) grande
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Medidas.radioPanel))
                    .background(colorPanel())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when (tipo) {
                            TipoOperacion.COMPRA -> "¿Cuánto inviertes?"
                            TipoOperacion.VENTA -> "¿Cuánto vendes?"
                            TipoOperacion.SALDO_INICIAL -> "¿Cuántos ${criptoSeleccionada.simbolo} tienes ya?"
                        },
                        style = EstilosMonera.sub.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (!esSaldo) {
                        // Cambia entre escribir euros o unidades, convirtiendo lo ya escrito
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colorCarril())
                                .clickable(onClickLabel = "Cambiar entre euros y unidades") {
                                    if (enUnidades) {
                                        importeEuros = importeNumero?.let { formatearDecimalEditable(it) } ?: ""
                                    } else {
                                        unidadesTexto = unidadesOperacion?.let { formatearUnidadesEditable(redondearUnidades(it)) } ?: ""
                                    }
                                    enUnidades = !enUnidades
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                if (enUnidades) criptoSeleccionada.simbolo else "€",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(IconosMonera.Alternar, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                when {
                    esSaldo -> CampoImporte(valor = cantidadSaldo, onValorChange = { cantidadSaldo = it }, sufijo = criptoSeleccionada.simbolo, nombre = "Cantidad de ${criptoSeleccionada.simbolo}")
                    enUnidades -> CampoImporte(valor = unidadesTexto, onValorChange = { unidadesTexto = it }, sufijo = criptoSeleccionada.simbolo, nombre = "Cantidad de ${criptoSeleccionada.simbolo}")
                    else -> CampoImporte(valor = importeEuros, onValorChange = { importeEuros = it }, nombre = "Importe en euros")
                }
                when {
                    esSaldo -> ElegirLectura(cantidadSaldo) { cantidadSaldo = it }
                    enUnidades -> ElegirLectura(unidadesTexto) { unidadesTexto = it }
                    else -> ElegirLectura(importeEuros) { importeEuros = it }
                }
                // Conversión: unidades que recibes o vendes, o euros que equivalen
                Text(
                    text = when {
                        esSaldo -> when {
                            cantidadSaldoNumero == null -> "Escribe cuántos tienes"
                            precioMercado == null -> "Precio de hoy no disponible"
                            else -> "≈ ${formatearEuros(cantidadSaldoNumero * precioMercado)} al precio de hoy"
                        }
                        enUnidades -> "≈ ${formatearEuros(importeNumero ?: 0.0)}"
                        else -> "${if (esVenta) "Vendes" else "Recibes"} ${formatearUnidades(unidadesOperacion ?: 0.0)} ${criptoSeleccionada.simbolo}"
                    },
                    textAlign = TextAlign.Center,
                    style = EstilosMonera.sub.copy(fontSize = 13.sp, fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!esSaldo) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        IMPORTES_RAPIDOS.forEach { cantidad ->
                            ChipRapido("$cantidad €") {
                                enUnidades = false
                                importeEuros = cantidad.toString()
                            }
                        }
                        // Vender todo lo que tienes de esta cripto
                        if (esVenta && unidadesActuales > 0) {
                            ChipRapido("Todo") {
                                enUnidades = true
                                unidadesTexto = formatearUnidadesEditable(redondearUnidades(unidadesActuales))
                            }
                        }
                    }
                }
            }

            // Precio por unidad (o precio medio), fecha y, en compras y ventas, la comisión y la nota
            Panel {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.heightIn(min = 50.dp).padding(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (esSaldo) "Precio medio" else "Precio por unidad",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        if (esSaldo) {
                            Spacer(modifier = Modifier.width(8.dp))
                            EtiquetaOpcional()
                        }
                    }
                    CampoPequeno(
                        valor = if (esSaldo) precioMedio else precioUnidad,
                        onValorChange = {
                            if (esSaldo) {
                                precioMedio = it
                            } else {
                                precioUnidad = it
                                precioEditado = true
                            }
                        },
                        vacio = if (esSaldo) "Sin indicar" else "0,00",
                        nombre = if (esSaldo) "Precio medio en euros" else "Precio por unidad en euros"
                    )
                }
                if (esSaldo) ElegirLectura(precioMedio) { precioMedio = it }
                // El de mercado lo ha puesto Monera: ese no se pregunta
                else if (precioEditado && precioUnidad != textosIniciales[1]) ElegirLectura(precioUnidad) { precioUnidad = it }
                Divisor()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clickable(onClickLabel = "Cambiar la fecha") { mostrarCalendario = true }
                        .padding(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text(text = "Fecha", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (esSaldo) {
                            Spacer(modifier = Modifier.width(8.dp))
                            EtiquetaOpcional()
                        }
                    }
                    Text(
                        text = fecha?.let { formatearFecha(it) } ?: if (esSaldo) "Sin fecha" else "Hoy",
                        style = EstilosMonera.valorPar
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(IconosMonera.Calendario, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                if (!esSaldo) {
                    Divisor()
                    SeccionDesplegable(
                        titulo = if (comisionNumero != null && comisionNumero > 0 || nota.isNotBlank()) "Comisión y nota · añadidas" else "Comisión y nota",
                        abierta = extrasAbiertos,
                        onCambio = { extrasAbiertos = it }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 46.dp)) {
                            Text("Comisión", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            CampoPequeno(valor = comision, onValorChange = { comision = it }, vacio = "0,00", nombre = "Comisión en euros")
                        }
                        ElegirLectura(comision) { comision = it }
                        Divisor()
                        BasicTextField(
                            value = nota,
                            onValueChange = { nota = it.take(MAXIMO_NOTA) },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            decorationBox = { campo ->
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                                    if (nota.isEmpty()) {
                                        Text("Nota (por ejemplo, el exchange)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    campo()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Nota" }
                        )
                        if (nota.length >= MAXIMO_NOTA / 2) Text(
                            "${nota.length} de $MAXIMO_NOTA caracteres",
                            style = EstilosMonera.sub,
                            color = if (nota.length == MAXIMO_NOTA) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }
            }

            // Lo que tendrás después de la operación. Si vendes más de lo que tienes, lo dice el pie
            if (!esSaldo && unidadesOperacion != null && unidadesOperacion > 0) {
                // Con su fecha: una compra anterior a una venta sin origen la cubre, y entonces no queda en la cartera
                val despues = MotorFinanciero.unidadesQueQuedan(lasDemas + OperacionEntity(
                    nombreCriptomoneda = criptoSeleccionada.name, importeEuros = importeNumero ?: 0.0, precioUnidad = precioNumero ?: 0.0,
                    fecha = fecha ?: ahoraMs(), esVenta = esVenta, totalUnidades = unidadesOperacion
                ))
                val simbolo = criptoSeleccionada.simbolo
                if (!vendeDeMas && (esVenta || despues > unidadesActuales)) {
                    // Si toda la compra cubre una venta anterior, la cartera no cambia y no hay nada que decir
                    val valor = precioMercado?.let { " (≈ ${formatearEuros(despues * it)})" } ?: ""
                    AvisoSuave("Después tendrás ${formatearUnidades(despues)} $simbolo$valor")
                }
            }

            if (ventaPorCubrir != null && !noLaCubre) AvisoSuave(
                "Pon la fecha y el precio de cuando compraste. Para cubrir la venta tiene que ser del ${formatearFecha(ventaPorCubrir)} o anterior."
            )

            if (esSaldo) {
                Text(
                    text = if (precioMedioNumero == null) {
                        "Sin precio medio no se puede saber cuánto ganabas ya: el resultado contará desde " +
                            if (fecha == null) "hoy." else "la fecha que has puesto."
                    } else {
                        "Coste total: ${formatearEuros((cantidadSaldoNumero ?: 0.0) * precioMedioNumero)}. No cuenta como dinero invertido."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        val aviso = when {
            vendeDeMas && unidadesActuales <= 0 -> "No tienes ${criptoSeleccionada.simbolo} apuntados. ¿Te falta alguna compra?"
            vendeDeMas -> "Solo tienes ${formatearUnidades(unidadesActuales)} ${criptoSeleccionada.simbolo} apuntados. ¿Te falta alguna compra?"
            noLaCubre && ventaPorCubrir != null -> "Esta compra es posterior a la venta del ${formatearFecha(ventaPorCubrir)}, así que no la cubre."
            else -> null
        }
        PieAcciones(aviso = aviso?.let { { AvisoSuave(it, error = true) } }) {
            BotonPrincipal(
                texto = when {
                    editando != null -> "Revisar cambios"
                    tipo == TipoOperacion.COMPRA -> "Revisar compra"
                    tipo == TipoOperacion.VENTA -> "Revisar venta"
                    else -> "Revisar saldo inicial"
                },
                onClick = ::abrirRevision,
                icono = Icons.Default.Check,
                activo = formularioValido,
                modifier = Modifier.weight(1f)
            )
        }
    }

    borrador?.let { revisado ->
        val op = revisado.operacion
        val cripto = Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)
        val simbolo = cripto?.simbolo ?: op.nombreCriptomoneda
        HojaInferior(titulo = if (editando != null) "Revisa los cambios" else "Revisa la operación", onCerrar = { borrador = null }) {
            Panel(color = colorPanelHoja()) {
                FilaPar("Tipo", if (op.esSaldoInicial) "Saldo inicial" else if (op.esVenta) "Venta" else "Compra")
                Divisor()
                FilaPar("Criptomoneda", cripto?.let { "${it.nombre} · ${it.simbolo}" } ?: op.nombreCriptomoneda)
                Divisor()
                if (op.esSaldoInicial) {
                    FilaPar("Cantidad", "${formatearUnidades(op.totalUnidades)} $simbolo")
                    Divisor()
                    FilaPar("Precio medio", if (op.precioMedioConocido) formatearPrecio(op.precioUnidad) else "El de hoy (${formatearPrecio(op.precioUnidad)})")
                } else {
                    FilaPar("Importe", formatearEuros(op.importeEuros))
                    Divisor()
                    FilaPar("Precio por unidad", formatearPrecio(op.precioUnidad))
                    Divisor()
                    FilaPar("Unidades", "${formatearUnidades(op.totalUnidades)} $simbolo")
                    if (op.comisionEuros > 0) {
                        Divisor()
                        FilaPar("Comisión", formatearEuros(op.comisionEuros))
                    }
                    Divisor()
                    // Lo que sale de tu bolsillo en una compra, o lo que recibes en una venta
                    FilaPar(if (op.esVenta) "Recibes" else "Total", formatearEuros(op.importeNeto))
                }
                Divisor()
                FilaPar("Fecha", if (op.sinFecha()) "Sin fecha" else formatearFecha(op.fecha))
                op.nota?.let {
                    Divisor()
                    FilaPar("Nota", it)
                }
            }
            revisado.avisos.forEach { aviso ->
                Spacer(modifier = Modifier.height(8.dp))
                AvisoSuave(aviso.texto, error = aviso != AvisoRevision.SALDO_SIN_PRECIO && aviso != AvisoRevision.SALDO_SIN_PRECIO_CON_FECHA)
            }
            Spacer(modifier = Modifier.height(16.dp))
            BotonPrincipal(
                texto = when {
                    AvisoRevision.PRECIO_DE_HOY in revisado.avisos -> "Guardar con el precio de hoy"
                    editando != null -> "Guardar cambios"
                    else -> "Confirmar y guardar"
                },
                onClick = {
                    alGuardar.hacer {
                        borrador = null
                        guardar(revisado)
                    }
                },
                icono = Icons.Default.Check,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (mostrarCalendario) {
        val estadoCalendario = rememberDatePickerState(
            initialSelectedDateMillis = fecha ?: ahoraMs(),
            // Solo operaciones ya hechas: no se pueden elegir días futuros (C08)
            selectableDates = HastaHoy
        )
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    fecha = estadoCalendario.selectedDateMillis?.let { fechaLocalDesdeCalendario(it) }
                    mostrarCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                // En el saldo inicial la fecha es opcional: se puede quitar
                if (esSaldo && fecha != null) {
                    TextButton(onClick = {
                        fecha = null
                        mostrarCalendario = false
                    }) { Text("Sin fecha") }
                } else {
                    TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
                }
            }
        ) {
            DatePicker(state = estadoCalendario)
        }
    }
}

/** Días seleccionables en el calendario: hasta hoy (el calendario trabaja en medianoches UTC). */
@OptIn(ExperimentalMaterial3Api::class)
private object HastaHoy : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        utcTimeMillis.floorDiv(86_400_000L) <= diaLocal(ahoraMs())

    override fun isSelectableYear(year: Int): Boolean = year <= formatearFechaPatron(ahoraMs(), "yyyy").toInt()
}

/** Redondea unidades a 18 decimales para mostrarlas en el campo sin ruido de coma flotante. */
private fun redondearUnidades(valor: Double): Double =
    valor.decimal().redondear(18).doble()

/** Píldora de importe rápido (50 €, 100 €…). */
@Composable
private fun ChipRapido(texto: String, onClick: () -> Unit) {
    Text(
        text = texto,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(CircleShape)
            .background(colorCarril())
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

/** Campo numérico pequeño alineado a la derecha, con el símbolo €. */
@Composable
private fun CampoPequeno(valor: String, onValorChange: (String) -> Unit, vacio: String, nombre: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = valor,
            onValueChange = onValorChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = EstilosMonera.valorPar.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { campo ->
                Box(contentAlignment = Alignment.CenterEnd) {
                    if (valor.isEmpty()) {
                        Text(text = vacio, style = EstilosMonera.valorPar, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    campo()
                }
            },
            modifier = Modifier.widthIn(min = 60.dp, max = 130.dp).semantics { contentDescription = nombre }
        )
        Text(text = " €", style = EstilosMonera.valorPar)
    }
}

/** «70,000» puede ser 70 o 70.000: se pregunta, y lo elegido se escribe de forma que no quede duda. */
@Composable
fun ElegirLectura(texto: String, onElegir: (String) -> Unit) {
    val (decimales, miles) = EntradaDecimal.lecturas(texto) ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Text("¿Qué cantidad es?", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf(decimales, miles).forEach { v -> ChipRapido(formatearUnidades(v)) { onElegir(EntradaDecimal.sinDuda(v)) } }
    }
}

/** Etiqueta pequeña que marca un campo como opcional. */
@Composable
fun EtiquetaOpcional() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colorCarril(),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = "Opcional",
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

/** Importe en euros (o, con sufijo, una cantidad de cripto) en tamaño grande y fino, como las cifras de la app. */
@Composable
private fun CampoImporte(valor: String, onValorChange: (String) -> Unit, sufijo: String? = null, nombre: String) {
    // Un número largo reduce la letra para verse entero: cortado por la izquierda parece otro
    val caben = 9 / LocalDensity.current.fontScale.coerceAtLeast(1f)
    val ajuste = (caben / valor.length.coerceAtLeast(1)).coerceIn(0.4f, 1f)
    val estilo = EstilosMonera.cifra.let { it.copy(color = MaterialTheme.colorScheme.onSurface, fontSize = it.fontSize * ajuste) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = valor,
            onValueChange = onValorChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = estilo,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { campo ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (valor.isEmpty()) {
                        Text("0", style = estilo.copy(color = MaterialTheme.colorScheme.outline))
                    }
                    campo()
                }
            },
            // El ancho se ajusta al número escrito para que el símbolo quede pegado a él
            modifier = Modifier
                .weight(1f, fill = false)
                .width(IntrinsicSize.Min)
                .widthIn(min = 24.dp, max = 240.dp)
                .semantics { contentDescription = nombre }
        )
        Text(
            text = if (sufijo == null) " €" else " $sufijo",
            style = if (sufijo == null) estilo.copy(color = if (valor.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface)
            else estilo.copy(fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
    }
}

/** Fila con la cripto elegida; al pulsarla sube una hoja inferior con buscador y la lista de criptomonedas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorCripto(
    seleccionada: Criptomoneda,
    precioMercado: Double?,
    onSeleccion: (Criptomoneda) -> Unit
) {
    var hojaAbierta by rememberSaveable { mutableStateOf(false) }

    Surface(
        onClick = { hojaAbierta = true },
        shape = RoundedCornerShape(Medidas.radioPanel),
        color = colorPanel(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            LogoCripto(cripto = seleccionada, tamano = 38.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(
                    text = "${seleccionada.nombre} · ${seleccionada.simbolo}",
                    style = EstilosMonera.nombre
                )
                Text(
                    text = precioMercado?.let { "Precio actual: ${formatearPrecio(it).replace(' ', '\u00A0')}" } ?: "Precio actual no disponible",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Cambiar criptomoneda")
        }
    }

    if (hojaAbierta) {
        val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val alcance = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { hojaAbierta = false },
            sheetState = estadoHoja,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            HojaSeleccionCripto(
                seleccionada = seleccionada,
                onSeleccion = { cripto ->
                    onSeleccion(cripto)
                    alcance.launch { estadoHoja.hide() }.invokeOnCompletion { hojaAbierta = false }
                }
            )
        }
    }
}

/** Contenido de la hoja: título, buscador por nombre o símbolo y la lista filtrada. */
@Composable
fun HojaSeleccionCripto(
    seleccionada: Criptomoneda,
    onSeleccion: (Criptomoneda) -> Unit
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    val consulta = busqueda.trim()
    val filtradas = Criptomoneda.entries.filter {
        consulta.isEmpty() ||
            it.nombre.contains(consulta, ignoreCase = true) ||
            it.simbolo.contains(consulta, ignoreCase = true)
    }

    // Altura fija (máxima de la hoja): al filtrar, la hoja no se encoge y los resultados quedan arriba.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
    ) {
        Text(
            text = "Elige criptomoneda",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 14.dp)
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            ) {
                if (busqueda.isEmpty()) {
                    Text(
                        text = "Buscar por nombre o símbolo",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filtradas.isEmpty()) {
            Text(
                text = "No hay criptomonedas que coincidan con «$consulta»",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filtradas, key = { it.name }) { cripto ->
                    FilaCriptoHoja(
                        cripto = cripto,
                        elegida = cripto == seleccionada,
                        onClick = { onSeleccion(cripto) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaCriptoHoja(cripto: Criptomoneda, elegida: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (elegida) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        LogoCripto(cripto = cripto, tamano = 36.dp)
        Text(
            text = cripto.nombre,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (elegida) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        )
        Text(
            text = cripto.simbolo,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(modifier = Modifier.padding(start = 10.dp).size(20.dp)) {
            if (elegida) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Seleccionada",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}


/** Lee un número escrito por el usuario: admite coma decimal y puntos de miles ("2.000,5"). Ver EntradaDecimal. */
fun leerNumero(texto: String): Double? = EntradaDecimal.leer(texto)

/** Cantidad de cripto con coma decimal, sin separador de miles y sin ceros sobrantes, para poder editarla. */
private fun formatearUnidadesEditable(valor: Double): String =
    valor.decimal().textoPlano().replace('.', ',')

/** Número con coma decimal y sin separador de miles, para poder editarlo. */
fun formatearDecimalEditable(valor: Double): String = formatearUnidadesEditable(valor)

