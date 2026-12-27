package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.earn.posicionConEarn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.josemanuel.monera.ui.components.TextoAjustado
import com.josemanuel.monera.data.earn.criptosSinCompra
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.data.EstadoValoracion
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.Posicion
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.posiciones
import com.josemanuel.monera.data.ultimasHoras
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.ui.components.BarraPuestoGanado
import com.josemanuel.monera.ui.components.BotonIcono
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CifraRodante
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.FilaActivo
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.GraficaEvolucion
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.IndicadorActualizado
import com.josemanuel.monera.ui.components.LocalCambiarImportesOcultos
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PilaMonedas
import com.josemanuel.monera.ui.components.PuntoGrafica
import com.josemanuel.monera.ui.components.SelectorPeriodo
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.VacioConMoneda
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.colorPanelHoja
import com.josemanuel.monera.ui.components.entrada
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.components.hundir
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.pantallaEstrecha
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.SobreBloque
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.MercadoUiState

/**
 * Cartera: patrimonio total (con Earn) y su evolución por periodos, acceso a Earn y los activos.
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
    stakings: List<Staking> = emptyList(),
    preciosEarn: PreciosEarn = PreciosEarn(),
    onEarnClick: () -> Unit = {},
    onHistorialClick: () -> Unit = {},
    onResumenClick: () -> Unit = {},
    historicos: Map<String, EstadoHistorico> = emptyMap(),
    onCargarHistoricos: suspend (ids: Set<String>, dias: Int) -> Unit = { _, _ -> },
    verPeso: Boolean = false,
    onCambiarVerPeso: () -> Unit = {},
    alertasActivas: Int = 0,
    onAlertasClick: (() -> Unit)? = null,
    /** Cargando, lista o error de las operaciones: sin operaciones aún no se invita a la primera compra. */
    cargaOperaciones: EstadoCarga = EstadoCarga.LISTA,
    /** Cambios que el servidor no aceptó (B1); se revisan en el historial. */
    cambiosRechazados: Int = 0,
    /** Abre el alta de una operación de esa cripto, para apuntar la compra que falta. */
    onAnadirCompra: (Criptomoneda, Long?) -> Unit = { _, _ -> },
    /** Lo primero que se ve, si lo hay: los avisos de alertas sin mirar. */
    avisos: @Composable () -> Unit = {}
) {
    val exito = estadoMercado as? MercadoUiState.Exito
    val monedas = exito?.monedas.orEmpty()
    val actualizado = exito?.actualizado ?: ahoraMs()
    val ocultos = LocalImportesOcultos.current

    // Lo que está en staking sale de la cartera (si el usuario lo marcó) y se suma aparte, como Earn
    // Una sola valoración (B3): lo mismo que ven Earn y Alertas. Un precio que falta deja la valoración parcial, no a cero
    val valoracion = remember(operaciones, stakings, monedas, preciosEarn) { valorarCartera(operaciones, stakings, monedas, preciosEarn) }
    val posiciones = valoracion.posiciones
    val activosEarn = valoracion.earn.size
    val valorEarn = valoracion.valorEarn
    val parcial = valoracion.estado == EstadoValoracion.PARCIAL
    val patrimonio = valoracion.total

    var periodo by rememberSaveable { mutableStateOf(PeriodoGrafica.SEMANA) }
    var verDesglose by rememberSaveable { mutableStateOf(false) }

    // 1 mes y 1 año necesitan el histórico de cada cripto: se pide al elegir el periodo (queda en caché)
    val ids = remember(operaciones, stakings) { idsNecesarios(operaciones, stakings) }
    val dias = remember(periodo, operaciones, stakings, actualizado) { diasDeHistorico(periodo, operaciones, stakings, actualizado) }
    LaunchedEffect(dias, ids, exito?.actualizado, LocalRecarga.current.revision) {
        if (dias != null && ids.isNotEmpty()) onCargarHistoricos(ids, dias)
    }
    val grafica = remember(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, periodo, exito?.aviso) {
        when (estadoMercado) {
            is MercadoUiState.Exito -> calcularGraficaCartera(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, periodo,
                ahora = if (estadoMercado.aviso == null) ahoraMs() else actualizado)
            is MercadoUiState.Cargando -> GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, false)
            is MercadoUiState.Error -> GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)
        }
    }

    val margen = margenPantalla()
    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Cartera", onVolver = null, grande = true) {
            BotonIcono(IconosMonera.Historial, "Mis operaciones", onHistorialClick)
            if (onAlertasClick != null) CampanaAlertas(alertasActivas, onAlertasClick)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = margen, end = margen, bottom = 24.dp)
        ) {
            item {
                // En el mismo elemento que la tarjeta: si fuera otro, al llegar un aviso la lista lo dejaría por encima, sin verse
                avisos()
                TarjetaPatrimonio(
                    patrimonio = patrimonio,
                    parcial = parcial,
                    estadoMercado = estadoMercado,
                    grafica = grafica,
                    periodo = periodo,
                    onPeriodo = { periodo = it },
                    onDesglose = { verDesglose = true }
                )
                AvisoHistorico(ids, dias, historicos)
                AvisoComprasSinApuntar(operaciones, stakings, onAnadirCompra, Modifier.padding(top = 10.dp))
            }

            item {
                TarjetaEarn(
                    activos = activosEarn,
                    valor = valorEarn.takeIf { exito != null && valoracion.earnCompleto },
                    parte = if (exito != null && patrimonio > 0) valorEarn / patrimonio else null,
                    onClick = onEarnClick
                )
            }

            if (cambiosRechazados > 0) {
                item(key = "rechazados") {
                    EnlaceCambiosRechazados(cambiosRechazados, onHistorialClick, modifier = Modifier.padding(top = 12.dp))
                }
            }

            if (posiciones.isEmpty()) {
                val espera = textoCarga(cargaOperaciones, "tu cartera")
                item {
                    if (espera != null || valoracion.soloEarn) Text(
                        text = espera ?: "Todo lo que tienes está en Earn.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 20.dp)
                    )
                    else VacioConMoneda("Tu primera moneda", nota = "Añade lo que ya tienes o registra una compra", ganada = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BotonPrincipal("Ya tengo criptos", onSaldoInicialClick, icono = null, modifier = Modifier.fillMaxWidth())
                            BotonPrincipal("Registrar una compra", onNuevaOperacionClick, icono = null, secundario = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            } else {
                item {
                    TituloBloque(
                        texto = "Mis activos",
                        arriba = 14.dp,
                        accion = { EnlaceAccion(if (verPeso) "Peso en cartera" else "Cambio 24 h", onCambiarVerPeso, icono = IconosMonera.Alternar) }
                    )
                }
                itemsIndexed(posiciones, key = { _, it -> it.nombreGuardado }) { i, posicion ->
                    val moneda = monedas.find { it.id == posicion.cripto?.idCoinGecko }
                    Box(Modifier.entrada(i + 3)) {
                        FilaPosicion(
                            posicion = posicion,
                            cambio24h = moneda?.porcentajeCambio24h,
                            serie24h = moneda?.evolucion7d?.ultimasHoras(24),
                            peso = if (exito != null && patrimonio > 0) posicion.valor / patrimonio * 100 else null,
                            cargando = estadoMercado is MercadoUiState.Cargando,
                            verPeso = verPeso,
                            ocultos = ocultos,
                            onClick = { posicion.cripto?.let(onCriptoClick) }
                        )
                    }
                }
            }
        }
    }

    if (verDesglose) {
        HojaDesglose(
            grafica = grafica,
            periodo = periodo,
            patrimonio = patrimonio,
            onResumen = {
                verDesglose = false
                onResumenClick()
            },
            onCerrar = { verDesglose = false }
        )
    }
}

/** Campana de «Mis alertas» junto al avatar, con el número de alertas activas. */
@Composable
private fun CampanaAlertas(activas: Int, onClick: () -> Unit) {
    val descripcion = if (activas > 0) "Alertas, $activas ${if (activas == 1) "activa" else "activas"}" else "Alertas"
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp).semantics { contentDescription = descripcion }) {
        BadgedBox(badge = {
            if (activas > 0) {
                Badge(containerColor = paleta.boton, contentColor = paleta.sobreBoton) {
                    // Del tamaño del globo: si creciera con la letra del sistema, dejaría de ser redondo
                    Text(activas.toString(), fontSize = with(LocalDensity.current) { 11.dp.toSp() }, lineHeight = with(LocalDensity.current) { 14.dp.toSp() })
                }
            }
        }) {
            Icon(IconosMonera.Campana, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

/** Bloque con el patrimonio, de dónde sale (la pila de monedas a escala), la gráfica y el selector de periodos. */
@Composable
private fun TarjetaPatrimonio(
    parcial: Boolean,
    patrimonio: Double,
    estadoMercado: MercadoUiState,
    grafica: GraficaCartera,
    periodo: PeriodoGrafica,
    onPeriodo: (PeriodoGrafica) -> Unit,
    onDesglose: () -> Unit
) {
    val ocultos = LocalImportesOcultos.current
    val cambiarOcultos = LocalCambiarImportesOcultos.current
    val desglose = grafica.desglose

    TarjetaDestacada(relleno = PaddingValues(start = 20.dp, end = 20.dp, top = 15.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                // Sin weight: el hueco de en medio se lleva todo el sobrante y la hora llega al borde
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClickLabel = if (ocultos) "Mostrar importes" else "Ocultar importes", onClick = cambiarOcultos)
                    // VoiceOver y TalkBack dicen además si los importes están ocultos ahora
                    .semantics {
                        contentDescription = "Patrimonio total, ${if (ocultos) "mostrar" else "ocultar"} importes"
                        stateDescription = if (ocultos) "Importes ocultos" else "Importes visibles"
                    }
                    .heightIn(min = 32.dp)
            ) {
                Text(if (parcial) "Valor estimado" else "Patrimonio total", style = EstilosMonera.antetitulo)
                Icon(if (ocultos) IconosMonera.OjoTachado else IconosMonera.Ojo, contentDescription = null, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.weight(1f))
            when (estadoMercado) {
                is MercadoUiState.Exito -> IndicadorActualizado(formatearHora(estadoMercado.actualizado), activo = estadoMercado.aviso == null)
                MercadoUiState.Cargando -> IndicadorActualizado("Actualizando", activo = false)
                is MercadoUiState.Error -> Unit
            }
        }

        if (estadoMercado is MercadoUiState.Cargando) Text("—", style = EstilosMonera.cifra, maxLines = 1)
        else CifraRodante(privado(formatearEuros(patrimonio), sufijo = " €"))

        when {
            estadoMercado is MercadoUiState.Exito && !parcial && desglose != null ->
                DeDondeSale(desglose, ocultos, onDesglose)
            // Mientras carga, el periodo solo cambia la gráfica: nada que decir aquí
            estadoMercado is MercadoUiState.Cargando || grafica.estado == EstadoGrafica.CARGANDO -> Unit
            patrimonio <= 0 && grafica.estado == EstadoGrafica.SIN_DATOS -> Unit
            else -> Text(
                when {
                    estadoMercado is MercadoUiState.Error -> "Según tus operaciones, sin precios de hoy"
                    parcial -> "Faltan cotizaciones"
                    else -> textoSinVariacion(grafica.estado)
                },
                style = EstilosMonera.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Normalmente lo ofrece la barra de aviso de arriba
        val recarga = LocalRecarga.current
        if (estadoMercado is MercadoUiState.Error && !recarga.avisoVisible) EnlaceAccion("Reintentar", recarga.reintentar)

        // Gráfica a todo el ancho de la tarjeta
        val hayGrafica = grafica.puntos.size >= 2 && grafica.puntos.any { it.valor > 0 }
        if (hayGrafica || estadoMercado is MercadoUiState.Cargando || grafica.estado == EstadoGrafica.CARGANDO) Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 6.dp, bottom = 6.dp)
                .layoutSangria(20.dp)
                .fillMaxWidth()
                .height(104.dp)
        ) {
            if (hayGrafica) GraficaEvolucion(
                puntos = grafica.puntos.map { PuntoGrafica(it.instante, it.valor) },
                color = paleta.tinta,
                consultable = !ocultos,
                etiqueta = { p -> "${formatearInstante(p.instante, periodo)} · ${formatearEuros(p.valor)}" }
            ) else MonedaCargando()
        } else Spacer(Modifier.height(14.dp))

        // Si el periodo pedido es más largo que los datos que hay, se dice desde cuándo es la gráfica
        val aviso = when {
            grafica.estado == EstadoGrafica.PARCIAL && grafica.puntos.isNotEmpty() ->
                "${grafica.limitacion ?: "Histórico parcial"} · desde ${formatearInstante(grafica.puntos.first().instante, periodo)}"
            textoEstimados(grafica) != null -> textoEstimados(grafica)
            grafica.desdePrimeraOperacion && grafica.puntos.isNotEmpty() ->
                "Desde tu primera operación · ${formatearInstante(grafica.puntos.first().instante, periodo)}"
            else -> null
        }
        if (aviso != null) {
            Text(aviso, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
        }

        // Sin operaciones no hay periodos que comparar: el siguiente paso está debajo
        if (patrimonio > 0 || grafica.estado != EstadoGrafica.SIN_DATOS) SelectorPeriodo(
            opciones = PeriodoGrafica.etiquetas,
            seleccion = periodo.ordinal,
            onSeleccion = { onPeriodo(PeriodoGrafica.entries[it]) }
        )
    }
}

/**
 * De dónde sale el patrimonio en el periodo: lo que había, lo que se puso y lo que se ganó, y a la derecha
 * las mismas tres cosas en monedas a escala. Al pulsarlo se abre el desglose.
 */
@Composable
private fun DeDondeSale(desglose: DesgloseVariacion, ocultos: Boolean, onDesglose: () -> Unit) {
    val aportacion = desglose.aportacion
    val resultado = desglose.resultado
    fun importe(v: Double) = if (ocultos) "$OCULTO €" else formatearEuros(kotlin.math.abs(v))
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "Ver el desglose", onClick = onDesglose)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).padding(bottom = 4.dp)) {
            desglose.rentabilidad?.let { r ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .padding(bottom = 5.dp)
                        .clip(CircleShape)
                        .background(paleta.tinta)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    val claro = if (paleta.oscura) MaterialTheme.colorScheme.background else Color.White
                    Icon(if (resultado < 0) IconosMonera.Baja else IconosMonera.Sube, contentDescription = null, tint = claro, modifier = Modifier.size(15.dp))
                    Text(porcentajeConSigno(r), color = claro, style = EstilosMonera.valorPar.copy(fontSize = 14.sp, lineHeight = 18.sp))
                }
            }
            // Si el periodo empieza con tu primera operación, antes no había nada que enseñar
            if (desglose.inicial >= 0.005) Origen("Tenías", importe(desglose.inicial), paleta.puesto)
            if (kotlin.math.abs(aportacion) >= 0.005) Origen(if (aportacion > 0) "Pusiste" else "Sacaste", importe(aportacion), paleta.puesto)
            Origen(if (resultado < 0) "Perdiste" else "Ganaste", importe(resultado), if (resultado < 0) null else paleta.ganado)
        }
        PilaMonedas(
            puesto = desglose.inicial + aportacion,
            ganado = resultado,
            ancho = if (pantallaEstrecha()) 78.dp else 96.dp,
            monedas = 7
        )
    }
}

