package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.ui.components.BarraCuenta
import androidx.compose.ui.text.style.TextOverflow
import com.josemanuel.monera.ui.components.movimientoReducido
import com.josemanuel.monera.ui.components.Frenada
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListScope
import com.josemanuel.monera.viewmodel.EstadoPreciosDia
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.josemanuel.monera.ui.components.letraGrande
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.items
import com.josemanuel.monera.data.earn.posicionConEarn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.FlowRow
import com.josemanuel.monera.ui.components.TextoAjustado
import com.josemanuel.monera.data.earn.criptosSinCompra
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CifraRodante
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.IndicadorActualizado
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.SelectorPeriodo
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.VacioConMoneda
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.MercadoUiState

/**
 * Cartera: lo que tienes y de dónde sale, de toda tu historia o del tramo que elijas arrastrando en la gráfica, con dos
 * fechas o por su nombre. Debajo, cada criptomoneda con su parte de ese mismo tramo.
 * El resto de secciones y «Nueva operación» están en la barra inferior (BarraMonera).
 */
@Composable
fun InicioScreen(
    operaciones: List<OperacionEntity>,
    estadoMercado: MercadoUiState,
    onNuevaOperacionClick: () -> Unit,
    /** Registrar lo que ya se tenía antes de usar Monera. */
    onSaldoInicialClick: () -> Unit,
    onCriptoClick: (Criptomoneda) -> Unit,
    estado: EstadoTramo,
    stakings: List<Staking> = emptyList(),
    preciosEarn: PreciosEarn = PreciosEarn(),
    onOperacionesClick: () -> Unit = {},
    historicos: Map<String, EstadoHistorico> = emptyMap(),
    onCargarHistoricos: suspend (ids: Set<String>, dias: Int) -> Unit = { _, _ -> },
    /** Precios de un instante concreto, para los extremos de un tramo. */
    preciosDia: Map<Long, EstadoPreciosDia> = emptyMap(),
    onCargarPreciosDia: suspend (ids: Set<String>, instantes: Collection<Long>) -> Unit = { _, _ -> },
    ultimaVisita: Long? = null,
    verPeso: Boolean = false,
    onCambiarVerPeso: () -> Unit = {},
    alertasActivas: Int = 0,
    onAlertasClick: (() -> Unit)? = null,
    /** Cargando, lista o error de las operaciones: sin operaciones aún no se invita a la primera compra. */
    cargaOperaciones: EstadoCarga = EstadoCarga.LISTA,
    /** Cambios que el servidor no aceptó (B1); se revisan en Operaciones. */
    cambiosRechazados: Int = 0,
    /** Abre el alta de una operación de esa cripto, para apuntar la compra que falta. */
    onAnadirCompra: (Criptomoneda, Long?) -> Unit = { _, _ -> },
    /** Lo primero que se ve, si lo hay: los avisos de alertas sin mirar. */
    avisos: @Composable () -> Unit = {}
) {
    val ocultos = LocalImportesOcultos.current
    val vista = recordarVistaCartera(
        operaciones, stakings, preciosEarn, estadoMercado, historicos, onCargarHistoricos, preciosDia, onCargarPreciosDia, estado, ocultos
    )
    var eligiendo by rememberSaveable { mutableStateOf(false) }
    // Solo se deslizan las filas que cambian de sitio. Las demás van pegadas a la tarjeta, aunque cambie de altura
    val orden = vista.filas.map { it.clave }
    var asentado by remember { mutableStateOf(orden) }
    LaunchedEffect(orden) { delay(ASIENTO_MS.toLong()); asentado = orden }
    val margen = margenPantalla()
    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Cartera", onVolver = null, grande = true) {
            if (onAlertasClick != null) CampanaAlertas(alertasActivas, onAlertasClick)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = margen, end = margen, bottom = 24.dp)
        ) {
            item(key = "cuenta") {
                // En el mismo elemento que la tarjeta: si fuera otro, al llegar un aviso la lista lo dejaría por encima, sin verse
                avisos()
                TarjetaCuenta(vista, estado, estadoMercado, cruzando = orden != asentado, onFechas = { eligiendo = true })
                if (vista.grafica.estado != EstadoGrafica.LISTA) AvisoHistorico(vista.ids, vista.diasHistorico, historicos)
                AvisoComprasSinApuntar(operaciones, stakings, onAnadirCompra, Modifier.padding(top = 10.dp))
            }

            if (cambiosRechazados > 0) {
                item(key = "rechazados") {
                    EnlaceCambiosRechazados(cambiosRechazados, onOperacionesClick, modifier = Modifier.padding(top = 12.dp))
                }
            }

            val filas = vista.filas
            if (filas.isEmpty()) {
                val espera = textoCarga(cargaOperaciones, "tu cartera")
                item(key = "vacia") {
                    if (espera != null) Text(
                        text = espera,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 20.dp)
                    )
                    else if (operaciones.isEmpty() && stakings.isEmpty()) CarteraVacia(onSaldoInicialClick, onNuevaOperacionClick)
                }
            } else {
                val peso = verPeso && vista.total
                // En la cuenta entera, las que ya no se tienen van aparte; en un tramo cuentan como las demás
                val (actuales, vendidas) = if (vista.total) filas.partition { !it.vendida } else filas to emptyList()
                val escala = filas.maxOf { it.largo }
                val conPrecios = estadoMercado is MercadoUiState.Exito
                item(key = "titulo") {
                    TituloBloque(
                        texto = "Por criptomoneda",
                        arriba = 14.dp,
                        accion = if (!vista.total) null else {
                            { EnlaceAccion(if (peso) "Peso en la cartera" else "Lo que has ganado", onCambiarVerPeso, icono = IconosMonera.Alternar) }
                        }
                    )
                }
                fun LazyListScope.filas(lista: List<FilaCuenta>) = items(lista, key = { it.clave }) { f ->
                    val antes = asentado.indexOf(f.clave)
                    val cambia = antes != orden.indexOf(f.clave)
                    FilaDeCartera(
                        f, escala, conPrecios, estadoMercado is MercadoUiState.Cargando, peso, estado.moviendo,
                        onClick = f.cripto?.let { { onCriptoClick(it) } },
                        // Al soltar, cada fila se desliza hasta su sitio nuevo: se ve cuál ha subido. `animateItem` va puesto siempre,
                        // aunque no mueva nada: si llegara con el cambio, la lista no sabría de dónde sale la fila y la traería desde abajo
                        modifier = if (movimientoReducido()) Modifier else Modifier
                            // Mientras se cruzan, la que sube pasa por encima y tapa a la otra: los textos no se mezclan
                            .zIndex(if (cambia && antes > orden.indexOf(f.clave)) 1f else 0f)
                            .animateItem(
                                fadeInSpec = tween(APARECE_MS), fadeOutSpec = null,
                                placementSpec = if (cambia) tween(CRUCE_MS, easing = Frenada) else null
                            )
                            .then(if (cambia) Modifier.background(MaterialTheme.colorScheme.background) else Modifier)
                    )
                }
                filas(actuales)
                if (vendidas.isNotEmpty() && !peso) {
                    item(key = "vendidas") { TituloBloque("Ya no tienes") }
                    filas(vendidas)
                }
            }
        }
    }
    if (eligiendo) HojaElegirTramo(
        vista.calculo, estado.tramo(vista.calculo), ultimaVisita, onCargarHistoricos, onCargarPreciosDia,
        onFechas = { eligiendo = false; estado.elegir(it, vista.calculo) },
        onNombre = { eligiendo = false; estado.ver(it) },
        onCerrar = { eligiendo = false }
    )
}

