package com.josemanuel.monera.ui.escritorio

import androidx.compose.ui.semantics.clearAndSetSemantics
import com.josemanuel.monera.ui.screens.conCuentaDeSiempre
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.BarraPuestoGanado
import com.josemanuel.monera.ui.screens.Resultado
import com.josemanuel.monera.ui.screens.Punto
import com.josemanuel.monera.ui.screens.filasDeCuenta
import com.josemanuel.monera.ui.screens.FilaCuenta
import com.josemanuel.monera.ui.screens.DeDondeSale
import com.josemanuel.monera.ui.screens.CarteraVacia
import com.josemanuel.monera.ui.components.Opciones
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.ui.components.Medidas
import androidx.compose.ui.semantics.contentDescription
import com.josemanuel.monera.ui.screens.formatearValor
import com.josemanuel.monera.ui.screens.AvisoComprasSinApuntar
import com.josemanuel.monera.ui.screens.textoEstimados
import com.josemanuel.monera.ui.screens.diasDeHistorico
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.GraficaLinea
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LocalCambiarImportesOcultos
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.screens.AvisoHistorico
import com.josemanuel.monera.ui.screens.EstadoGrafica
import com.josemanuel.monera.ui.screens.GraficaCartera
import com.josemanuel.monera.ui.screens.LocalRecarga
import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.ui.screens.calcularGraficaCartera
import com.josemanuel.monera.ui.screens.formatearDiaMes
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearHora
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.screens.idsNecesarios
import com.josemanuel.monera.ui.screens.textoCarga
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.MercadoUiState

/** Desde este ancho, la cuenta del periodo y los últimos movimientos van al lado de la tabla y no debajo. */
private val ANCHO_CON_LATERAL = 980.dp
private val ANCHO_LATERAL = 284.dp

