package com.josemanuel.monera.ui.escritorio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.Posicion
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.posiciones
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.GraficaLinea
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LocalCambiarImportesOcultos
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.screens.AvisoHistorico
import com.josemanuel.monera.ui.screens.EstadoGrafica
import com.josemanuel.monera.ui.screens.GraficaCartera
import com.josemanuel.monera.ui.screens.LocalRecarga
import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.ui.screens.calcularGraficaCartera
import com.josemanuel.monera.ui.screens.formatearCantidad
import com.josemanuel.monera.ui.screens.formatearDiaMes
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearHora
import com.josemanuel.monera.ui.screens.formatearInstante
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.screens.formatearPrecio
import com.josemanuel.monera.ui.screens.idsNecesarios
import com.josemanuel.monera.ui.screens.textoCarga
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.LocalTemaMonera
import com.josemanuel.monera.ui.theme.fondoDestacado
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.MercadoUiState
import kotlin.math.abs

private val MARGEN = 36.dp
/** Desde este ancho, la cuenta del periodo y los últimos movimientos van al lado de la tabla y no debajo. */
private val ANCHO_CON_LATERAL = 980.dp
private val ANCHO_LATERAL = 284.dp

/** Una fila de la tabla de activos, con lo que hace falta para ordenarla. */
private data class FilaTabla(
    val posicion: Posicion,
    val moneda: MonedaMercado?,
    val peso: Double,
    /** Ganancia de lo que aún tienes; null si no se conoce lo que costó todo. */
    val ganancia: Double?,
    val gananciaPorcentaje: Double?
) {
    val nombre: String get() = posicion.cripto?.nombre ?: posicion.nombreGuardado
}

private enum class Columna(val titulo: String) { ACTIVO("Activo"), PRECIO("Precio"), CAMBIO("24 h"), SEMANA("7 días"), VALOR("Valor"), PESO("Peso"), GANANCIA("Ganancia") }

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
    onOperacion: (String) -> Unit
) {
    val exito = estadoMercado as? MercadoUiState.Exito
    val monedas = exito?.monedas.orEmpty()
    val actualizado = exito?.actualizado ?: ahoraMs()
    val ocultos = LocalImportesOcultos.current
    val valoracion = remember(operaciones, stakings, monedas, preciosEarn) { valorarCartera(operaciones, stakings, monedas, preciosEarn) }
    var periodo by rememberSaveable { mutableStateOf(PeriodoGrafica.SEMANA) }

    val ids = remember(operaciones, stakings) { idsNecesarios(operaciones, stakings) }
    LaunchedEffect(periodo, ids, exito?.actualizado, LocalRecarga.current.revision) {
        if (periodo.necesitaHistorico && ids.isNotEmpty()) onCargarHistoricos(ids, periodo.dias)
    }
    val grafica = remember(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, periodo, exito?.aviso) {
        when (estadoMercado) {
            is MercadoUiState.Exito -> calcularGraficaCartera(
                operaciones, stakings, preciosEarn, monedas, actualizado, historicos, periodo,
                ahora = if (estadoMercado.aviso == null) ahoraMs() else actualizado
            )
            is MercadoUiState.Cargando -> GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, false)
            is MercadoUiState.Error -> GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)
        }
    }
    val filas = remember(valoracion, operaciones, monedas) {
        valoracion.posiciones.map { p ->
            val moneda = monedas.find { it.id == p.cripto?.idCoinGecko }
            val coste = MotorFinanciero.coste(operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == p.cripto })
            // Con staking, lo disponible no coincide con lo comprado: se compara con todo lo que costó
            val ganancia = moneda?.precioActual?.takeIf { p.cripto != null && coste.baseConocida }?.let { coste.gananciaLatente(it) }
            FilaTabla(
                p, moneda, if (valoracion.total > 0) p.valor / valoracion.total * 100 else 0.0,
                ganancia, ganancia?.let { MotorFinanciero.porcentaje(it, coste.coste) }
            )
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CabeceraPatrimonio(
            total = valoracion.total,
            parcial = valoracion.estado == EstadoValoracion.PARCIAL,
            estadoMercado = estadoMercado,
            grafica = grafica,
            periodo = periodo,
            onPeriodo = { periodo = it },
            onBuscar = onBuscar
        )
        Box(Modifier.padding(horizontal = MARGEN)) { AvisoHistorico(ids, periodo, historicos) }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = MARGEN - 12.dp, end = MARGEN, top = 26.dp, bottom = 48.dp)) {
            val tabla: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    if (filas.isEmpty()) {
                        Text(
                            textoCarga(cargaOperaciones, "tu cartera")
                                ?: if (valoracion.soloEarn) "Todo lo que tienes está en Earn. Lo que retires a la cartera aparecerá aquí."
                                else "Aún no tienes criptomonedas. Apunta tu primera compra con «Nueva operación».",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    } else TablaActivos(filas, ocultos, cargando = estadoMercado is MercadoUiState.Cargando, onCripto = onCripto)
                }
            }
            val cuenta: @Composable () -> Unit = {
                CuentaPeriodo(grafica, periodo, valoracion.total)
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
    val acento = LocalTemaMonera.current?.principal?.acento ?: MaterialTheme.colorScheme.primary
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().fondoDestacado(RectangleShape)) {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, top = 24.dp)) {
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClickLabel = if (ocultos) "Mostrar importes" else "Ocultar importes", onClick = cambiarOcultos)
                        .semantics { stateDescription = if (ocultos) "Importes ocultos" else "Importes visibles" }
                        .padding(vertical = 4.dp)
                ) {
                    Text(if (parcial) "Valor estimado de tu cartera" else "Tu cartera vale", style = EstilosMonera.nombre)
                    Icon(if (ocultos) IconosMonera.OjoTachado else IconosMonera.Ojo, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Text(
                    if (estadoMercado is MercadoUiState.Cargando) "—" else privado(formatearEuros(total)),
                    style = EstilosMonera.cifra.copy(fontSize = 68.sp, lineHeight = 76.sp, letterSpacing = (-2.8).sp),
                    maxLines = 1
                )
                FraseCambio(grafica, periodo, estadoMercado, parcial, ocultos)
            }
            Column(horizontalAlignment = Alignment.End) {
                BuscadorEscritorio(onBuscar)
                if (estadoMercado is MercadoUiState.Exito) {
                    Text("Precios de las ${formatearHora(estadoMercado.actualizado)}", style = EstilosMonera.sub, color = suave, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, top = 20.dp, bottom = 6.dp)) {
            Leyenda(acento, "Lo que vale", 3.dp)
            Spacer(Modifier.width(20.dp))
            Leyenda(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f), "Lo que tenías al empezar, más lo aportado", 1.5.dp)
            Spacer(Modifier.weight(1f))
            Periodos(periodo, onPeriodo)
        }
        Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).height(290.dp), contentAlignment = Alignment.Center) {
            when {
                grafica.estado == EstadoGrafica.CARGANDO -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                grafica.puntos.size >= 2 && grafica.puntos.any { it.valor > 0 } ->
                    GraficaAportado(grafica.puntos, grafica.flujos, periodo, acento, ocultos, margenIzquierdo = MARGEN, modifier = Modifier.fillMaxSize())
                else -> Text(
                    if (estadoMercado is MercadoUiState.Error) "La gráfica aparecerá cuando haya precios" else grafica.limitacion ?: "Aquí verás cómo evoluciona lo que tienes",
                    style = MaterialTheme.typography.bodyLarge, color = suave
                )
            }
        }
    }
}