/** Sin operaciones no hay nada que enseñar, solo una pregunta: la misma en el móvil y en el ordenador. */
@Composable
fun CarteraVacia(onSaldoInicial: () -> Unit, onCompra: () -> Unit, modifier: Modifier = Modifier) =
    VacioConMoneda("¿Ya tienes criptomonedas?", modifier, nota = "Con la primera operación verás cuánto has puesto, cuánto has ganado y de dónde sale cada cifra.", ganada = true) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.widthIn(max = 340.dp)) {
            BotonPrincipal("Sí, añadir lo que tengo", onSaldoInicial, icono = null, modifier = Modifier.fillMaxWidth())
            BotonPrincipal("No, registrar una compra", onCompra, icono = null, secundario = true, modifier = Modifier.fillMaxWidth())
        }
    }

/** Campana de «Alertas», con el número de alertas activas. */
@Composable
private fun CampanaAlertas(activas: Int, onClick: () -> Unit) {
    val descripcion = if (activas > 0) "Alertas, $activas ${if (activas == 1) "activa" else "activas"}" else "Alertas"
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp).semantics { contentDescription = descripcion }) {
        BadgedBox(badge = {
            if (activas > 0) {
                Badge(containerColor = paleta.boton, contentColor = paleta.sobreBoton) {
                    // Del tamaño del globo: si creciera con la letra del sistema, dejaría de ser redondo
                    Text(
                        activas.toString(),
                        fontSize = with(LocalDensity.current) { 11.dp.toSp() },
                        lineHeight = with(LocalDensity.current) { 14.dp.toSp() },
                        // El número ya está en la descripción del botón
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
            }
        }) {
            Icon(IconosMonera.Campana, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

/** Lo que tarda una fila en ir a su sitio nuevo. */
private const val CRUCE_MS = 340

/** Cuándo se dan por colocadas todas. */
private const val ASIENTO_MS = CRUCE_MS + 80

/** Lo que tarda en verse una fila que antes no estaba en la lista. */
private const val APARECE_MS = 160

/** Lo que tienes, de dónde sale y la gráfica en la que se elige de qué tramo se habla. */
@Composable
private fun TarjetaCuenta(vista: VistaCartera, estado: EstadoTramo, estadoMercado: MercadoUiState, cruzando: Boolean, onFechas: () -> Unit) {
    val palabras = vista.palabras
    val desglose = vista.cuenta.desglose
    val parcial = vista.valoracion.estado == EstadoValoracion.PARCIAL
    val conCuenta = estadoMercado is MercadoUiState.Exito && !parcial && desglose != null && palabras != null
    val ahora = palabras?.ahora ?: true
    val patrimonio = vista.valoracion.total
    val siguiendo = !vista.quieta

    TarjetaDestacada(relleno = PaddingValues(start = 20.dp, end = 20.dp, top = 13.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TituloConOjo(if (parcial) "Tienes, aproximadamente" else palabras?.final ?: "Tienes")
            Spacer(Modifier.weight(1f))
            when (estadoMercado) {
                is MercadoUiState.Exito -> if (ahora) IndicadorActualizado(formatearHora(estadoMercado.actualizado), activo = estadoMercado.aviso == null)
                MercadoUiState.Cargando -> IndicadorActualizado("Actualizando", activo = false)
                is MercadoUiState.Error -> Unit
            }
        }

        if (estadoMercado is MercadoUiState.Cargando) Text("—", style = EstilosMonera.cifra, maxLines = 1)
        else CifraRodante(privado(formatearEuros(if (ahora || desglose == null) patrimonio else desglose.final), sufijo = " €"), alInstante = siguiendo)

        when {
            conCuenta -> CuentaConPila(palabras!!, desglose!!, alInstante = siguiendo)
            // Mientras carga, el periodo solo cambia la gráfica: nada que decir aquí
            estadoMercado is MercadoUiState.Cargando || vista.cargando -> Unit
            patrimonio <= 0 && vista.grafica.estado == EstadoGrafica.SIN_DATOS -> Unit
            else -> Text(
                when {
                    estadoMercado is MercadoUiState.Error -> "Según tus operaciones, sin precios de hoy"
                    parcial -> "Faltan cotizaciones"
                    else -> textoSinVariacion(vista.cuenta.estado)
                },
                style = EstilosMonera.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Primero se ordena la lista y luego se abre la frase: a la vez, las filas que suben taparían a las que baja la tarjeta
        if (conCuenta) FraseDeLaCuenta(vista.saldoEnganoso, Modifier.padding(top = 8.dp), espera = if (cruzando) ASIENTO_MS else 0)
        // Normalmente lo ofrece la barra de aviso de arriba
        val recarga = LocalRecarga.current
        if (estadoMercado is MercadoUiState.Error && !recarga.avisoVisible) EnlaceAccion("Reintentar", recarga.reintentar)

        // Gráfica a todo el ancho de la tarjeta
        val altoGrafica = 136.dp
        if (vista.dibujo != null || estadoMercado is MercadoUiState.Cargando || vista.cargando) Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.padding(top = 10.dp).layoutSangria(20.dp).fillMaxWidth()
        ) {
            GraficaDeCartera(vista, estado, altoGrafica, margen = 20.dp)
            if (vista.dibujo == null || vista.cargando) Box(Modifier.height(altoGrafica), contentAlignment = Alignment.Center) { MonedaCargando(descripcion = "Cargando la gráfica") }
        } else if (patrimonio > 0 && recarga.avisoVisible) Text(
            textoSinGrafica(error = false),
            style = EstilosMonera.sub,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 14.dp)
        ) else Spacer(Modifier.height(14.dp))
        if (vista.aviso != null) Text(vista.aviso, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))

        // Sin operaciones no hay periodos que comparar: el siguiente paso está debajo
        if (vista.calculo.primera != null) MandosTramo(vista, estado, onFechas)
    }
}

/** Los periodos de la gráfica o, con un tramo elegido, lo que se puede hacer con él. */
@Composable
private fun MandosTramo(vista: VistaCartera, estado: EstadoTramo, onFechas: () -> Unit) {
    if (estado.elegido != null) FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.layoutSangria(8.dp).fillMaxWidth().padding(top = 2.dp)
    ) {
        AccionTramo("Quitar tramo", IconosMonera.Cerrar, estado::quitar)
        AccionTramo("Ampliar", IconosMonera.Ampliar, estado::ampliar)
        AccionTramo("Fechas", IconosMonera.Calendario, onFechas)
    } else {
        val periodos = periodosDe(vista.calculo.primera, vista.calculo.ahora)
        SelectorPeriodo(
            opciones = periodos.map { it.etiqueta } + "Fechas",
            seleccion = periodos.indexOf(estado.periodo).let { if (it < 0) periodos.size else it },
            onSeleccion = { i -> periodos.getOrNull(i)?.let(estado::ver) ?: onFechas() },
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        )
    }
}

/**
 * «Hasta el 18 dic, SN51 se valora por los TAO que pusiste», o null si las cifras no dependen de eso: solo cuentan los
 * dos extremos del [tramo], y desde el principio no había nada que valorar.
 */
fun textoEstimados(grafica: GraficaCartera, tramo: Tramo, ahora: Long): String? {
    val extremos = listOfNotNull(tramo.desde.takeIf { !grafica.desdePrimeraOperacion }, tramo.hasta?.takeIf { it < ahora })
    val influyen = grafica.estimados.filter { (s, hasta) -> extremos.any { it > s.fechaInicio && it < hasta } }
    val ultimo = influyen.maxOfOrNull { it.second } ?: return null
    val nombres = influyen.map { it.first.simbolo }.distinct()
    val lista = if (nombres.size == 1) nombres.single() else nombres.dropLast(1).joinToString(", ") + " y " + nombres.last()
    return "Hasta el ${formatearDiaMes(ultimo)}, $lista ${if (nombres.size == 1) "se valora" else "se valoran"} por los TAO que pusiste"
}

/** Se ha vendido más de lo apuntado: esas unidades no cuentan como ganancia hasta que se apunte su compra. */
@Composable
fun AvisoComprasSinApuntar(operaciones: List<OperacionEntity>, stakings: List<Staking>, onAnadir: (Criptomoneda, Long?) -> Unit, modifier: Modifier = Modifier) {
    val faltan = remember(operaciones, stakings) { criptosSinCompra(operaciones, stakings) }
    val (cripto, unidades) = faltan.firstOrNull() ?: return
    val ocultos = LocalImportesOcultos.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        Text(
            (if (ocultos) "Has vendido más ${cripto.simbolo} del que tienes apuntado" else "Has vendido ${formatearUnidades(unidades)} ${cripto.simbolo} que no tienes apuntados") +
                ". No cuentan en el resultado hasta que añadas su compra, con la fecha en que la hiciste." +
                if (faltan.size > 1) " Te pasa también con ${faltan.drop(1).joinToString(", ") { it.first.simbolo }}." else "",
            style = EstilosMonera.sub,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        EnlaceAccion("Añadir compra", { onAnadir(cripto, posicionConEarn(cripto, operaciones, stakings).coste.ventaSinCompra) })
    }
}

private fun textoSinVariacion(estado: EstadoGrafica): String = when (estado) {
    EstadoGrafica.CARGANDO -> "Cargando el histórico…"
    EstadoGrafica.PARCIAL -> "Datos insuficientes para calcular el resultado"
    EstadoGrafica.SIN_DATOS -> "Registra una operación para ver su evolución"
    else -> "Sin variación en este periodo"
}

/**
 * Una criptomoneda: lo que vale y lo que ha dado en el tramo que se mira, con la misma barra para todas y a la misma
 * escala. En la cuenta entera dice cuánto tienes de ella; en un tramo, lo que pusiste en él.
 */
@Composable
private fun FilaDeCartera(
    f: FilaCuenta, escala: Double, conPrecios: Boolean, cargando: Boolean, verPeso: Boolean, alInstante: Boolean,
    onClick: (() -> Unit)?, modifier: Modifier = Modifier
) {
    val ocultos = LocalImportesOcultos.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val debajo = when {
        f.movimientos == 0 && kotlin.math.abs(f.pusiste ?: 0.0) < 0.005 -> "Sin operaciones"
        f.movimientos != null && f.pusiste != null -> "${verboPuesto(f.pusiste, total = false)} ${importeOculto(kotlin.math.abs(f.pusiste))}"
        f.vendida -> "Vendida"
        else -> if (ocultos) "$OCULTO ${f.cripto?.simbolo.orEmpty()}" else f.cantidad
    }
    val valor = if (cargando) "—" else if (f.precio <= 0) "Sin precio" else privado(formatearValor(f.tienes))
    val detalle: @Composable () -> Unit = {
        if (verPeso && conPrecios) Text(formatearNumero(f.peso, 1, miles = false) + " %", style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave)
        else if (conPrecios) Resultado(f.ganaste, estilo = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Medidas.radioPieza))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier.semantics(mergeDescendants = true) {})
            .padding(horizontal = 3.dp, vertical = 9.dp)
    ) {
        LogoActivo(f.cripto, 38.dp)
        Column(Modifier.weight(1f)) {
            val nombre: @Composable (Modifier) -> Unit = { Text(f.nombre, style = EstilosMonera.nombre, maxLines = if (letraGrande()) 2 else 1, overflow = TextOverflow.Ellipsis, modifier = it) }
            val segunda: @Composable (Modifier) -> Unit = { Text(debajo, style = EstilosMonera.sub, color = suave, maxLines = if (letraGrande()) 2 else 1, overflow = TextOverflow.Ellipsis, modifier = it) }
            // Con la letra grande todo va en una columna: el nombre y las cifras no caben en la misma línea
            if (letraGrande()) {
                nombre(Modifier)
                TextoAjustado(valor, EstilosMonera.valor)
                detalle()
                segunda(Modifier)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    nombre(Modifier.weight(1f))
                    TextoAjustado(valor, EstilosMonera.valor, Modifier.widthIn(max = 170.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    segunda(Modifier.weight(1f))
                    detalle()
                }
            }
            if (f.ganaste != null) BarraCuenta(
                puesto = f.pusiste ?: 0.0, ganado = f.ganaste, tenias = f.tenias ?: 0.0, escala = escala,
                modifier = Modifier.padding(top = 7.dp), alInstante = alInstante
            )
        }
    }
}

/** La gráfica de la tarjeta ocupa también su relleno lateral, de borde a borde. */
fun Modifier.layoutSangria(sangria: androidx.compose.ui.unit.Dp): Modifier = this.then(
    Modifier.layout { medible, restricciones ->
        val extra = sangria.roundToPx() * 2
        val colocable = medible.measure(restricciones.copy(maxWidth = restricciones.maxWidth + extra, minWidth = restricciones.minWidth + extra))
        layout(restricciones.maxWidth, colocable.height) { colocable.place(-extra / 2, 0) }
    }
)


fun formatearHora(instante: Long): String = formatearFechaPatron(instante, "HH:mm")

fun formatearDiaMes(instante: Long): String = formatearFechaPatron(instante, "d MMM")

/** Fecha de un punto de la gráfica: la hora en 24 h, el día y la hora en 7 días y el día en periodos largos. */
fun formatearInstante(instante: Long, periodo: PeriodoGrafica): String = when (periodo) {
    PeriodoGrafica.DIA -> formatearFechaPatron(instante, "HH:mm")
    PeriodoGrafica.SEMANA -> formatearFechaPatron(instante, "d MMM, HH:mm")
    else -> formatearFechaPatron(instante, "d MMM yyyy")
}