/** Una fila de la tabla de activos, con lo que hace falta para ordenarla. */
/** La Cartera en ordenador: el patrimonio frente a lo que has puesto, a todo el ancho, y debajo la tabla de activos. */
@Composable
fun CarteraEscritorio(
    operaciones: List<OperacionEntity>,
    estadoMercado: MercadoUiState,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    historicos: Map<String, EstadoHistorico>,
    onCargarHistoricos: suspend (ids: Set<String>, dias: Int) -> Unit,
    cargaOperaciones: EstadoCarga,
    onCripto: (Criptomoneda) -> Unit,
    onBuscar: () -> Unit,
    onEarn: () -> Unit,
    onHistorial: () -> Unit,
    onOperacion: (String) -> Unit,
    /** Abre el alta de una operación de esa cripto, para apuntar la compra que falta. */
    onAnadirCompra: (Criptomoneda, Long?) -> Unit = { _, _ -> },
    onSaldoInicial: () -> Unit,
    onNuevaOperacion: () -> Unit,
    /** Lo primero que se ve, si lo hay: los avisos de alertas sin mirar. */
    avisos: @Composable () -> Unit = {}
) {
    val exito = estadoMercado as? MercadoUiState.Exito
    val monedas = exito?.monedas.orEmpty()
    val actualizado = exito?.actualizado ?: ahoraMs()
    val ocultos = LocalImportesOcultos.current
    val valoracion = remember(operaciones, stakings, monedas, preciosEarn) { valorarCartera(operaciones, stakings, monedas, preciosEarn) }
    var periodo by rememberSaveable { mutableStateOf(PeriodoGrafica.TODO) }

    val ids = remember(operaciones, stakings) { idsNecesarios(operaciones, stakings) }
    val dias = remember(periodo, operaciones, stakings, actualizado) { diasDeHistorico(periodo, operaciones, stakings, actualizado) }
    LaunchedEffect(dias, ids, exito?.actualizado, LocalRecarga.current.revision) {
        if (dias != null && ids.isNotEmpty()) onCargarHistoricos(ids, dias)
    }
    val grafica = remember(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, periodo, exito?.aviso) {
        when (estadoMercado) {
            is MercadoUiState.Exito -> calcularGraficaCartera(
                operaciones, stakings, preciosEarn, monedas, actualizado, historicos, periodo,
                ahora = if (estadoMercado.aviso == null) ahoraMs() else actualizado
            ).conCuentaDeSiempre(periodo, operaciones, stakings, preciosEarn, actualizado)
            is MercadoUiState.Cargando -> GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, false)
            is MercadoUiState.Error -> GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)
        }
    }
    val filas = remember(valoracion, grafica, operaciones, stakings, preciosEarn, actualizado) {
        filasDeCuenta(valoracion, grafica, periodo, operaciones, stakings, preciosEarn, actualizado, historicos)
    }
    val espera = textoCarga(cargaOperaciones, "tu cartera")
    if (filas.isEmpty() && espera == null) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            avisos()
            TituloPagina("Cartera") { BuscadorEscritorio(onBuscar) }
            CarteraVacia(onSaldoInicial, onNuevaOperacion, Modifier.padding(top = 40.dp))
        }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        avisos()
        CabeceraPatrimonio(
            total = valoracion.total,
            parcial = valoracion.estado == EstadoValoracion.PARCIAL,
            estadoMercado = estadoMercado,
            grafica = grafica,
            periodo = periodo,
            onPeriodo = { periodo = it },
            onBuscar = onBuscar
        )
        Box(Modifier.padding(horizontal = MARGEN)) { if (grafica.estado != EstadoGrafica.LISTA) AvisoHistorico(ids, dias, historicos) }
        AvisoComprasSinApuntar(operaciones, stakings, onAnadirCompra, Modifier.padding(horizontal = MARGEN).padding(top = 16.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = MARGEN - 12.dp, end = MARGEN, top = 26.dp, bottom = 48.dp)) {
            val tabla: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    if (filas.isEmpty()) Text(
                        espera.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    ) else {
                        val (actuales, vendidas) = filas.partition { !it.vendida }
                        TablaActivos(actuales, periodo == PeriodoGrafica.TODO, ocultos, cargando = estadoMercado is MercadoUiState.Cargando, onCripto = onCripto)
                        if (vendidas.isNotEmpty()) {
                            TituloSeccion("Ya no tienes", Modifier.padding(start = 12.dp, top = 28.dp))
                            TablaActivos(vendidas, periodo == PeriodoGrafica.TODO, ocultos, cargando = false, onCripto = onCripto, vendidas = true)
                        }
                    }
                }
            }
            val cuenta: @Composable () -> Unit = {
                textoEstimados(grafica)?.let { Text(it, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (valoracion.earn.isNotEmpty()) EnEarn(valoracion.valorEarn.takeIf { valoracion.earnCompleto && exito != null }, valoracion.earn.size, onEarn)
            }
            val separados = Arrangement.spacedBy(30.dp)
            if (maxWidth >= ANCHO_CON_LATERAL - MARGEN) {
                Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                    tabla(Modifier.weight(1f))
                    Column(Modifier.width(ANCHO_LATERAL).padding(top = 8.dp), verticalArrangement = separados) {
                        cuenta()
                        UltimosMovimientos(operaciones, onHistorial, onOperacion)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(36.dp)) {
                    tabla(Modifier.fillMaxWidth())
                    Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = separados) { cuenta() }
                        Box(Modifier.weight(1f)) { UltimosMovimientos(operaciones, onHistorial, onOperacion) }
                    }
                }
            }
        }
    }
}

