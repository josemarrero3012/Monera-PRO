package com.josemanuel.monera.ui.escritorio

import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.Icons
import androidx.compose.ui.unit.em
import com.josemanuel.monera.ui.components.TextoAjustado
import com.josemanuel.monera.ui.components.BarraDivergente
import androidx.compose.foundation.layout.offset
import com.josemanuel.monera.ui.screens.textoDeLinea
import androidx.compose.runtime.key
import com.josemanuel.monera.ui.components.BarraCuenta
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.heightIn
import com.josemanuel.monera.ui.theme.SobreBloque
import com.josemanuel.monera.ui.screens.saldoEnganoso
import com.josemanuel.monera.ui.screens.FraseDeLaCuenta
import com.josemanuel.monera.ui.screens.PilaConCifras
import androidx.compose.foundation.layout.ColumnScope
import com.josemanuel.monera.ui.components.BotonIcono
import androidx.compose.foundation.layout.RowScope
import com.josemanuel.monera.ui.screens.grafica
import com.josemanuel.monera.ui.screens.GraficaDeCartera
import com.josemanuel.monera.ui.screens.TituloConOjo
import com.josemanuel.monera.ui.screens.AccionTramo
import com.josemanuel.monera.ui.screens.periodosDe
import com.josemanuel.monera.ui.screens.VistaCartera
import com.josemanuel.monera.ui.screens.HojaElegirTramo
import com.josemanuel.monera.ui.screens.recordarVistaCartera
import com.josemanuel.monera.ui.screens.EstadoTramo
import com.josemanuel.monera.viewmodel.EstadoPreciosDia
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.screens.Resultado
import com.josemanuel.monera.ui.screens.FilaCuenta
import com.josemanuel.monera.ui.screens.CarteraVacia
import com.josemanuel.monera.ui.components.Opciones
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.ui.screens.formatearValor
import com.josemanuel.monera.ui.screens.AvisoComprasSinApuntar
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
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
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.GraficaLinea
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.screens.AvisoHistorico
import com.josemanuel.monera.ui.screens.EstadoGrafica
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearHora
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.screens.textoCarga
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.MercadoUiState

/** Lo que mide la cuenta, a la derecha de la gráfica. */
internal val ANCHO_CUENTA = 392.dp
internal val ANCHO_CUENTA_ESTRECHA = 352.dp

/**
 * La Cartera en ordenador: a la izquierda la gráfica en la que se elige el tramo, a la derecha su cuenta, y debajo una
 * tabla con cada criptomoneda. Al abrir una fila se ven sus operaciones, sin salir de aquí.
 */
@Composable
fun CarteraEscritorio(
    operaciones: List<OperacionEntity>,
    estadoMercado: MercadoUiState,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    historicos: Map<String, EstadoHistorico>,
    onCargarHistoricos: suspend (ids: Set<String>, dias: Int) -> Unit,
    preciosDia: Map<Long, EstadoPreciosDia>,
    onCargarPreciosDia: suspend (ids: Set<String>, instantes: Collection<Long>) -> Unit,
    estado: EstadoTramo,
    ultimaVisita: Long?,
    cargaOperaciones: EstadoCarga,
    onCripto: (Criptomoneda) -> Unit,
    onBuscar: () -> Unit,
    /** Abre el alta de una operación de esa cripto, para apuntar la compra que falta. */
    onAnadirCompra: (Criptomoneda, Long?) -> Unit = { _, _ -> },
    onSaldoInicial: () -> Unit,
    onNuevaOperacion: () -> Unit,
    /** Lo primero que se ve, si lo hay: los avisos de alertas sin mirar. */
    avisos: @Composable () -> Unit = {}
) {
    val ocultos = LocalImportesOcultos.current
    val vista = recordarVistaCartera(
        operaciones, stakings, preciosEarn, estadoMercado, historicos, onCargarHistoricos, preciosDia, onCargarPreciosDia, estado, ocultos
    )
    var eligiendo by rememberSaveable { mutableStateOf(false) }
    val espera = textoCarga(cargaOperaciones, "tu cartera")
    if (operaciones.isEmpty() && stakings.isEmpty() && espera == null) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            avisos()
            TituloPagina("Cartera") { BuscadorEscritorio(onBuscar) }
            CarteraVacia(onSaldoInicial, onNuevaOperacion, Modifier.padding(top = 40.dp))
        }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        avisos()
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val estrecho = maxWidth < 1080.dp
            DosBloques(
                if (estrecho) ANCHO_CUENTA_ESTRECHA else ANCHO_CUENTA,
                principal = { Evolucion(vista, estado, estadoMercado, estrecho, onBuscar, onFechas = { eligiendo = true }) },
                lado = { CuentaDelTramo(vista, estado, estadoMercado) }
            )
        }
        Box(Modifier.padding(horizontal = MARGEN)) { if (vista.grafica.estado != EstadoGrafica.LISTA) AvisoHistorico(vista.ids, vista.diasHistorico, historicos) }
        AvisoComprasSinApuntar(operaciones, stakings, onAnadirCompra, Modifier.padding(horizontal = MARGEN).padding(top = 16.dp))
        Column(Modifier.fillMaxWidth().padding(start = MARGEN - SANGRIA_FILA, end = MARGEN - SANGRIA_FILA, top = 22.dp, bottom = 48.dp)) {
            if (vista.filas.isEmpty()) Text(
                espera.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(SANGRIA_FILA)
            ) else TablaDelTramo(vista, estado, estadoMercado, onCripto)
        }
    }
    if (eligiendo) HojaElegirTramo(
        vista.calculo, estado.tramo(vista.calculo), ultimaVisita, onCargarHistoricos, onCargarPreciosDia,
        onFechas = { eligiendo = false; estado.elegir(it, vista.calculo) },
        onNombre = { eligiendo = false; estado.ver(it) },
        onCerrar = { eligiendo = false }
    )
}