@Composable
private fun FraseCambio(grafica: GraficaCartera, periodo: PeriodoGrafica, estadoMercado: MercadoUiState, parcial: Boolean, ocultos: Boolean) {
    val d = grafica.desglose
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val estilo = MaterialTheme.typography.bodyLarge
    when {
        estadoMercado is MercadoUiState.Cargando -> Text("Actualizando precios…", style = estilo, color = suave)
        estadoMercado is MercadoUiState.Error -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Sin precios ahora mismo: es el valor de tus últimas operaciones", style = estilo, color = suave)
            EnlaceAccion("Reintentar", LocalRecarga.current.reintentar, Modifier.pointerHoverIcon(PointerIcon.Hand))
        }
        parcial -> Text("Falta el precio de algún activo", style = estilo, color = suave)
        d == null -> Text(if (grafica.estado == EstadoGrafica.CARGANDO) "Cargando el histórico…" else "Todavía no hay datos de este periodo", style = estilo, color = suave)
        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val color = colorCambio(d.resultado)
            Text(if (ocultos) "$OCULTO €" else eurosConSigno(d.resultado), style = EstilosMonera.valor.copy(fontSize = 19.sp), color = color)
            d.rentabilidad?.let { Text(porcentajeConSigno(it), style = EstilosMonera.valor.copy(fontSize = 19.sp), color = color) }
            Text(
                (if (d.resultado < 0) "perdido " else "ganado ") +
                    if (grafica.estado == EstadoGrafica.PARCIAL || grafica.desdePrimeraOperacion) "desde el ${formatearDiaMes(d.desde)}" else "en ${enPalabras(periodo)}",
                style = estilo, color = suave
            )
        }
    }
}

private fun enPalabras(p: PeriodoGrafica) = when (p) {
    PeriodoGrafica.DIA -> "las últimas 24 horas"
    PeriodoGrafica.SEMANA -> "7 días"
    PeriodoGrafica.MES -> "un mes"
    PeriodoGrafica.ANO -> "un año"
    PeriodoGrafica.CINCO_ANOS -> "5 años"
}

