package com.josemanuel.monera.ui.escritorio

import com.josemanuel.monera.ui.components.BotonIcono
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import com.josemanuel.monera.ui.screens.EstadoTramo
import com.josemanuel.monera.viewmodel.EstadoPreciosDia
import com.josemanuel.monera.viewmodel.MercadoUiState
import androidx.compose.ui.semantics.semantics
import com.josemanuel.monera.ui.components.Medidas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.josemanuel.monera.ui.screens.textoDeLinea
import androidx.compose.ui.input.pointer.pointerHoverIcon
import com.josemanuel.monera.ui.screens.CabeceraGrupo
import com.josemanuel.monera.ui.components.Divisor
import androidx.compose.foundation.layout.heightIn
import com.josemanuel.monera.ui.screens.layoutSangria
import com.josemanuel.monera.ui.screens.recordarGruposAbiertos
import com.josemanuel.monera.ui.screens.gruposDe
import androidx.compose.ui.text.style.TextAlign
import com.josemanuel.monera.ui.screens.Resultado
import androidx.compose.ui.text.style.TextOverflow
import com.josemanuel.monera.ui.screens.textoDeLaSuma
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.screens.TextoLinea
import com.josemanuel.monera.data.LineaTramo
import com.josemanuel.monera.ui.screens.FraseDeLaCuenta
import com.josemanuel.monera.ui.screens.saldoEnganoso
import com.josemanuel.monera.ui.screens.sinCuenta
import com.josemanuel.monera.ui.screens.PilaConCifras
import com.josemanuel.monera.ui.screens.valor
import com.josemanuel.monera.ui.screens.TituloConOjo
import com.josemanuel.monera.data.earn.PosicionConEarn
import com.josemanuel.monera.ui.screens.VistaCripto
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.foundation.layout.offset
import com.josemanuel.monera.ui.screens.datosDePosicion
import com.josemanuel.monera.ui.screens.formatearCantidad
import com.josemanuel.monera.ui.screens.recordarVistaCripto
import com.josemanuel.monera.ui.screens.textoSinGrafica
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.Dp
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.ui.components.Opciones
import androidx.compose.foundation.background
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.data.earn.posicionConEarn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.screens.AvisoHistorico
import com.josemanuel.monera.ui.screens.LocalRecarga
import com.josemanuel.monera.ui.screens.RangoDia
import com.josemanuel.monera.ui.screens.estadisticasMercado
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.screens.formatearPrecio
import com.josemanuel.monera.ui.screens.graficaPrecio
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.viewmodel.EstadoHistorico

/**
 * Una cripto en ordenador: su precio frente a lo que te costó de media y, a la derecha, tu cuenta con ella. Debajo, lo
 * que ha dado cada operación, y al lado, sus datos y los del mercado.
 */
