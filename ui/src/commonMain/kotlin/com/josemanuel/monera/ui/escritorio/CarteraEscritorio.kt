package com.josemanuel.monera.ui.escritorio

import androidx.compose.ui.semantics.contentDescription
import com.josemanuel.monera.ui.screens.formatearValor
import com.josemanuel.monera.ui.screens.AvisoComprasSinApuntar
import com.josemanuel.monera.ui.screens.textoEstimados
import com.josemanuel.monera.ui.screens.diasDeHistorico
import com.josemanuel.monera.data.earn.posicionConEarn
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
    var periodo by rememberSaveable { mutableStateOf(PeriodoGrafica.SEMANA) }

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
            )
            is MercadoUiState.Cargando -> GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, false)
            is MercadoUiState.Error -> GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)
        }
    }
    val filas = remember(valoracion, operaciones, stakings, monedas) {
        valoracion.posiciones.map { p ->
            val moneda = monedas.find { it.id == p.cripto?.idCoinGecko }
            // Lo mismo que se ve en la fila: solo lo que está en la cartera, sin lo que sigue en staking
            val suya = p.cripto?.let { posicionConEarn(it, operaciones, stakings) }
            val ganancia = moneda?.precioActual?.let { suya?.gananciaDisponible(it) }
            FilaTabla(
                p, moneda, if (valoracion.total > 0) p.valor / valoracion.total * 100 else 0.0,
                ganancia, ganancia?.let { MotorFinanciero.porcentaje(it, MotorFinanciero.producto(p.unidades, suya?.costeMedio ?: 0.0)) }
            )
        }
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
        Box(Modifier.padding(horizontal = MARGEN)) { AvisoHistorico(ids, dias, historicos) }
        AvisoComprasSinApuntar(operaciones, stakings, onAnadirCompra, Modifier.padding(horizontal = MARGEN).padding(top = 16.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = MARGEN - 12.dp, end = MARGEN, top = 26.dp, bottom = 48.dp)) {
            val tabla: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    if (filas.isEmpty()) {
                        val espera = textoCarga(cargaOperaciones, "tu cartera")
                        Text(
                            espera ?: if (valoracion.soloEarn) "Todo lo que tienes está en Earn. Lo que retires a la cartera aparecerá aquí."
                            else "Aún no tienes criptomonedas. Añade lo que ya tienes o registra una compra.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                        if (espera == null && !valoracion.soloEarn) Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            BotonCompacto("Ya tengo criptos", null, onSaldoInicial)
                            BotonSuave("Registrar una compra", null, onNuevaOperacion)
                        }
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
                        .semantics {
                            contentDescription = "Tu cartera, ${if (ocultos) "mostrar" else "ocultar"} importes"
                            stateDescription = if (ocultos) "Importes ocultos" else "Importes visibles"
                        }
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
            Leyenda(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f), if (periodo == PeriodoGrafica.TODO) "Lo que has puesto" else "Lo que tenías al empezar, más lo aportado", 1.5.dp)
            Spacer(Modifier.weight(1f))
            Opciones(PeriodoGrafica.etiquetas, periodo.ordinal, { onPeriodo(PeriodoGrafica.entries[it]) }, conCarril = false)
        }
        Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).height(290.dp), contentAlignment = Alignment.Center) {
            when {
                grafica.estado == EstadoGrafica.CARGANDO -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                grafica.puntos.size >= 2 && grafica.puntos.any { it.valor > 0 } ->
                    GraficaAportado(grafica.puntos, grafica.desglose?.inicial, grafica.flujos, periodo, acento, ocultos, margenIzquierdo = MARGEN, modifier = Modifier.fillMaxSize())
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
                    if (periodo != PeriodoGrafica.TODO && (grafica.estado == EstadoGrafica.PARCIAL || grafica.desdePrimeraOperacion)) "desde el ${formatearDiaMes(d.desde)}" else if (periodo == PeriodoGrafica.TODO) "en total" else "en ${enPalabras(periodo)}",
                style = estilo, color = suave
            )
        }
    }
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
internal fun Leyenda(color: Color, texto: String, grosor: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(width = 18.dp, height = grosor).background(color, CircleShape))
        Text(texto, style = EstilosMonera.sub)
    }
}