/**
 * Un renglón de [DeDondeSale]: el punto de su color (hueco si es lo que se perdió), el verbo y el importe. Si no caben
 * en la misma línea (letra grande o cantidades enormes), el importe baja debajo del verbo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Origen(verbo: String, importe: String, color: Color?) {
    val anchoVerbo = with(LocalDensity.current) { 58.sp.toDp() }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
        val borde = paleta.tinta
        val alto = with(LocalDensity.current) { EstilosMonera.valorPar.lineHeight.toDp() }
        Box(Modifier.height(alto), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(10.dp).clip(CircleShape)
                    .then(if (color != null) Modifier.background(color) else Modifier)
                    .border(1.2.dp, borde, CircleShape)
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Text(
                verbo, style = EstilosMonera.sub.copy(fontSize = 13.sp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = anchoVerbo)
            )
            TextoAjustado(importe, EstilosMonera.valorPar)
        }
    }
}

/** «Hasta el 18 dic, SN51 se valora por los TAO que pusiste», o null si todo tiene precio en todo el periodo. */
fun textoEstimados(grafica: GraficaCartera): String? {
    val ultimo = grafica.estimados.maxOfOrNull { it.second } ?: return null
    val nombres = grafica.estimados.map { it.first.simbolo }.distinct()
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

/** Hoja con el desglose de la variación: saldo inicial, aportación neta, resultado y saldo actual. */
@Composable
private fun HojaDesglose(
    grafica: GraficaCartera,
    periodo: PeriodoGrafica,
    patrimonio: Double,
    onResumen: () -> Unit,
    onCerrar: () -> Unit
) {
    val d = grafica.desglose ?: return
    val ocultos = LocalImportesOcultos.current
    fun conSigno(v: Double) = if (ocultos) "$OCULTO €" else eurosConSigno(v)
    HojaInferior(titulo = if (grafica.estado == EstadoGrafica.PARCIAL) "Desde ${formatearInstante(d.desde, periodo)}" else if (periodo == PeriodoGrafica.TODO) "Desde tu primera operación" else "Cambio en ${periodo.etiqueta}", onCerrar = onCerrar) {
        BarraPuestoGanado(d.inicial + d.aportacion, d.resultado, Modifier.padding(top = 4.dp, bottom = 14.dp), alto = 22.dp)
        Panel(color = colorPanelHoja()) {
            if (d.inicial >= 0.005) {
                FilaPar("Tenías el ${formatearDiaMes(d.desde)}", privado(formatearEuros(d.inicial)))
                Divisor()
            }
            FilaPar("Aportación neta", conSigno(d.aportacion))
            Divisor()
            FilaPar(
                "Resultado" + (d.rentabilidad?.let { " (${porcentajeConSigno(it)})" } ?: ""),
                conSigno(d.resultado),
                colorValor = colorCambio(d.resultado)
            )
            Divisor()
            FilaPar("Saldo actual", privado(formatearEuros(patrimonio)))
        }
        if (grafica.porActivo.isNotEmpty()) {
            TituloBloque("Por activo", arriba = 12.dp)
            Panel(color = colorPanelHoja()) {
                grafica.porActivo.forEachIndexed { i, activo ->
                    if (i > 0) Divisor()
                    val porcentaje = activo.rentabilidad?.let { " · ${porcentajeConSigno(it)}" }.orEmpty()
                    FilaPar(activo.nombre, conSigno(activo.resultado) + porcentaje, colorValor = colorCambio(activo.resultado))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        BotonPrincipal("Ver tu semana", onResumen, icono = Icons.AutoMirrored.Filled.ArrowForward, modifier = Modifier.fillMaxWidth())
    }
}

/** Acceso a Earn: lo que hay en staking y qué parte es del patrimonio, donde ya está contado. */
@Composable
private fun TarjetaEarn(activos: Int, valor: Double?, parte: Double?, onClick: () -> Unit) {
    val toque = remember { MutableInteractionSource() }
    SobreBloque {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .padding(top = 10.dp)
                .hundir(toque)
                .fillMaxWidth()
                .clip(RoundedCornerShape(Medidas.radioPanel))
                .background(paleta.suelo)
                .clickable(toque, null, onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Earn", style = EstilosMonera.tituloBloque)
                Text(
                    text = when {
                        activos == 0 -> "Añade tu staking"
                        parte != null -> "${formatearNumero(parte * 100, 0, miles = false)} % de tu cartera"
                        else -> "Tu staking"
                    },
                    style = EstilosMonera.sub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (activos > 0) {
                TextoAjustado(valor?.let { privado(formatearEuros(it)) } ?: "—", EstilosMonera.cifraMedia.copy(fontSize = 23.sp), Modifier.widthIn(max = 190.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun FilaPosicion(
    posicion: Posicion,
    cambio24h: Double?,
    serie24h: List<Double>?,
    peso: Double?,
    cargando: Boolean,
    verPeso: Boolean,
    ocultos: Boolean,
    onClick: () -> Unit
) {
    val cripto = posicion.cripto
    val simbolo = cripto?.simbolo.orEmpty()
    FilaActivo(
        logo = { LogoActivo(cripto, 36.dp) },
        titulo = cripto?.nombre ?: posicion.nombreGuardado,
        subtitulo = if (ocultos) "$OCULTO $simbolo" else "${formatearCantidad(posicion.unidades)} $simbolo",
        valor = if (cargando) "—" else if (posicion.precio <= 0) "Sin precio" else privado(formatearValor(posicion.valor)),
        detalle = when {
            verPeso -> peso?.let { formatearNumero(it, 1, miles = false) + " %" }
            else -> cambio24h?.let { porcentajeConSigno(it) }
        },
        colorDetalle = if (!verPeso && cambio24h != null) colorCambio(cambio24h) else MaterialTheme.colorScheme.onSurfaceVariant,
        minigrafica = if (!verPeso) serie24h else null,
        parte = if (verPeso) peso?.let { (it / 100).toFloat() } else null,
        colorGrafica = colorCambio(cambio24h ?: 0.0),
        onClick = if (cripto != null) onClick else null
    )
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