/** El bloque de la izquierda: la cifra, los periodos y la gráfica. */
@Composable
private fun Evolucion(
    vista: VistaCartera, estado: EstadoTramo, estadoMercado: MercadoUiState, estrecho: Boolean,
    onBuscar: () -> Unit, onFechas: () -> Unit
) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val palabras = vista.palabras
    val desglose = vista.cuenta.desglose
    val parcial = vista.valoracion.estado == EstadoValoracion.PARCIAL
    val ahora = palabras?.ahora ?: true
    Column(Modifier.padding(bottom = 10.dp)) {
        val mandos: @Composable () -> Unit = {
            val periodos = periodosDe(vista.calculo.primera, vista.calculo.ahora)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Opciones(
                    periodos.map { it.etiqueta }, if (estado.elegido != null) -1 else periodos.indexOf(estado.periodo),
                    { estado.ver(periodos[it]) }, conCarril = false
                )
                AccionTramo("Fechas", IconosMonera.Calendario, onFechas)
            }
        }
        val hora: @Composable () -> Unit = {
            if (estadoMercado is MercadoUiState.Exito) Text("Precios de las ${formatearHora(estadoMercado.actualizado)}", style = EstilosMonera.sub, color = suave)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val conBuscador = maxWidth >= 600.dp
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().padding(start = MARGEN, end = 24.dp, top = 24.dp)) {
                Column(Modifier.weight(1f)) {
                    TituloConOjo(if (parcial) "Tienes, aproximadamente" else palabras?.final ?: "Tienes", EstilosMonera.nombre)
                    TextoAjustado(
                        if (estadoMercado is MercadoUiState.Cargando) "—" else privado(formatearEuros(if (ahora || desglose == null) vista.valoracion.total else desglose.final)),
                        EstilosMonera.cifra.copy(fontSize = 56.sp, lineHeight = 68.sp, letterSpacing = (-0.05).em)
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (conBuscador) BuscadorEscritorio(onBuscar) else BotonIcono(Icons.Default.Search, "Buscar una criptomoneda", onBuscar)
                    if (!estrecho) mandos()
                    hora()
                }
            }
        }
        if (estrecho) Box(Modifier.padding(start = MARGEN - 14.dp, end = 24.dp)) { mandos() }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val alto = 286.dp
            when {
                vista.dibujo != null -> GraficaDeCartera(vista, estado, alto, margen = MARGEN, anchoEje = 52.dp)
                estadoMercado is MercadoUiState.Cargando || vista.cargando -> Spacer(Modifier.height(alto + 24.dp))
                else -> Box(Modifier.height(alto), contentAlignment = Alignment.Center) {
                    Text(
                        if (estadoMercado is MercadoUiState.Error || (estadoMercado as? MercadoUiState.Exito)?.aviso != null) "La gráfica aparecerá cuando haya conexión"
                        else vista.grafica.limitacion ?: "Aquí verás cómo evoluciona lo que tienes",
                        style = MaterialTheme.typography.bodyLarge, color = suave
                    )
                }
            }
            if (vista.cargando || estadoMercado is MercadoUiState.Cargando) Box(Modifier.height(alto), contentAlignment = Alignment.Center) { MonedaCargando(descripcion = "Cargando la gráfica") }
        }
        if (vista.aviso != null) Text(vista.aviso, style = EstilosMonera.sub, color = suave, modifier = Modifier.padding(horizontal = MARGEN))
    }
}