/** Tabla de lo que tienes. Al pulsar el título de una columna se ordena por ella. */
@Composable
private fun TablaActivos(filas: List<FilaTabla>, ocultos: Boolean, cargando: Boolean, onCripto: (Criptomoneda) -> Unit) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val columnas = listOf<Columna<FilaTabla>>(
        Columna("Activo", valor = { it.nombre.lowercase() }) { f ->
            CeldaActivo(
                f.posicion.cripto, f.nombre,
                (if (ocultos) OCULTO else formatearCantidad(f.posicion.unidades)) + " " + f.posicion.cripto?.simbolo.orEmpty()
            )
        },
        Columna("Precio", 104.dp, valor = { it.posicion.precio }) { Cifra(if (cargando || it.posicion.precio <= 0) "—" else formatearPrecio(it.posicion.precio)) },
        columnaCambio { it.moneda },
        columnaSemana(desde = 600.dp) { it.moneda },
        Columna("Valor", 112.dp, valor = { it.posicion.valor }) { Cifra(if (cargando) "—" else if (it.posicion.precio <= 0) "Sin precio" else privado(formatearValor(it.posicion.valor))) },
        Columna("Peso", 76.dp, desde = 760.dp, valor = { it.peso }) { Cifra(if (cargando) "—" else formatearNumero(it.peso, 1) + " %", suave) },
        Columna("Ganancia", 124.dp, valor = { it.ganancia }) { f ->
            Column(horizontalAlignment = Alignment.End) {
                Cifra(f.ganancia?.let { if (ocultos) "$OCULTO €" else eurosConSigno(it) } ?: "—", colorCambio(f.ganancia ?: 0.0))
                f.gananciaPorcentaje?.let { Text(porcentajeConSigno(it), style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave) }
            }
        }
    )
    Tabla(columnas, filas, recordarOrden("Valor"), onFila = { f -> f.posicion.cripto?.let(onCripto) })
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

/** De dónde sale el patrimonio: con lo que empezaste, lo que pusiste y lo que ganaste. */
@Composable
private fun CuentaPeriodo(grafica: GraficaCartera, periodo: PeriodoGrafica, total: Double) {
    val d = grafica.desglose ?: return
    val ocultos = LocalImportesOcultos.current
    fun signo(v: Double) = if (ocultos) "$OCULTO €" else eurosConSigno(v)
    Column {
        TituloSeccion(if (periodo == PeriodoGrafica.TODO) "Desde tu primera operación" else "La cuenta de ${if (periodo == PeriodoGrafica.DIA) "hoy" else enPalabras(periodo)}")
        // Si el periodo empieza con tu primera operación, antes no había nada que enseñar
        if (d.inicial >= 0.005) LineaCuenta("Tenías el ${formatearInstante(d.desde, PeriodoGrafica.MES).substringBeforeLast(' ')}", privado(formatearEuros(d.inicial)))
        if (abs(d.aportacion) >= 0.005) LineaCuenta(if (d.aportacion > 0) "Pusiste" else "Retiraste", signo(d.aportacion))
        LineaCuenta(if (d.resultado < 0) "Perdiste" else "Ganaste", signo(d.resultado), colorCambio(d.resultado))
        Divisor(Modifier.padding(vertical = 6.dp))
        LineaCuenta("Tienes ahora", privado(formatearEuros(total)), fuerte = true)
        textoEstimados(grafica)?.let { Text(it, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)) }
    }
}

@Composable
private fun EnEarn(valor: Double?, activas: Int, onEarn: () -> Unit) {
    Column {
        TituloSeccion("Earn") { EnlaceAccion("Ver", onEarn, Modifier.pointerHoverIcon(PointerIcon.Hand)) }
        LineaCuenta(if (activas == 1) "1 posición, ya sumada" else "$activas posiciones, ya sumadas", valor?.let { privado(formatearEuros(it)) } ?: "—")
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