@Composable
fun DetalleCriptoEscritorio(
    cripto: Criptomoneda,
    moneda: MonedaMercado?,
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico>,
    onCargarHistorico: suspend (idCoinGecko: String, dias: Int) -> Unit,
    siguiendo: Boolean,
    onSeguir: (() -> Unit)?,
    onVolver: () -> Unit,
    onOperar: () -> Unit,
    onHistorial: () -> Unit,
    onAvisar: () -> Unit,
    onOperacion: (String) -> Unit,
    estadoMercado: MercadoUiState,
    onCargarHistoricos: suspend (ids: Set<String>, dias: Int) -> Unit,
    preciosDia: Map<Long, EstadoPreciosDia>,
    onCargarPreciosDia: suspend (ids: Set<String>, instantes: Collection<Long>) -> Unit,
    /** El tramo elegido en Cartera, si se llega desde allí. */
    tramo: EstadoTramo?,
    onStaking: () -> Unit
) {
    var periodo by rememberSaveable { mutableStateOf(PeriodoGrafica.SEMANA) }
    LaunchedEffect(cripto, periodo, actualizado / 60_000L, LocalRecarga.current.revision) {
        if (periodo.necesitaHistorico) onCargarHistorico(cripto.idCoinGecko, periodo.dias)
    }
    val propias = remember(operaciones, cripto) { operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto } }
    val posicion = remember(operaciones, stakings, cripto) { posicionConEarn(cripto, operaciones, stakings) }
    val grafica = remember(moneda, periodo, historicos, actualizado) { graficaPrecio(moneda, periodo, historicos, actualizado) }
    val puntos = remember(grafica) { grafica.puntos.map { PuntoEvolucion(it.instante, it.valor) } }
    // Tu precio medio, solo si se ve sin aplastar la gráfica
    val media = posicion.costeMedio?.takeIf { m ->
        val alto = puntos.maxOfOrNull { it.valor } ?: return@takeIf false
        val bajo = puntos.minOf { it.valor }
        m in (bajo - (alto - bajo) * 1.2)..(alto + (alto - bajo) * 1.2)
    }
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val mia = propias.isNotEmpty() || stakings.any { it.criptoCartera == cripto }
    val vista = if (mia) recordarVistaCripto(cripto, operaciones, stakings, preciosEarn, estadoMercado, historicos, onCargarHistoricos, preciosDia, onCargarPreciosDia, tramo) else null

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        val precio: @Composable () -> Unit = {
            BoxWithConstraints(Modifier.fillMaxWidth().background(paleta.campo)) {
                // En una ventana estrecha los botones se quedan en su icono y la leyenda pasa a su propia línea
                val estrecho = maxWidth < 620.dp
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(start = MARGEN - 12.dp, end = MARGEN, top = 24.dp)
                    ) {
                        BotonVolver(onVolver)
                        LogoActivo(cripto, 36.dp)
                        Text(cripto.nombre, style = EstilosMonera.titulo, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Text(cripto.simbolo, style = EstilosMonera.titulo, color = suave, maxLines = 1, softWrap = false)
                        Spacer(Modifier.weight(if (estrecho) 0.01f else 1f))
                        val seguir = if (siguiendo) "Siguiendo" else "Seguir"
                        val estrella = if (siguiendo) Icons.Filled.Star else IconosMonera.Estrella
                        if (estrecho) {
                            if (onSeguir != null) BotonIcono(estrella, seguir, onSeguir)
                            BotonIcono(IconosMonera.Campana, "Avisarme", onAvisar)
                        } else {
                            if (onSeguir != null) BotonSuave(seguir, estrella, onSeguir)
                            BotonSuave("Avisarme", IconosMonera.Campana, onAvisar)
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth().padding(horizontal = MARGEN).padding(top = 10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                moneda?.let { formatearPrecio(it.precioActual) } ?: "—",
                                style = EstilosMonera.cifra.copy(fontSize = 50.sp, lineHeight = 68.sp, letterSpacing = (-2.4).sp), maxLines = 1
                            )
                            val pct = grafica.cambioPorcentaje
                            if (moneda == null) Text("Precio no disponible en este momento", style = MaterialTheme.typography.bodyLarge, color = suave)
                            else if (pct != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                val estilo = EstilosMonera.valor.copy(fontSize = 20.sp)
                                Text(eurosConSigno(moneda.precioActual - moneda.precioActual / (1 + pct / 100)), style = estilo, color = colorCambio(pct))
                                Text(porcentajeConSigno(pct), style = estilo, color = colorCambio(pct))
                                Text("en ${enPalabras(periodo)}", style = MaterialTheme.typography.bodyLarge, color = suave)
                            }
                        }
                    }
                    val leyenda: @Composable () -> Unit = {
                        // Con una sola línea no hay nada que distinguir
                        if (media != null) Row {
                            LeyendaLinea("Precio", 3.dp)
                            Spacer(Modifier.width(20.dp))
                            LeyendaLinea("Tu precio medio de compra, ${privado(formatearPrecio(media))}", 1.5.dp)
                        }
                    }
                    if (estrecho) Box(Modifier.padding(start = MARGEN, top = 10.dp)) { leyenda() }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = if (estrecho) MARGEN - 14.dp else MARGEN, end = if (estrecho) 0.dp else MARGEN).padding(top = 14.dp, bottom = 6.dp)) {
                        if (!estrecho) {
                            leyenda()
                            Spacer(Modifier.weight(1f))
                        }
                        Opciones(PeriodoGrafica.DE_ACTIVO.map { it.etiqueta }, periodo.ordinal, { periodo = PeriodoGrafica.entries[it] }, conCarril = false)
                    }
                    Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).height(280.dp), contentAlignment = Alignment.Center) {
                        when {
                            grafica.cargando -> MonedaCargando()
                            puntos.size >= 2 -> GraficaEscritorio(
                                puntos, periodo, paleta.tinta, MARGEN, Modifier.fillMaxSize(),
                                referencia = media,
                                etiquetaEje = { v, rango -> formatearNumero(v, when { rango >= 8 -> 0; rango >= 0.08 -> 2; rango >= 0.0008 -> 4; else -> 8 }) + " €" },
                                datos = { i ->
                                    val precio = puntos[i].valor
                                    listOfNotNull(
                                        "Precio" to formatearPrecio(precio),
                                        media?.let { "Frente a tu media" to porcentajeConSigno((precio / it - 1) * 100) }
                                    )
                                }
                            )
                            else -> Text(textoSinGrafica(grafica.error), style = MaterialTheme.typography.bodyLarge, color = suave)
                        }
                    }
                }
            }
        }
        if (vista == null) precio() else BoxWithConstraints(Modifier.fillMaxWidth()) {
            DosBloques(if (maxWidth < 1080.dp) ANCHO_CUENTA_ESTRECHA else ANCHO_CUENTA, precio) { TuCuenta(vista, posicion, moneda) }
        }
        Box(Modifier.padding(horizontal = MARGEN)) { AvisoHistorico(listOf(cripto.idCoinGecko), periodo.dias.takeIf { periodo.necesitaHistorico }, historicos) }

        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, top = 26.dp, bottom = 48.dp)) {
            val tuyo: @Composable () -> Unit = {
                TituloSeccion(if (vista == null) "Tus operaciones con ${cripto.nombre}" else "Operación por operación") { if (propias.isNotEmpty()) EnlaceAccion("Ver en Operaciones", onHistorial) }
                when {
                    vista == null -> {
                        TextoVacio("Aún no has comprado ${cripto.nombre}.", Modifier.padding(bottom = 14.dp))
                        BotonCompacto("Apuntar una compra", null, onOperar)
                    }
                    // Sin su cuenta no se sabe lo que ha dado cada una, pero siguen siendo tus operaciones
                    vista.cuenta == null && !vista.cargando && propias.isNotEmpty() -> TablaOperaciones(propias, conActivo = false, onOperacion)
                    else -> TablaPorOperacion(vista, onOperacion)
                }
            }
            val lateral: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                    if (vista != null) Column {
                        TituloSeccion("Tu ${cripto.nombre}")
                        if (posicion.total > 0) LineaCuenta("Unidades", privado("${formatearCantidad(posicion.total)} ${cripto.simbolo}", ""))
                        datosDePosicion(posicion, cripto, conCuenta = vista.cuenta != null, stakings).forEach { (nombre, valor) -> LineaCuenta(nombre, valor) }
                        if (stakings.any { it.criptoCartera == cripto }) EnlaceAccion("Ver el staking", onStaking, Modifier.offset(x = (-4).dp).pointerHoverIcon(PointerIcon.Hand))
                    }
                    if (moneda != null) Column {
                        TituloSeccion("Mercado")
                        val minimo = moneda.minimo24h
                        val maximo = moneda.maximo24h
                        if (minimo != null && maximo != null && maximo > minimo) {
                            RangoDia(minOf(minimo, moneda.precioActual), maxOf(maximo, moneda.precioActual), moneda.precioActual)
                        }
                        estadisticasMercado(moneda, cripto).forEach { (nombre, valor) -> LineaCuenta(nombre, valor) }
                        Text("Datos de CoinGecko", style = EstilosMonera.sub, color = suave, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            if (maxWidth >= 860.dp) Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                Column(Modifier.weight(1f)) { tuyo() }
                Box(Modifier.width(320.dp)) { lateral() }
            } else Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                Column { tuyo() }
                lateral()
            }
        }
    }
}