/** El bloque de la derecha: la cuenta del tramo, con cada cifra unida a su parte de la pila. */
@Composable
private fun CuentaDelTramo(vista: VistaCartera, estado: EstadoTramo, estadoMercado: MercadoUiState) {
    val palabras = vista.palabras
    val desglose = vista.cuenta.desglose
    val parcial = vista.valoracion.estado == EstadoValoracion.PARCIAL
    BloqueCuenta(
        titulo = palabras?.tramo.orEmpty(),
        acciones = {
            if (estado.elegido != null) {
                BotonIcono(IconosMonera.Ampliar, "Ampliar el tramo", estado::ampliar)
                BotonIcono(IconosMonera.Cerrar, "Quitar el tramo", estado::quitar)
            }
        }
    ) {
        if (palabras != null && desglose != null && !parcial && estadoMercado is MercadoUiState.Exito) {
            PilaConCifras(palabras, desglose, alInstante = !vista.quieta)
            FraseDeLaCuenta(vista.saldoEnganoso, Modifier.padding(top = 18.dp))
        } else Text(
            when {
                estadoMercado is MercadoUiState.Cargando -> "Actualizando precios…"
                estadoMercado is MercadoUiState.Error -> "Según tus operaciones, sin precios de hoy"
                parcial -> "Falta el precio de algún activo"
                vista.cargando -> "Cargando el histórico…"
                else -> "Todavía no hay datos de este periodo"
            },
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Un bloque del segundo color con su título: la cuenta de la cartera o la de una criptomoneda. */
@Composable
internal fun BloqueCuenta(titulo: String, acciones: @Composable RowScope.() -> Unit = {}, contenido: @Composable ColumnScope.() -> Unit) = SobreBloque {
    // El título arriba y la cuenta apoyada abajo, a la altura del final de la gráfica
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.background(paleta.suelo).padding(start = 32.dp, end = 24.dp, top = 24.dp, bottom = 26.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)) {
            Box(Modifier.weight(1f)) { TextoAjustado(titulo, EstilosMonera.tituloBloque, Modifier.semantics { heading() }) }
            acciones()
        }
        Column(Modifier.fillMaxWidth().padding(top = 18.dp), content = contenido)
    }
}

/** Cada criptomoneda del tramo, con lo que tenías, lo que pusiste, lo que ganaste y lo que había al final; y el total. */
@Composable
private fun TablaDelTramo(vista: VistaCartera, estado: EstadoTramo, estadoMercado: MercadoUiState, onCripto: (Criptomoneda) -> Unit) = BoxWithConstraints {
    // Con poco ancho, el porcentaje va debajo de su importe para dejar sitio a los nombres
    val estrecha = maxWidth < 860.dp
    val ocultos = LocalImportesOcultos.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val total = vista.total
    val cargando = estadoMercado is MercadoUiState.Cargando
    fun euros(v: Double?) = v?.let { if (ocultos) "$OCULTO €" else formatearEuros(it) } ?: "—"
    val escala = vista.filas.maxOf { it.largo }
    val d = vista.cuenta.desglose?.alCentimo()
    var abierta by rememberSaveable { mutableStateOf<String?>(null) }

    @Composable
    fun ganado(resultado: Double?, rentabilidad: Double?) = if (estrecha) Column(horizontalAlignment = Alignment.End) {
        Resultado(resultado)
        rentabilidad?.let { Text(porcentajeConSigno(it), style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave, maxLines = 1) }
    } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Resultado(resultado)
        Text(rentabilidad?.let { porcentajeConSigno(it) }.orEmpty(), style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(62.dp))
    }
    fun columnas(vendidas: Boolean) = buildList<Columna<FilaCuenta>> {
        add(Columna("Criptomoneda", valor = { it.nombre.lowercase() }, total = { Text("Total", style = EstilosMonera.nombre) }) { f ->
            CeldaActivo(f.cripto, f.nombre, if (f.vendida && total) null else if (f.cantidad.isEmpty()) f.cripto?.simbolo else if (ocultos) "$OCULTO ${f.cripto?.simbolo.orEmpty()}" else f.cantidad)
        })
        if (!vendidas) add(Columna("", null, desde = 760.dp) { f ->
            if (f.ganaste != null) BarraCuenta(f.pusiste ?: 0.0, f.ganaste, tenias = f.tenias ?: 0.0, escala = escala, alInstante = estado.moviendo)
        })
        if (!total) add(Columna("Tenías", if (estrecha) 108.dp else 122.dp, valor = { it.tenias }, total = { Cifra(euros(d?.inicial)) }) { Cifra(euros(it.tenias)) })
        add(Columna(if (total) "Has puesto" else "Pusiste", if (estrecha) 108.dp else 126.dp, valor = { it.pusiste }, total = { Cifra(euros(d?.aportacion)) }) { Cifra(euros(it.pusiste)) })
        add(Columna(if (total) "Has ganado" else "Ganaste", if (estrecha) 128.dp else 200.dp, valor = { if (total) it.ganaste else it.ganaste?.let { g -> kotlin.math.abs(g) } }, total = { ganado(d?.resultado, vista.cuenta.desglose?.rentabilidad) }) { ganado(it.ganaste, it.rentabilidad) })
        if (!vendidas) add(Columna(if (vista.palabras?.ahora != false) "Tienes" else "Al final", if (estrecha) 108.dp else 126.dp, valor = { it.tienes }, total = { Cifra(euros(d?.final)) }) {
            Cifra(if (cargando) "—" else if (it.precio <= 0) "Sin precio" else privado(formatearValor(it.tienes)))
        })
        if (!vendidas && total) add(Columna("Peso", 76.dp, desde = 900.dp, valor = { it.peso }, total = {}) { Cifra(if (cargando) "—" else formatearNumero(it.peso, 1) + " %", suave) })
    }
    val porDefecto = if (total) "Tienes" else "Ganaste"
    // Al pasar de la cuenta entera a un tramo cambian las columnas, y con ellas el orden de partida
    val orden = key(total) { recordarOrden(porDefecto) }
    val detalle: @Composable (FilaCuenta) -> Unit = { f ->
        f.cripto?.let { c -> OperacionesDeFila(vista, c, conBarra = !estrecha, onAbrir = { onCripto(c) }) }
    }
    val (actuales, vendidas) = if (total) vista.filas.partition { !it.vendida } else vista.filas to emptyList()
    Column {
        Tabla(
            columnas(vendidas = false), actuales, orden, onFila = { f -> abierta = if (abierta == f.clave) null else f.clave },
            // Mientras se arrastra las filas no cambian de sitio
            ordenar = !estado.moviendo && vista.quieta || orden.columna != porDefecto, conTotal = d != null && actuales.size > 1,
            abierta = { it.clave == abierta }, detalle = detalle
        )
        if (vendidas.isNotEmpty()) {
            TituloSeccion("Ya no tienes", Modifier.padding(start = SANGRIA_FILA, top = 28.dp))
            Tabla(
                columnas(vendidas = true), vendidas, recordarOrden("Has ganado"), onFila = { f -> abierta = if (abierta == f.clave) null else f.clave },
                abierta = { it.clave == abierta }, detalle = detalle
            )
        }
    }
}