/** Franja de arriba, de borde a borde: la cifra, lo ganado en el periodo y la gráfica. */
@Composable
private fun CabeceraPatrimonio(
    total: Double,
    parcial: Boolean,
    estadoMercado: MercadoUiState,
    grafica: GraficaCartera,
    periodo: PeriodoGrafica,
    onPeriodo: (PeriodoGrafica) -> Unit,
    onBuscar: () -> Unit
) {
    val ocultos = LocalImportesOcultos.current
    val cambiarOcultos = LocalCambiarImportesOcultos.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().background(paleta.campo)) {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, top = 24.dp)) {
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(Medidas.radioPieza))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClickLabel = if (ocultos) "Mostrar importes" else "Ocultar importes", onClick = cambiarOcultos)
                        .clearAndSetSemantics {
                            contentDescription = "Tienes, ${if (ocultos) "mostrar" else "ocultar"} importes"
                            stateDescription = if (ocultos) "Importes ocultos" else "Importes visibles"
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Text(if (parcial) "Tienes, aproximadamente" else "Tienes", style = EstilosMonera.nombre)
                    Icon(if (ocultos) IconosMonera.OjoTachado else IconosMonera.Ojo, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Text(
                    if (estadoMercado is MercadoUiState.Cargando) "—" else privado(formatearEuros(total)),
                    style = EstilosMonera.cifra.copy(fontSize = 50.sp, lineHeight = 76.sp, letterSpacing = (-2.8).sp),
                    maxLines = 1
                )
                val d = grafica.desglose
                // Lo que tenías, lo que pusiste y lo que ganaste, con la misma pila de monedas que en el móvil
                if (d != null && !parcial && estadoMercado is MercadoUiState.Exito) {
                    TramoDeLaCuenta(grafica, periodo)
                    Box(Modifier.width(400.dp)) { DeDondeSale(d, periodo == PeriodoGrafica.TODO, ocultos, anchoPila = 112.dp) }
                } else FraseSinCuenta(grafica, estadoMercado, parcial)
            }
            Column(horizontalAlignment = Alignment.End) {
                BuscadorEscritorio(onBuscar)
                if (estadoMercado is MercadoUiState.Exito) {
                    Text("Precios de las ${formatearHora(estadoMercado.actualizado)}", style = EstilosMonera.sub, color = suave, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, top = 20.dp, bottom = 6.dp)) {
            Leyenda(paleta.puesto, if (periodo == PeriodoGrafica.TODO) "Lo que has puesto" else "Lo que tenías, más lo que pusiste")
            Spacer(Modifier.width(20.dp))
            Leyenda(paleta.ganado, if (periodo == PeriodoGrafica.TODO) "Lo que has ganado" else "Lo que ganaste")
            Spacer(Modifier.weight(1f))
            Opciones(PeriodoGrafica.etiquetas, periodo.ordinal, { onPeriodo(PeriodoGrafica.entries[it]) }, conCarril = false)
        }
        Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).height(290.dp), contentAlignment = Alignment.Center) {
            when {
                grafica.estado == EstadoGrafica.CARGANDO -> MonedaCargando()
                grafica.puntos.size >= 2 && grafica.puntos.any { it.valor > 0 } ->
                    GraficaAportado(grafica.puntos, grafica.desglose?.inicial, grafica.flujos, periodo, ocultos, margenIzquierdo = MARGEN, modifier = Modifier.fillMaxSize())
                else -> Text(
                    if (estadoMercado is MercadoUiState.Error || (estadoMercado as? MercadoUiState.Exito)?.aviso != null) "La gráfica aparecerá cuando haya conexión" else grafica.limitacion ?: "Aquí verás cómo evoluciona lo que tienes",
                    style = MaterialTheme.typography.bodyLarge, color = suave
                )
            }
        }
    }
}