@Composable
private fun Leyenda(color: Color, texto: String, grosor: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(width = 18.dp, height = grosor).background(color, CircleShape))
        Text(texto, style = EstilosMonera.sub)
    }
}

@Composable
private fun Periodos(periodo: PeriodoGrafica, onPeriodo: (PeriodoGrafica) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        PeriodoGrafica.entries.forEach { p ->
            val sel = p == periodo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (sel) colorPanel() else Color.Transparent)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onPeriodo(p) }
                    .semantics { selected = sel; role = Role.Tab }
                    .height(32.dp)
                    .padding(horizontal = 12.dp)
            ) { Text(p.etiqueta, style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.primary) }
        }
    }
}

/** Tabla de lo que tienes. Al pulsar el título de una columna se ordena por ella. */
@Composable
private fun TablaActivos(filas: List<FilaTabla>, ocultos: Boolean, cargando: Boolean, onCripto: (Criptomoneda) -> Unit) {
    var orden by rememberSaveable { mutableStateOf(Columna.VALOR) }
    var ascendente by rememberSaveable { mutableStateOf(false) }
    val ordenadas = remember(filas, orden, ascendente) {
        val lista = when (orden) {
            Columna.ACTIVO -> filas.sortedByDescending { it.nombre.lowercase() }
            Columna.PRECIO -> filas.sortedBy { it.posicion.precio }
            Columna.CAMBIO, Columna.SEMANA -> filas.sortedBy { it.moneda?.porcentajeCambio24h ?: Double.NEGATIVE_INFINITY }
            Columna.VALOR, Columna.PESO -> filas.sortedBy { it.posicion.valor }
            Columna.GANANCIA -> filas.sortedBy { it.ganancia ?: Double.NEGATIVE_INFINITY }
        }
        if (ascendente) lista else lista.reversed()
    }
    BoxWithConstraints {
        val columnas = Columna.entries.filter { (it != Columna.PESO || maxWidth > 760.dp) && (it != Columna.SEMANA || maxWidth > 600.dp) }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                columnas.forEach { c ->
                    Celda(c) {
                        val elegida = c == orden
                        Text(
                            c.titulo + if (elegida) (if (ascendente) " ↑" else " ↓") else "",
                            style = EstilosMonera.antetitulo,
                            color = if (elegida) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = if (c == Columna.SEMANA) Modifier else Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable(onClickLabel = "Ordenar por ${c.titulo}") {
                                    if (elegida) ascendente = !ascendente else { orden = c; ascendente = false }
                                }
                                .padding(vertical = 6.dp)
                        )
                    }
                }
            }
            ordenadas.forEach { f ->
                Divisor(Modifier.padding(horizontal = 12.dp))
                FilaActivoTabla(f, columnas, ocultos, cargando) { f.posicion.cripto?.let(onCripto) }
            }
        }
    }
}

/** Una celda: el nombre ocupa lo que sobra y las cifras tienen su ancho fijo, alineadas a la derecha. */
@Composable
private fun RowScope.Celda(columna: Columna, contenido: @Composable () -> Unit) {
    val m = when (columna) {
        Columna.ACTIVO -> Modifier.weight(1f)
        Columna.PRECIO -> Modifier.width(104.dp)
        Columna.CAMBIO -> Modifier.width(84.dp)
        Columna.SEMANA -> Modifier.width(118.dp)
        Columna.VALOR -> Modifier.width(112.dp)
        Columna.PESO -> Modifier.width(76.dp)
        Columna.GANANCIA -> Modifier.width(124.dp)
    }
    Box(m, contentAlignment = if (columna == Columna.ACTIVO) Alignment.CenterStart else Alignment.CenterEnd) { contenido() }
}

