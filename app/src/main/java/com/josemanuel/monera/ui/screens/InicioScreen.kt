package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.Posicion
import com.josemanuel.monera.data.calcularPosiciones
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.earn.valorEnStaking
import com.josemanuel.monera.data.ultimasHoras
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.BotonIcono
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CirculoAvatar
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
import com.josemanuel.monera.ui.components.MosaicoIcono
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.PuntoGrafica
import com.josemanuel.monera.ui.components.SelectorPeriodo
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TextoCambio
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.colorPanelHoja
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.LocalTemaMonera
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.data.EstadoCarga
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.MercadoUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Cartera: patrimonio total (con Earn) y su evolución por periodos, acceso a Earn y los activos.
 * Buscar y Nueva operación quedan en una barra fija bajo la lista, así nunca tapan un activo.
 */
@Composable
fun InicioScreen(
    operaciones: List<OperacionEntity>,
    estadoMercado: MercadoUiState,
    avatar: Avatar,
    iniciales: String,
    onPerfilClick: () -> Unit,
    onBuscarClick: () -> Unit,
    onNuevaOperacionClick: () -> Unit,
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
    cambiosRechazados: Int = 0
) {
    val exito = estadoMercado as? MercadoUiState.Exito
    val monedas = exito?.monedas.orEmpty()
    val actualizado = exito?.actualizado ?: System.currentTimeMillis()
    val ocultos = LocalImportesOcultos.current

    // Lo que está en staking sale de la cartera (si el usuario lo marcó) y se suma aparte, como Earn
    val operacionesCartera = remember(operaciones, stakings) { operaciones + ajustesCartera(stakings) }
    val posiciones = remember(operacionesCartera, monedas) { calcularPosiciones(operacionesCartera, monedas) }
    val activosEarn = stakings.count { it.activo }
    val valorEarn = valorEnStaking(stakings, preciosEarn)
    val parcial = stakings.any { it.activo && preciosEarn.precio(it) == null } ||
        posiciones.any { p -> monedas.none { it.id == p.cripto?.idCoinGecko } }
    val patrimonio = com.josemanuel.monera.data.MotorFinanciero.patrimonio(posiciones, valorEarn)

    var periodo by rememberSaveable { mutableStateOf(PeriodoGrafica.SEMANA) }
    var verDesglose by rememberSaveable { mutableStateOf(false) }

    // 1 mes y 1 año necesitan el histórico de cada cripto: se pide al elegir el periodo (queda en caché)
    val ids = remember(operaciones, stakings) { idsNecesarios(operaciones, stakings) }
    LaunchedEffect(periodo, ids, exito?.actualizado, LocalRecarga.current.revision) {
        if (periodo.necesitaHistorico && ids.isNotEmpty()) onCargarHistoricos(ids, periodo.dias)
    }
    val grafica = remember(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, periodo, exito?.aviso) {
        when (estadoMercado) {
            is MercadoUiState.Exito -> calcularGraficaCartera(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, periodo,
                ahora = if (estadoMercado.aviso == null) System.currentTimeMillis() else actualizado)
            is MercadoUiState.Cargando -> GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, false)
            is MercadoUiState.Error -> GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)
        }
    }

    val margen = margenPantalla()
    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Cartera", onVolver = null, grande = true) {
            BotonIcono(IconosMonera.Historial, "Mis operaciones", onHistorialClick)
            if (onAlertasClick != null) CampanaAlertas(alertasActivas, onAlertasClick)
            IconoPerfil(avatar = avatar, iniciales = iniciales, onClick = onPerfilClick)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = margen, end = margen, bottom = 12.dp)
        ) {
            item {
                TarjetaPatrimonio(
                    patrimonio = patrimonio,
                    parcial = parcial,
                    estadoMercado = estadoMercado,
                    grafica = grafica,
                    periodo = periodo,
                    onPeriodo = { periodo = it },
                    onDesglose = { verDesglose = true }
                )
                AvisoHistorico(ids, periodo, historicos)

            }

            item {
                TarjetaEarn(activos = activosEarn, valor = valorEarn.takeIf { exito != null && stakings.none { s -> s.activo && preciosEarn.precio(s) == null } }, onClick = onEarnClick)
            }

            if (cambiosRechazados > 0) {
                item(key = "rechazados") {
                    EnlaceCambiosRechazados(cambiosRechazados, onHistorialClick, modifier = Modifier.padding(top = 12.dp))
                }
            }

            item {
                TituloBloque(
                    texto = "Mis activos",
                    arriba = 14.dp,
                    accion = if (posiciones.isNotEmpty()) {
                        { EnlaceAccion(if (verPeso) "Peso en cartera" else "Cambio 24 h", onCambiarVerPeso, icono = IconosMonera.Alternar) }
                    } else null
                )
            }

            if (posiciones.isEmpty()) {
                item {
                    Text(
                        text = textoCarga(cargaOperaciones, "tu cartera")
                            ?: "Aún no tienes criptomonedas. Registra tu primera compra con «Nueva operación».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(posiciones, key = { it.nombreGuardado }) { posicion ->
                    val moneda = monedas.find { it.id == posicion.cripto?.idCoinGecko }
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

        PieAcciones {
            BotonPrincipal("Buscar", onBuscarClick, icono = Icons.Default.Search, secundario = true, modifier = Modifier.weight(1f))
            BotonPrincipal("Nueva operación", onNuevaOperacionClick, icono = Icons.Default.Add, modifier = Modifier.weight(1.48f))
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
    val descripcion = if (activas > 0) "Alertas, $activas activas" else "Alertas"
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp).semantics { contentDescription = descripcion }) {
        BadgedBox(badge = {
            if (activas > 0) {
                Badge(containerColor = coloresMonera.botonNaranja, contentColor = coloresMonera.sobreBotonNaranja) {
                    Text(activas.toString())
                }
            }
        }) {
            Icon(IconosMonera.Campana, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

/** Icono de perfil de la esquina superior derecha: abre el perfil y, desde ahí, los ajustes. */
@Composable
fun IconoPerfil(avatar: Avatar, iniciales: String, onClick: () -> Unit) {
    CirculoAvatar(
        avatar = avatar,
        iniciales = iniciales,
        tamano = Medidas.avatarCabecera,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClickLabel = "Perfil y ajustes", onClick = onClick)
    )
}

/** Tarjeta Aurora con el patrimonio, su variación en el periodo, la gráfica y el selector de periodos. */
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
    val acento = LocalTemaMonera.current?.principal?.acento ?: MaterialTheme.colorScheme.primary

    TarjetaDestacada(relleno = PaddingValues(start = 19.dp, end = 19.dp, top = 15.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClickLabel = if (ocultos) "Mostrar importes" else "Ocultar importes", onClick = cambiarOcultos)
                    .heightIn(min = 30.dp)
            ) {
                Text(if (parcial) "Valor estimado" else "Patrimonio total", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.primary)
                Icon(
                    if (ocultos) IconosMonera.OjoTachado else IconosMonera.Ojo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            when (estadoMercado) {
                is MercadoUiState.Exito -> IndicadorActualizado(formatearHora(estadoMercado.actualizado), activo = estadoMercado.aviso == null)
                MercadoUiState.Cargando -> IndicadorActualizado("Actualizando", activo = false)
                is MercadoUiState.Error -> Unit
            }
        }

        Text(
            text = if (estadoMercado is MercadoUiState.Cargando) "—" else privado(formatearEuros(patrimonio), sufijo = " €"),
            style = EstilosMonera.cifra,
            maxLines = 1,
            modifier = Modifier.padding(top = 3.dp, bottom = 2.dp)
        )

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 28.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                when {
                    estadoMercado is MercadoUiState.Cargando -> Text("Actualizando precios…", style = EstilosMonera.sub)
                    estadoMercado is MercadoUiState.Error -> Text(
                        "Valor estimado según tus operaciones",
                        style = EstilosMonera.sub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    parcial -> Text("Faltan cotizaciones · valoración parcial", style = EstilosMonera.sub)
                    desglose != null -> LineaCambio(desglose.variacion, desglose.aportacion, desglose.resultado, desglose.rentabilidad, ocultos)
                    else -> Text(textoSinVariacion(grafica.estado), style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (desglose != null) {
                Icon(
                    IconosMonera.Info,
                    contentDescription = "Desglose de la variación",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onDesglose)
                        .padding(6.dp)
                        .size(17.dp)
                )
            }
        }

        // Gráfica a todo el ancho de la tarjeta
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 6.dp, bottom = 2.dp)
                .layoutSangria(19.dp)
                .fillMaxWidth()
                .height(92.dp)
        ) {
            when {
                estadoMercado is MercadoUiState.Error -> Text(
                    "La gráfica aparecerá cuando haya precios disponibles",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
                grafica.estado == EstadoGrafica.CARGANDO -> CircularProgressIndicator(
                    strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp)
                )
                grafica.puntos.size >= 2 && grafica.puntos.any { it.valor > 0 } -> GraficaEvolucion(
                    puntos = grafica.puntos.map { PuntoGrafica(it.instante, it.valor) },
                    color = acento,
                    consultable = !ocultos,
                    etiqueta = { p -> "${formatearInstante(p.instante, periodo)} · ${formatearEuros(p.valor)}" }
                )
                else -> Text(
                    if (grafica.estado == EstadoGrafica.PARCIAL) grafica.limitacion ?: "Faltan precios históricos en euros"
                    else "Aquí verás la evolución de tu patrimonio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Si el periodo pedido es más largo que los datos que hay, se dice desde cuándo es la gráfica
        val aviso = when {
            grafica.estado == EstadoGrafica.PARCIAL && grafica.puntos.isNotEmpty() ->
                "${grafica.limitacion ?: "Histórico parcial"} · desde ${formatearInstante(grafica.puntos.first().instante, periodo)}"
            grafica.desdePrimeraOperacion && grafica.puntos.isNotEmpty() ->
                "Desde tu primera operación · ${formatearInstante(grafica.puntos.first().instante, periodo)}"
            else -> null
        }
        if (aviso != null) {
            Text(aviso, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        }

        SelectorPeriodo(
            opciones = PeriodoGrafica.etiquetas,
            seleccion = periodo.ordinal,
            onSeleccion = { onPeriodo(PeriodoGrafica.entries[it]) }
        )
    }
}

/**
 * Línea de variación del periodo. Sin aportaciones es el cambio del patrimonio; si hubo dinero nuevo,
 * lo que se pinta en verde o rojo es solo el resultado (una aportación no es una ganancia) y se indica la aportación.
 */
@Composable
private fun LineaCambio(variacion: Double, aportacion: Double, resultado: Double, rentabilidad: Double?, ocultos: Boolean) {
    val hayAportacion = kotlin.math.abs(aportacion) >= 0.005
    Column {
        TextoCambio(euros = if (hayAportacion) resultado else variacion, porcentaje = rentabilidad, ocultarEuros = ocultos)
        if (hayAportacion) {
            Text(
                text = "Resultado · ${if (aportacion > 0) "aportaste" else "retiraste"} ${if (ocultos) "$OCULTO €" else formatearEuros(kotlin.math.abs(aportacion))}",
                style = EstilosMonera.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
    HojaInferior(titulo = if (grafica.estado == EstadoGrafica.PARCIAL) "Desde ${formatearInstante(d.desde, periodo)}" else "Cambio en ${periodo.etiqueta}", onCerrar = onCerrar) {
        Panel(color = colorPanelHoja()) {
            FilaPar("Saldo inicial · ${formatearDiaMes(d.desde)}", privado(formatearEuros(d.inicial)))
            Divisor()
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
        Text(
            text = "La aportación neta incluye compras y ventas con comisiones, saldos iniciales y movimientos externos de Earn. El porcentaje pondera cada flujo por el tiempo invertido.",
            style = EstilosMonera.sub,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
        )
        if (grafica.porActivo.isNotEmpty()) {
            TituloBloque("Resultado por activo", arriba = 4.dp)
            Panel(color = colorPanelHoja()) {
                grafica.porActivo.forEachIndexed { i, activo ->
                    if (i > 0) Divisor()
                    val porcentaje = activo.rentabilidad?.let { " · ${porcentajeConSigno(it)}" }.orEmpty()
                    FilaPar(activo.nombre, conSigno(activo.resultado) + porcentaje, colorValor = colorCambio(activo.resultado))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        BotonPrincipal("Resumen semanal", onResumen, icono = Icons.AutoMirrored.Filled.ArrowForward, modifier = Modifier.fillMaxWidth())
    }
}

/** Acceso compacto a Earn: lo que hay en staking, que ya está incluido en el patrimonio. */
@Composable
private fun TarjetaEarn(activos: Int, valor: Double?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Medidas.radioPanel),
        color = colorPanel(),
        shadowElevation = if (LocalTemaMonera.current != null) 1.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            MosaicoIcono(IconosMonera.Brote)
            Column(modifier = Modifier.weight(1f)) {
                Text("Earn", style = EstilosMonera.nombre)
                Text(
                    text = when (activos) {
                        0 -> "Registra lo que tienes en staking"
                        else -> "Incluido en el total"
                    },
                    style = EstilosMonera.sub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (activos > 0) {
                Text(text = valor?.let { privado(formatearEuros(it)) } ?: "—", style = EstilosMonera.valor)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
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
        subtitulo = if (ocultos) "$OCULTO $simbolo" else "${formatearUnidades(posicion.unidades)} $simbolo",
        valor = if (cargando) "—" else privado(formatearEuros(posicion.valor)),
        detalle = when {
            verPeso -> peso?.let { String.format(Locale.forLanguageTag("es-ES"), "%.1f %%", it) }
            else -> cambio24h?.let { porcentajeConSigno(it) }
        },
        colorDetalle = if (!verPeso && cambio24h != null) colorCambio(cambio24h) else MaterialTheme.colorScheme.onSurfaceVariant,
        minigrafica = if (!verPeso) serie24h else null,
        colorGrafica = colorCambio(cambio24h ?: 0.0),
        onClick = if (cripto != null) onClick else null
    )
}

/** La gráfica de la tarjeta ocupa también su relleno lateral, de borde a borde. */
internal fun Modifier.layoutSangria(sangria: androidx.compose.ui.unit.Dp): Modifier = this.then(
    Modifier.layout { medible, restricciones ->
        val extra = sangria.roundToPx() * 2
        val colocable = medible.measure(restricciones.copy(maxWidth = restricciones.maxWidth + extra, minWidth = restricciones.minWidth + extra))
        layout(restricciones.maxWidth, colocable.height) { colocable.place(-extra / 2, 0) }
    }
)

private val ES = Locale.forLanguageTag("es-ES")

fun formatearHora(instante: Long): String = SimpleDateFormat("HH:mm", ES).format(Date(instante))

fun formatearDiaMes(instante: Long): String = SimpleDateFormat("d MMM", ES).format(Date(instante))

/** Fecha de un punto de la gráfica: la hora en 24 h, el día y la hora en 7 días y el día en periodos largos. */
fun formatearInstante(instante: Long, periodo: PeriodoGrafica): String = when (periodo) {
    PeriodoGrafica.DIA -> SimpleDateFormat("HH:mm", ES).format(Date(instante))
    PeriodoGrafica.SEMANA -> SimpleDateFormat("d MMM, HH:mm", ES).format(Date(instante))
    else -> SimpleDateFormat("d MMM yyyy", ES).format(Date(instante))
}