/** Lo que tienes de ella y su cuenta, del tramo de Cartera o de siempre. */
@Composable
private fun TuCuenta(vista: VistaCripto, posicion: PosicionConEarn, moneda: MonedaMercado?) {
    val cuenta = vista.cuenta
    // Con el selector delante, el tramo ya se lee en él
    BloqueCuenta(if (vista.opciones.isEmpty()) vista.palabras.tramo else "Tu cuenta") {
        if (vista.opciones.isNotEmpty()) Opciones(vista.opciones, vista.elegida, vista.onElegir, Modifier.padding(bottom = 18.dp))
        TituloConOjo(vista.palabras.final, EstilosMonera.nombre)
        Text(vista.valor(posicion, moneda), style = EstilosMonera.cifraMedia.copy(fontSize = 34.sp, lineHeight = 42.sp), maxLines = 1, modifier = Modifier.padding(bottom = 14.dp))
        if (cuenta != null) PilaConCifras(vista.palabras, cuenta, alInstante = false, ancho = 118.dp, monedas = 7)
        else Text(vista.sinCuenta(moneda), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FraseDeLaCuenta(vista.saldoEnganoso, Modifier.padding(top = 16.dp))
    }
}

private class ColumnaLinea(val titulo: String, val ancho: Dp?, val desde: Dp, val celda: @Composable (LineaTramo, TextoLinea) -> Unit)

/** Una fila por operación, agrupadas por años, con lo que ha dado cada una en el tramo. */
@Composable
private fun TablaPorOperacion(vista: VistaCripto, onOperacion: (String) -> Unit) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val ocultos = LocalImportesOcultos.current
    Text(textoDeLaSuma(vista), style = MaterialTheme.typography.bodyMedium, color = suave, modifier = Modifier.padding(bottom = 6.dp))
    if (vista.lineas.isEmpty()) return
    val columnas = listOf(
        ColumnaLinea("Fecha", 108.dp, 0.dp) { _, t -> Text(t.cuando, style = MaterialTheme.typography.bodyMedium, maxLines = 1) },
        ColumnaLinea("Operación", null, 0.dp) { l, t ->
            Column {
                Text(t.que, style = EstilosMonera.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val debajo = listOfNotNull(t.queda, "Falta su compra".takeIf { l.sinCompra }, t.nota).joinToString(", ")
                if (debajo.isNotEmpty()) Text(debajo, style = EstilosMonera.sub, color = suave, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        ColumnaLinea("Unidades", 150.dp, 760.dp) { _, t -> Cifra(t.unidades ?: "—", suave) },
        ColumnaLinea("Precio", 118.dp, 620.dp) { _, t -> Cifra(t.precio ?: "—", suave) },
        ColumnaLinea("Importe", 118.dp, 480.dp) { _, t -> Cifra(t.importe ?: "—") },
        ColumnaLinea("Ha ganado", 190.dp, 0.dp) { l, _ ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Resultado(l.ganado)
                Text(l.rentabilidad?.let { porcentajeConSigno(it) }.orEmpty(), style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(62.dp))
            }
        }
    )
    val grupos = remember(vista.lineas) { gruposDe(vista.lineas) }
    val (abierto, cambiar) = recordarGruposAbiertos(vista)
    BoxWithConstraints(Modifier.layoutSangria(SANGRIA_FILA)) {
        val visibles = columnas.filter { maxWidth >= it.desde }
        @Composable
        fun fila(modifier: Modifier, celda: @Composable (ColumnaLinea) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().padding(horizontal = SANGRIA_FILA)) {
            visibles.forEach { c ->
                Box(
                    if (c.ancho == null) Modifier.weight(1f).padding(end = 12.dp) else Modifier.width(c.ancho),
                    contentAlignment = if (c.ancho == null || c.titulo == "Fecha") Alignment.CenterStart else Alignment.CenterEnd
                ) { celda(c) }
            }
        }
        Column {
            fila(Modifier.heightIn(min = 32.dp)) { c -> Text(c.titulo, style = EstilosMonera.antetitulo, color = suave, maxLines = 1) }
            grupos.forEachIndexed { i, g ->
                val esta = abierto(i, g)
                Divisor(Modifier.padding(horizontal = SANGRIA_FILA))
                CabeceraGrupo(g, esta, { cambiar(g) }, Modifier.pointerHoverIcon(PointerIcon.Hand), PaddingValues(start = SANGRIA_FILA, end = SANGRIA_FILA + 70.dp))
                if (esta) g.lineas.forEach { l ->
                    val texto = textoDeLinea(l, vista.cripto, vista.cuenta?.inicial ?: 0.0, ocultos)
                    val op = l.operacion
                    Divisor(Modifier.padding(horizontal = SANGRIA_FILA))
                    fila(
                        Modifier.clip(RoundedCornerShape(Medidas.radioPieza))
                            .then(if (op != null) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClickLabel = "Abrir la operación") { onOperacion(op.id) } else Modifier.semantics(mergeDescendants = true) {})
                            .heightIn(min = 52.dp)
                    ) { c -> c.celda(l, texto) }
                }
            }
        }
    }
}

@Composable
private fun LeyendaLinea(texto: String, grosor: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(width = 18.dp, height = grosor).background(paleta.tinta, CircleShape))
        Text(texto, style = EstilosMonera.sub)
    }
}