@Composable
private fun FilaActivoTabla(f: FilaTabla, columnas: List<Columna>, ocultos: Boolean, cargando: Boolean, onClick: () -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    val encima by interaccion.collectIsHoveredAsState()
    val cripto = f.posicion.cripto
    val cambio = f.moneda?.porcentajeCambio24h
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val cifra = EstilosMonera.valor.copy(fontSize = 15.sp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (encima && cripto != null) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f) else Color.Transparent)
            .hoverable(interaccion)
            .then(if (cripto != null) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick) else Modifier)
            .height(62.dp)
            .padding(horizontal = 12.dp)
    ) {
        columnas.forEach { c ->
            Celda(c) {
                when (c) {
                    Columna.ACTIVO -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LogoActivo(cripto, 34.dp)
                        Column {
                            Text(f.nombre, style = EstilosMonera.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                (if (ocultos) OCULTO else formatearCantidad(f.posicion.unidades)) + " " + cripto?.simbolo.orEmpty(),
                                style = EstilosMonera.sub, color = suave, maxLines = 1
                            )
                        }
                    }
                    Columna.PRECIO -> Text(if (cargando) "—" else formatearPrecio(f.posicion.precio), style = cifra, maxLines = 1)
                    Columna.CAMBIO -> Text(cambio?.let { porcentajeConSigno(it) } ?: "—", style = cifra, color = colorCambio(cambio ?: 0.0), maxLines = 1)
                    Columna.SEMANA -> f.moneda?.evolucion7d?.takeIf { it.size >= 2 }?.let { serie ->
                        GraficaLinea(serie, colorCambio(serie.last() - serie.first()), Modifier.size(width = 88.dp, height = 30.dp), grosorLinea = 1.7.dp)
                    }
                    Columna.VALOR -> Text(if (cargando) "—" else privado(formatearEuros(f.posicion.valor)), style = cifra, maxLines = 1)
                    Columna.PESO -> Text(if (cargando) "—" else formatearNumero(f.peso, 1) + " %", style = cifra, color = suave, maxLines = 1)
                    Columna.GANANCIA -> Column(horizontalAlignment = Alignment.End) {
                        Text(
                            f.ganancia?.let { if (ocultos) "$OCULTO €" else eurosConSigno(it) } ?: "—",
                            style = cifra, color = colorCambio(f.ganancia ?: 0.0), maxLines = 1
                        )
                        f.gananciaPorcentaje?.let { Text(porcentajeConSigno(it), style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave) }
                    }
                }
            }
        }
    }
}

/** De dónde sale el patrimonio: con lo que empezaste, lo que pusiste y lo que ganaste. */
@Composable
private fun CuentaPeriodo(grafica: GraficaCartera, periodo: PeriodoGrafica, total: Double) {
    val d = grafica.desglose ?: return
    val ocultos = LocalImportesOcultos.current
    fun signo(v: Double) = if (ocultos) "$OCULTO €" else eurosConSigno(v)
    Column {
        TituloLateral("La cuenta de ${if (periodo == PeriodoGrafica.DIA) "hoy" else enPalabras(periodo)}")
        LineaCuenta("Tenías el ${formatearInstante(d.desde, PeriodoGrafica.MES).substringBeforeLast(' ')}", privado(formatearEuros(d.inicial)))
        if (abs(d.aportacion) >= 0.005) LineaCuenta(if (d.aportacion > 0) "Pusiste" else "Retiraste", signo(d.aportacion))
        LineaCuenta(if (d.resultado < 0) "Perdiste" else "Ganaste", signo(d.resultado), colorCambio(d.resultado))
        Divisor(Modifier.padding(vertical = 6.dp))
        LineaCuenta("Tienes ahora", privado(formatearEuros(total)), fuerte = true)
    }
}

@Composable
private fun TituloLateral(texto: String, accion: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).height(32.dp)) {
        Text(texto, style = EstilosMonera.tituloBloque.copy(fontSize = 17.sp), modifier = Modifier.weight(1f), maxLines = 1)
        accion?.invoke()
    }
}

@Composable
private fun LineaCuenta(etiqueta: String, valor: String, color: Color = Color.Unspecified, fuerte: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(32.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = if (fuerte) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(valor, style = EstilosMonera.valor.copy(fontSize = if (fuerte) 17.sp else 15.sp), color = color, textAlign = TextAlign.End, maxLines = 1)
    }
}

@Composable
private fun EnEarn(valor: Double?, activas: Int, onEarn: () -> Unit) {
    Column {
        TituloLateral("Earn") { EnlaceAccion("Ver", onEarn, Modifier.pointerHoverIcon(PointerIcon.Hand)) }
        LineaCuenta(if (activas == 1) "1 posición, ya sumada" else "$activas posiciones, ya sumadas", valor?.let { privado(formatearEuros(it)) } ?: "—")
    }
}

@Composable
private fun UltimosMovimientos(operaciones: List<OperacionEntity>, onHistorial: () -> Unit, onOperacion: (String) -> Unit) {
    if (operaciones.isEmpty()) return
    val ocultos = LocalImportesOcultos.current
    Column {
        TituloLateral("Últimas operaciones") { EnlaceAccion("Todas", onHistorial, Modifier.pointerHoverIcon(PointerIcon.Hand)) }
        operaciones.sortedByDescending { it.fecha }.take(5).forEach { op ->
            val cripto = Criptomoneda.desdeNombreGuardado(op.nombreCriptomoneda)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).pointerHoverIcon(PointerIcon.Hand).clickable { onOperacion(op.id) }.height(44.dp)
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
                    if (ocultos) "$OCULTO €" else formatearEuros(op.importeEuros),
                    style = EstilosMonera.valorPar.copy(fontSize = 14.sp), textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(82.dp)
                )
            }
        }
    }
}