/** Las operaciones que más han pesado en lo que ha dado una criptomoneda; el resto, juntas, para que la suma cuadre. */
@Composable
private fun OperacionesDeFila(vista: VistaCartera, cripto: Criptomoneda, conBarra: Boolean, onAbrir: () -> Unit) {
    val lineas = remember(vista.calculo, vista.tramo, cripto) { vista.calculo.lineas(vista.tramo, cripto, vista.cuenta).sortedByDescending { kotlin.math.abs(it.ganado) } }
    val inicial = vista.calculo.cuentaDe(cripto, vista.tramo, vista.cuenta)?.inicial ?: 0.0
    val van = if (lineas.size > 7) lineas.take(6) else lineas
    val resto = lineas.drop(van.size)
    val mayor = lineas.maxOfOrNull { kotlin.math.abs(it.ganado) } ?: 0.0
    Column(Modifier.fillMaxWidth().padding(start = SANGRIA_FILA + 46.dp, end = SANGRIA_FILA + 40.dp, bottom = 14.dp)) {
        if (lineas.isEmpty()) Text("Sin detalle por ahora", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
        van.forEach { l ->
            val t = textoDeLinea(l, cripto, inicial, LocalImportesOcultos.current)
            LineaDeFila(
                listOfNotNull(t.que, t.importe).joinToString(" · "),
                listOfNotNull(t.cuando + (t.precio?.let { " a $it" } ?: ""), t.unidades.takeIf { t.precio == null }, t.queda).joinToString(", "),
                l.ganado, mayor, conBarra
            )
        }
        if (resto.isNotEmpty()) LineaDeFila("Otras ${resto.size} operaciones", "", resto.sumOf { it.ganado }, mayor, conBarra)
        EnlaceAccion("Abrir ${cripto.nombre}", onAbrir, Modifier.pointerHoverIcon(PointerIcon.Hand).offset(x = (-4).dp).padding(top = 4.dp))
    }
}

@Composable
private fun LineaDeFila(que: String, como: String, ganado: Double, mayor: Double, conBarra: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp).semantics(mergeDescendants = true) {}
    ) {
        Text(que, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(como, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.2f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.width(130.dp), contentAlignment = Alignment.CenterEnd) { Resultado(ganado, estilo = EstilosMonera.valorPar.copy(fontSize = 14.sp)) }
        if (conBarra) Box(Modifier.width(120.dp)) { BarraDivergente(ganado, -mayor, mayor) }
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