@Composable
private fun TramoDeLaCuenta(grafica: GraficaCartera, periodo: PeriodoGrafica) {
    val desde = grafica.desglose?.desde ?: return
    val texto = when {
        periodo == PeriodoGrafica.TODO -> "Desde tu primera operación"
        grafica.estado == EstadoGrafica.PARCIAL || grafica.desdePrimeraOperacion -> "Desde el ${formatearDiaMes(desde)}"
        else -> "En ${enPalabras(periodo)}"
    }
    Text(texto, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Lo que se dice cuando no se puede enseñar la cuenta del periodo. */
@Composable
private fun FraseSinCuenta(grafica: GraficaCartera, estadoMercado: MercadoUiState, parcial: Boolean) {
    val texto = when {
        estadoMercado is MercadoUiState.Cargando -> "Actualizando precios…"
        estadoMercado is MercadoUiState.Error -> "Según tus operaciones, sin precios de hoy"
        parcial -> "Falta el precio de algún activo"
        grafica.estado == EstadoGrafica.CARGANDO -> "Cargando el histórico…"
        else -> "Todavía no hay datos de este periodo"
    }
    Text(texto, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

internal fun enPalabras(p: PeriodoGrafica) = when (p) {
    PeriodoGrafica.DIA -> "las últimas 24 horas"
    PeriodoGrafica.SEMANA -> "7 días"
    PeriodoGrafica.MES -> "un mes"
    PeriodoGrafica.ANO -> "un año"
    PeriodoGrafica.CINCO_ANOS -> "5 años"
    PeriodoGrafica.TODO -> "todo el tiempo"
}

@Composable
internal fun Leyenda(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Punto(color)
        Text(texto, style = EstilosMonera.sub)
    }
}

/** Tabla de lo que tienes. Al pulsar el título de una columna se ordena por ella. */
@Composable
private fun TablaActivos(filas: List<FilaCuenta>, total: Boolean, ocultos: Boolean, cargando: Boolean, onCripto: (Criptomoneda) -> Unit, vendidas: Boolean = false) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    fun euros(v: Double?) = v?.let { if (ocultos) "$OCULTO €" else formatearEuros(it) } ?: "—"
    fun puesto(f: FilaCuenta) = ((f.tenias ?: 0.0) + (f.pusiste ?: 0.0)).coerceAtLeast(0.0)
    val columnas = buildList<Columna<FilaCuenta>> {
        add(Columna("Criptomoneda", valor = { it.nombre.lowercase() }) { f ->
            CeldaActivo(f.cripto, f.nombre, if (f.vendida) null else if (ocultos) "$OCULTO ${f.cripto?.simbolo.orEmpty()}" else f.cantidad)
        })
        if (!vendidas) add(Columna("", 132.dp, desde = 860.dp) { f ->
            val ganaste = f.ganaste
            if (ganaste != null) Box(Modifier.width(112.dp), contentAlignment = Alignment.CenterStart) {
                BarraPuestoGanado(puesto(f), ganaste, alto = 12.dp)
            }
        })
        if (!total) add(Columna("Tenías", 112.dp, valor = { it.tenias }) { Cifra(euros(it.tenias)) })
        add(Columna(if (total) "Has puesto" else "Pusiste", 116.dp, valor = { it.pusiste }) { Cifra(euros(it.pusiste)) })
        add(Columna(if (total) "Has ganado" else "Ganaste", 136.dp, valor = { it.ganaste }) { f ->
            Column(horizontalAlignment = Alignment.End) {
                Resultado(f.ganaste)
                f.rentabilidad?.let { Text(porcentajeConSigno(it), style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave) }
            }
        })
        if (!vendidas) {
            add(Columna("Tienes", 120.dp, valor = { it.tienes }) { Cifra(if (cargando) "—" else if (it.precio <= 0) "Sin precio" else privado(formatearValor(it.tienes))) })
            add(Columna("Peso", 72.dp, desde = 760.dp, valor = { it.peso }) { Cifra(if (cargando) "—" else formatearNumero(it.peso, 1) + " %", suave) })
        }
    }
    Tabla(columnas, filas, if (vendidas) recordarOrden(if (total) "Has ganado" else "Ganaste") else recordarOrden("Tienes"), onFila = { f -> f.cripto?.let(onCripto) })
}

/** Cambio en 24 h, con signo y color. */
internal fun <T> columnaCambio(moneda: (T) -> MonedaMercado?) =
    Columna<T>("24 h", 84.dp, valor = { moneda(it)?.porcentajeCambio24h }) {
        val cambio = moneda(it)?.porcentajeCambio24h
        Cifra(cambio?.let { c -> porcentajeConSigno(c) } ?: "—", colorCambio(cambio ?: 0.0))
    }

/** El precio de los últimos 7 días, en miniatura. */
internal fun <T> columnaSemana(desde: Dp, moneda: (T) -> MonedaMercado?) =
    Columna<T>("7 días", 118.dp, desde = desde) {
        moneda(it)?.evolucion7d?.takeIf { s -> s.size >= 2 }?.let { serie ->
            GraficaLinea(serie, colorCambio(serie.last() - serie.first()), Modifier.size(width = 88.dp, height = 30.dp), grosorLinea = 1.7.dp)
        }
    }

@Composable
private fun EnEarn(valor: Double?, activas: Int, onEarn: () -> Unit) {
    Column {
        TituloSeccion("Staking") { EnlaceAccion("Ver", onEarn, Modifier.pointerHoverIcon(PointerIcon.Hand)) }
        LineaCuenta(if (activas == 1) "1 activo, ya sumado" else "$activas activos, ya sumados", valor?.let { privado(formatearEuros(it)) } ?: "—")
    }
}

@Composable
private fun UltimosMovimientos(operaciones: List<OperacionEntity>, onHistorial: () -> Unit, onOperacion: (String) -> Unit) {
    if (operaciones.isEmpty()) return
    val ocultos = LocalImportesOcultos.current
    Column {
        TituloSeccion("Últimas operaciones") { EnlaceAccion("Todas", onHistorial, Modifier.pointerHoverIcon(PointerIcon.Hand)) }
        operaciones.sortedByDescending { it.fecha }.take(5).forEach { op ->
            val cripto = Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Medidas.radioPieza)).pointerHoverIcon(PointerIcon.Hand).clickable { onOperacion(op.id) }.height(44.dp)
            ) {
                LogoActivo(cripto, 26.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        (if (op.esSaldoInicial) "Saldo inicial de " else if (op.esVenta) "Venta de " else "Compra de ") + (cripto?.simbolo ?: op.nombreCriptomoneda),
                        style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Text(formatearDiaMes(op.fecha), style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (ocultos) "$OCULTO €" else formatearEuros(op.importeNeto),
                    style = EstilosMonera.valorPar.copy(fontSize = 14.sp), textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(82.dp)
                )
            }
        }
    }
}
