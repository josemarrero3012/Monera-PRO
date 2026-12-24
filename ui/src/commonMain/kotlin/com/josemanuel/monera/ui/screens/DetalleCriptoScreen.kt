package com.josemanuel.monera.ui.screens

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DIA_MS
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.calcularCoste
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.serie7d
import com.josemanuel.monera.data.sumaDecimal
import com.josemanuel.monera.ui.components.BarraPuestoGanado
import com.josemanuel.monera.ui.components.BotonIcono
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.BotonRedondo
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CifraRodante
import com.josemanuel.monera.ui.components.DatoConPunto
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.GraficaEvolucion
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.IndicadorActualizado
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.MarcaGrafica
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.PuntoGrafica
import com.josemanuel.monera.ui.components.SeccionDesplegable
import com.josemanuel.monera.ui.components.SelectorPeriodo
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TextoCambio
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.pantallaEstrecha
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.claveHistorico

/**
 * Detalle de una criptomoneda: precio y gráfica por periodos, tu posición (unidades, coste medio y
 * ganancia latente), el rango de 24 h y las estadísticas de mercado en una sección desplegable.
 */
@Composable
fun DetalleCriptoScreen(
    cripto: Criptomoneda,
    moneda: MonedaMercado?,
    operaciones: List<OperacionEntity>,
    onVolver: () -> Unit,
    onOperar: () -> Unit,
    siguiendo: Boolean = false,
    onSeguir: (() -> Unit)? = null,
    stakings: List<Staking> = emptyList(),
    preciosGuardados: Boolean = false,
    actualizado: Long = ahoraMs(),
    historicos: Map<String, EstadoHistorico> = emptyMap(),
    onCargarHistorico: suspend (idCoinGecko: String, dias: Int) -> Unit = { _, _ -> },
    onHistorial: (() -> Unit)? = null,
    onAvisar: (() -> Unit)? = null
) {
    val margen = margenPantalla()
    var periodo by rememberSaveable { mutableStateOf(PeriodoGrafica.DIA) }
    var estadisticasAbiertas by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(cripto, periodo, actualizado / 60_000L, LocalRecarga.current.revision) {
        if (periodo.necesitaHistorico) onCargarHistorico(cripto.idCoinGecko, periodo.dias)
    }

    // Operaciones de esta cripto (las guardadas) y los movimientos de staking que sacan o devuelven unidades
    val propias = remember(operaciones, cripto) {
        operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto }
    }
    val coste = remember(propias) { calcularCoste(propias) }
    val unidadesEnEarn = remember(stakings, cripto) {
        stakings.filter { it.activo && it.criptomoneda == cripto }.sumaDecimal { it.cantidad }
    }
    val unidadesDisponibles = remember(propias, stakings, cripto) {
        val ajustes = ajustesCartera(stakings).filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto }
        MotorFinanciero.unidadesNetas(propias + ajustes).coerceAtLeast(0.0)
    }
    val grafica = remember(moneda, periodo, historicos, actualizado) { graficaPrecio(moneda, periodo, historicos, actualizado) }

    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(
            titulo = cripto.nombre,
            onVolver = onVolver,
            inicio = { LogoActivo(cripto, 34.dp) }
        ) {
            // Seguir la cripto la añade a tu watchlist (la ven tus amigos si lo permites en Privacidad)
            if (onSeguir != null) {
                BotonIcono(
                    icono = if (siguiendo) Icons.Filled.Star else IconosMonera.Estrella,
                    descripcion = if (siguiendo) "Dejar de seguir" else "Seguir",
                    onClick = onSeguir,
                    tinte = if (siguiendo) paleta.tinta else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = margen)
        ) {
            TarjetaPrecio(cripto, moneda, periodo, grafica, actualizado, preciosGuardados, coste, propias, onPeriodo = { periodo = it })

            AvisoHistorico(listOf(cripto.idCoinGecko), periodo, historicos)

            // Tu posición: solo si has operado con esta cripto
            if (propias.isNotEmpty() || unidadesEnEarn > 0) {
                TituloBloque(
                    texto = "Tu posición",
                    accion = onHistorial?.let { { EnlaceAccion("Historial", it) } }
                )
                BloquePosicion(cripto, moneda, coste, unidadesDisponibles, unidadesEnEarn)
            }

            if (moneda != null) {
                TituloBloque(texto = "Mercado")
                Panel {
                    val minimo = moneda.minimo24h
                    val maximo = moneda.maximo24h
                    if (minimo != null && maximo != null && maximo > minimo) {
                        // El rango de CoinGecko puede llegar con retraso respecto al precio: se amplía para que lo incluya
                        RangoDia(minOf(minimo, moneda.precioActual), maxOf(maximo, moneda.precioActual), moneda.precioActual)
                        Divisor()
                    }
                    SeccionDesplegable(
                        titulo = "Estadísticas",
                        abierta = estadisticasAbiertas,
                        onCambio = { estadisticasAbiertas = it }
                    ) {
                        val filas = estadisticasMercado(moneda, cripto)
                        filas.forEach { (etiqueta, valor) ->
                            Divisor()
                            FilaPar(etiqueta, valor)
                        }
                    }
                }
                Text(
                    text = "Datos de CoinGecko",
                    style = EstilosMonera.sub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 3.dp, top = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        PieAcciones {
            // Abre «Nueva alerta» con esta cripto ya elegida
            if (onAvisar != null) BotonRedondo(IconosMonera.Campana, "Avisarme de este precio", onAvisar)
            BotonPrincipal(texto = "Nueva operación", onClick = onOperar, modifier = Modifier.weight(1f))
        }
    }
}

/** Serie de precios de un periodo, su variación y si aún se está cargando o no hay datos. */
internal data class GraficaPrecio(
    val puntos: List<PuntoGrafica>,
    val cambioPorcentaje: Double?,
    val cargando: Boolean,
    val error: Boolean
)

internal fun graficaPrecio(
    moneda: MonedaMercado?,
    periodo: PeriodoGrafica,
    historicos: Map<String, EstadoHistorico>,
    actualizado: Long
): GraficaPrecio {
    if (moneda == null) return GraficaPrecio(emptyList(), null, cargando = false, error = false)
    val corta = moneda.serie7d(actualizado)
    val estado = if (periodo.necesitaHistorico) historicos[claveHistorico(moneda.id, periodo.dias)] else null
    val serie = when {
        !periodo.necesitaHistorico -> corta
        estado is EstadoHistorico.Listo -> estado.serie.combinar(corta)
        else -> return GraficaPrecio(emptyList(), null, cargando = estado !is EstadoHistorico.Error, error = estado is EstadoHistorico.Error)
    }
    val desde = periodo.inicio(actualizado)
    // La serie horaria ya asigna la hora de actualización a su última muestra.
    // Reserva ese instante para la cotización real, incluso si la muestra es anterior.
    val puntos = serie.puntos.filter { it.first in desde until actualizado }
        .map { PuntoGrafica(it.first, it.second) }.toMutableList()
    if (puntos.isNotEmpty()) puntos += PuntoGrafica(actualizado, moneda.precioActual)
    val cambio = when {
        periodo == PeriodoGrafica.DIA -> moneda.porcentajeCambio24h
        puntos.size >= 2 && puntos.first().valor > 0 -> (puntos.last().valor / puntos.first().valor - 1) * 100
        else -> null
    }
    return GraficaPrecio(puntos, cambio, cargando = false, error = false)
}

@Composable
private fun TarjetaPrecio(
    cripto: Criptomoneda,
    moneda: MonedaMercado?,
    periodo: PeriodoGrafica,
    grafica: GraficaPrecio,
    actualizado: Long,
    preciosGuardados: Boolean,
    coste: com.josemanuel.monera.data.CostePosicion,
    propias: List<OperacionEntity>,
    onPeriodo: (PeriodoGrafica) -> Unit
) {
    TarjetaDestacada {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Precio de ${cripto.simbolo}",
                style = EstilosMonera.antetitulo,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            if (moneda != null) IndicadorActualizado(formatearHora(actualizado), activo = !preciosGuardados)
        }
        if (moneda == null) Text("—", style = EstilosMonera.cifra, maxLines = 1)
        else CifraRodante(formatearPrecio(moneda.precioActual), Modifier.padding(top = 2.dp))
        when {
            moneda == null -> Text("Precio no disponible ahora", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
            grafica.cambioPorcentaje != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                val pct = grafica.cambioPorcentaje
                // Cambio en euros de una unidad durante el periodo
                val euros = moneda.precioActual - moneda.precioActual / (1 + pct / 100)
                TextoCambio(euros = euros, porcentaje = pct)
            }
        }

        // Tus compras y ventas de este periodo, sobre la curva
        val desde = grafica.puntos.firstOrNull()?.instante ?: Long.MAX_VALUE
        val marcas = propias.filter { it.fecha >= desde }.map { MarcaGrafica(it.fecha, compra = !it.esVenta) }
        val ocultos = LocalImportesOcultos.current
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 6.dp, bottom = 8.dp)
                .layoutSangria(if (pantallaEstrecha()) 14.dp else 19.dp)
                .fillMaxWidth()
                .height(132.dp)
        ) {
            when {
                grafica.cargando -> MonedaCargando(descripcion = "Cargando la gráfica")
                grafica.puntos.size >= 2 -> GraficaEvolucion(
                    puntos = grafica.puntos,
                    color = paleta.tinta,
                    marcas = marcas,
                    referencia = coste.costeMedio?.takeIf { coste.baseConocida && !ocultos },
                    etiqueta = { p -> "${formatearInstante(p.instante, periodo)} · ${formatearPrecio(p.valor)}" }
                )
                else -> Text(
                    if (grafica.error) "Histórico no disponible ahora" else "Sin datos para este periodo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val primero = grafica.puntos.firstOrNull()
        if (periodo.necesitaHistorico && primero != null && primero.instante > periodo.inicio(actualizado) +
            (if (periodo == PeriodoGrafica.CINCO_ANOS) 7 else 1) * DIA_MS) {
            Text("Desde ${formatearInstante(primero.instante, periodo)}", style = EstilosMonera.sub)
        }
        SelectorPeriodo(
            opciones = PeriodoGrafica.etiquetas,
            seleccion = periodo.ordinal,
            onSeleccion = { onPeriodo(PeriodoGrafica.entries[it]) }
        )
    }
}


/**
 * Lo que tienes de esta cripto, en móvil: cuánto vale, qué parte pusiste y qué parte es ganancia, a escala.
 * El resto de datos (coste medio, Earn, lo ya cobrado) va debajo y solo si existe.
 */
@Composable
private fun BloquePosicion(
    cripto: Criptomoneda,
    moneda: MonedaMercado?,
    coste: com.josemanuel.monera.data.CostePosicion,
    unidadesDisponibles: Double,
    unidadesEnEarn: Double
) {
    val ocultos = LocalImportesOcultos.current
    val precio = moneda?.precioActual
    val total = MotorFinanciero.suma(unidadesDisponibles, unidadesEnEarn)
    val comparable = coste.unidades == total && coste.baseConocida
    val latente = precio?.takeIf { comparable && total > 0 }?.let { coste.gananciaLatente(it) }
    Panel {
        Column(Modifier.padding(vertical = 14.dp)) {
            CifraRodante(
                if (precio != null) privado(formatearEuros(MotorFinanciero.producto(total, precio))) else "—",
                estilo = EstilosMonera.cifraMedia.copy(fontSize = 34.sp, lineHeight = 38.sp)
            )
            Text(privado("${formatearCantidad(total)} ${cripto.simbolo}", ""), style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (latente != null) {
                BarraPuestoGanado(coste.coste, latente, Modifier.padding(top = 14.dp, bottom = 12.dp), alto = 22.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DatoConPunto("Pusiste", privado(formatearEuros(coste.coste)), paleta.puesto, Modifier.weight(1f))
                    val pct = MotorFinanciero.porcentaje(latente, coste.coste)
                    DatoConPunto(
                        (if (latente < 0) "Pierdes" else "Ganas") + pct?.let { " · ${porcentajeConSigno(it, 1)}" }.orEmpty(),
                        if (ocultos) "$OCULTO €" else formatearEuros(kotlin.math.abs(latente)),
                        if (latente < 0) null else paleta.ganado,
                        Modifier.weight(1f)
                    )
                }
            }
        }
        if (!comparable && total > 0) {
            Divisor()
            FilaPar("Coste medio", "Falta algún precio")
        }
        coste.costeMedio?.takeIf { comparable && total > 0 }?.let {
            Divisor()
            FilaPar("Coste medio", privado(formatearPrecio(it)))
        }
        if (unidadesEnEarn > 0) {
            Divisor()
            FilaPar("En Earn", privado("${formatearCantidad(unidadesEnEarn)} ${cripto.simbolo}", ""))
        }
        if (coste.hayVentas) {
            Divisor()
            if (coste.ventasCompletas) FilaPar("Ya cobrado", privado(eurosConSigno(coste.gananciaRealizada)), colorValor = colorCambio(coste.gananciaRealizada))
            else FilaPar("Ya cobrado", "Falta algún precio")
        }
    }
}

/**
 * Unidades, valor, coste medio y ganancia latente (la de lo que aún tienes) y, si vendiste,
 * la ganancia realizada. Las comisiones cuentan como coste.
 */
@Composable
internal fun PanelPosicion(
    cripto: Criptomoneda,
    moneda: MonedaMercado?,
    coste: com.josemanuel.monera.data.CostePosicion,
    unidadesDisponibles: Double,
    unidadesEnEarn: Double
) {
    val ocultos = LocalImportesOcultos.current
    val precio = moneda?.precioActual
    Panel {
        val total = MotorFinanciero.suma(unidadesDisponibles, unidadesEnEarn)
        FilaPar("Unidades", privado("${formatearCantidad(total)} ${cripto.simbolo}", ""))
        if (unidadesEnEarn > 0) {
            Divisor()
            FilaPar("Disponibles", privado("${formatearCantidad(unidadesDisponibles)} ${cripto.simbolo}", ""))
            Divisor()
            FilaPar("En Earn", privado("${formatearCantidad(unidadesEnEarn)} ${cripto.simbolo}", ""))
        }
        if (precio != null) {
            Divisor()
            FilaPar("Valor actual", privado(formatearEuros(MotorFinanciero.producto(total, precio))))
        }
        val comparable = coste.unidades == total && coste.baseConocida
        if (!comparable && total > 0) {
            Divisor()
            FilaPar("Coste medio", "Falta algún precio de compra")
        }
        coste.costeMedio?.takeIf { comparable }?.let {
            Divisor()
            FilaPar("Coste medio", privado(formatearPrecio(it)))
        }
        val latente = precio?.takeIf { comparable }?.let { coste.gananciaLatente(it) }
        if (latente != null) {
            val pct = MotorFinanciero.porcentaje(latente, coste.coste)
            Divisor()
            FilaPar(
                "Ganancia latente",
                if (ocultos) pct?.let { porcentajeConSigno(it) } ?: OCULTO
                else eurosConSigno(latente) + (pct?.let { " (${porcentajeConSigno(it)})" } ?: ""),
                colorValor = colorCambio(latente)
            )
        }
        if (coste.hayVentas && !coste.ventasCompletas) {
            Divisor()
            FilaPar("Ganancia realizada", "Falta algún precio de compra")
        } else if (coste.hayVentas) {
            Divisor()
            FilaPar(
                "Ganancia realizada",
                privado(eurosConSigno(coste.gananciaRealizada)),
                colorValor = colorCambio(coste.gananciaRealizada)
            )
        }
    }
}

/** Las estadísticas de mercado que haya de una cripto, con su nombre. */
internal fun estadisticasMercado(moneda: MonedaMercado, cripto: Criptomoneda): List<Pair<String, String>> = listOfNotNull(
    moneda.ranking?.let { "Ranking por capitalización" to "#$it" },
    moneda.capitalizacion?.let { "Capitalización" to formatearCifraGrande(it) },
    moneda.volumen24h?.let { "Volumen 24 h" to formatearCifraGrande(it) },
    moneda.maximo24h?.let { "Máximo 24 h" to formatearPrecio(it) },
    moneda.minimo24h?.let { "Mínimo 24 h" to formatearPrecio(it) },
    moneda.maximoHistorico?.let { "Máximo histórico" to formatearPrecio(it) },
    moneda.suministroCirculante?.let {
        "Suministro circulante" to "${formatearCifraGrande(it, conEuro = false)} ${cripto.simbolo}"
    }
)

/** Barra del rango de 24 h con un punto en el precio actual. */
@Composable
internal fun RangoDia(minimo: Double, maximo: Double, actual: Double) {
    val fraccion = ((actual - minimo) / (maximo - minimo)).coerceIn(0.0, 1.0).toFloat()
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text("Rango 24 h", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .height(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(colorCarril())
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraccion.coerceAtLeast(0.02f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(paleta.puesto)
            )
            Box(
                modifier = Modifier
                    .offset(x = (maxWidth - 12.dp) * fraccion)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(paleta.tinta)
            )
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(formatearPrecio(minimo), style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatearPrecio(maximo), style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Abrevia cifras grandes: 1,23 bill. € / 4,56 mil M € / 7,89 M €. */
fun formatearCifraGrande(valor: Double, conEuro: Boolean = true): String {
    val texto = when {
        valor >= 1e12 -> formatearNumero(valor / 1e12, 2) + " bill."
        valor >= 1e9 -> formatearNumero(valor / 1e9, 2) + " mil M"
        valor >= 1e6 -> formatearNumero(valor / 1e6, 2) + " M"
        else -> formatearNumero(valor, 0)
    }
    return if (conEuro) "$texto €" else texto
}
