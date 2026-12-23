package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.DIA_MS
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.amigos.Amigo
import com.josemanuel.monera.data.amigos.ResumenSemanal
import com.josemanuel.monera.data.amigos.semanaDe
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.AvatarDe
import com.josemanuel.monera.ui.components.BarraDivergente
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CifraRodante
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.Escalon
import com.josemanuel.monera.ui.components.Escalones
import com.josemanuel.monera.ui.components.Etiqueta
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.FraseQueAparece
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.LocalMarco
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.Marco
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.MosaicoIcono
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TextoCambio
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.escritorio.MARGEN
import com.josemanuel.monera.ui.escritorio.TituloPagina
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.viewmodel.EstadoHistorico
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Resumen semanal: cómo ha ido la semana (patrimonio al empezar y al terminar, lo aportado aparte del
 * resultado), el resultado de cada activo, las operaciones de la semana, el texto de la IA, los amigos
 * y la pregunta. Las cifras se calculan en vivo; el texto es el que se guardó esa semana.
 */
@Composable
fun ResumenScreen(
    guardados: List<ResumenSemanal>,
    amigos: List<Amigo>,
    generar: suspend () -> ResumenSemanal?,
    onVerNovedades: () -> Unit,
    /** null en el móvil: es una sección de la barra inferior. */
    onVolver: (() -> Unit)? = null,
    operaciones: List<OperacionEntity> = emptyList(),
    stakings: List<Staking> = emptyList(),
    preciosEarn: PreciosEarn = PreciosEarn(),
    monedas: List<MonedaMercado> = emptyList(),
    actualizado: Long = ahoraMs(),
    historicos: Map<String, EstadoHistorico> = emptyMap(),
    onCargarHistoricos: suspend (ids: Collection<String>, dias: Int) -> Unit = { _, _ -> },
    /** Si la cuenta ha activado la redacción con IA en Ajustes. */
    iaActivada: Boolean = false,
    /** Si este móvil tiene en Ajustes la opción de redactar con IA (el iPhone aún no). */
    iaEnAjustes: Boolean = true,
    /** Precios ya fijados al empezar la semana en curso, y dónde guardar los que se fijen ahora. */
    preciosLunes: Map<String, Double> = emptyMap(),
    onPreciosLunes: (Map<String, Double>) -> Unit = {},
    onHistorial: (() -> Unit)? = null,
    onOperacionClick: ((String) -> Unit)? = null
) {
    // Todo el estado depende de la lista guardada, que es de una cuenta: si cambia la sesión, se empieza de cero
    var lista by remember(guardados) { mutableStateOf(guardados) }
    var indice by remember(guardados) { mutableIntStateOf(guardados.lastIndex) }
    var cargando by remember(guardados) { mutableStateOf(true) }
    // Los precios con hora de los últimos 7 días: fijan el valor al empezar la semana en curso
    val idsSemana = remember(operaciones, stakings) { idsNecesarios(operaciones, stakings) }
    // Se marca al terminar la carga de esta apertura: mirar solo el estado de los históricos daba por cargado
    // uno que había fallado antes justo cuando se volvía a pedir
    var semanaCargada by remember(idsSemana) { mutableStateOf(idsSemana.isEmpty()) }
    LaunchedEffect(idsSemana) {
        if (idsSemana.isNotEmpty()) {
            try {
                onCargarHistoricos(idsSemana, PeriodoGrafica.SEMANA.dias)
            } finally {
                semanaCargada = true
            }
        }
    }
    LaunchedEffect(guardados) {
        // El texto de la semana se escribe con esos precios ya cargados (o tras unos segundos sin ellos),
        // para que diga lo mismo que la tarjeta
        withTimeoutOrNull(10_000L) { snapshotFlow { semanaCargada }.first { it } }
        val actual = runCatching { generar() }.getOrNull()
        if (actual != null) {
            lista = (lista.filter { it.semana != actual.semana } + actual).sortedBy { it.semana }
            indice = lista.lastIndex
        }
        cargando = false
    }
    val resumen = lista.getOrNull(indice)
    val enPagina = LocalMarco.current == Marco.PAGINA
    val margen = if (enPagina) MARGEN else margenPantalla()

    Column(modifier = Modifier.fillMaxSize()) {
        if (enPagina) TituloPagina("Resumen semanal") else CabeceraPantalla(titulo = "Tu semana", onVolver = onVolver, grande = onVolver == null)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = margen, end = margen, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (resumen == null) {
                Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                    if (cargando) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MonedaCargando(tamano = 72.dp)
                        Text("Contando tu semana…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else Text("No se ha podido preparar el resumen.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {

            // Navegación entre semanas guardadas
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.widthIn(max = if (enPagina) 320.dp else Dp.Unspecified).fillMaxWidth()) {
                BotonSemana(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Semana anterior", indice > 0) { indice-- }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(resumen.etiqueta, style = if (enPagina) EstilosMonera.nombre else EstilosMonera.tituloBloque)
                    if (enPagina) Etiqueta(
                        if (resumen.porIA) "Escrito por IA" else "Resumen automático",
                        fondo = MaterialTheme.colorScheme.primaryContainer,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                BotonSemana(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Semana siguiente", indice < lista.lastIndex) { indice++ }
            }

            // Cifras de la semana, calculadas con los precios de entonces
            val desde = inicioSemana(resumen.semana)
            val hasta = minOf(desde + 7 * DIA_MS, actualizado)
            val ids = remember(operaciones, stakings) { idsNecesarios(operaciones, stakings) }
            val periodoPrecios = periodoQueCubre(desde, actualizado)
            LaunchedEffect(desde, ids, actualizado / 60_000L, LocalRecarga.current.revision) {
                if (periodoPrecios.necesitaHistorico && ids.isNotEmpty()) onCargarHistoricos(ids, periodoPrecios.dias)
            }
            val esEstaSemana = resumen.semana == semanaDe(actualizado)
            val fijos = if (esEstaSemana) preciosLunes else emptyMap()
            val semana = remember(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, desde, hasta, fijos) {
                calcularSemanaCartera(operaciones, stakings, preciosEarn, monedas, actualizado, historicos, desde, hasta, fijos)
            }
            LaunchedEffect(semana.preciosInicio) {
                if (esEstaSemana && semana.preciosInicio.isNotEmpty()) onPreciosLunes(semana.preciosInicio)
            }
            val cifras: @Composable () -> Unit = {
                if (enPagina) TarjetaSemana(semana, enCurso = hasta >= actualizado)
                else BloqueSemana(semana, enCurso = hasta >= actualizado)
                AvisoHistorico(ids, periodoPrecios, historicos)
            }

            val origen = when {
                resumen.porIA -> "Escrito por IA, sin importes ni nombres. Puede equivocarse."
                iaActivada -> "Escrito en tu dispositivo: la IA no estaba disponible."
                else -> "Escrito en tu dispositivo" + if (iaEnAjustes) " · IA en Ajustes" else ""
            }
            val texto: @Composable () -> Unit = {
                if (!enPagina) Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                    FraseQueAparece(resumen.tuSemana, EstilosMonera.nombre.copy(fontSize = 21.sp, lineHeight = 28.sp))
                    Text(origen, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                } else Panel {
                    Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tu semana", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.primary)
                        Text(resumen.tuSemana, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            val movimientos: @Composable () -> Unit = {
                if (semana.porActivo.isNotEmpty() && !enPagina) {
                    TituloBloque("Quién ha movido tu semana", arriba = 6.dp)
                    val maximo = semana.porActivo.maxOf { it.resultado }.coerceAtLeast(0.0)
                    val minimo = semana.porActivo.minOf { it.resultado }.coerceAtMost(0.0)
                    Panel {
                        semana.porActivo.forEachIndexed { i, r ->
                            if (i > 0) Divisor()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp).semantics(mergeDescendants = true) {}
                            ) {
                                if (r.cripto != null) LogoActivo(r.cripto, 32.dp) else MosaicoIcono(IconosMonera.Brote, modifier = Modifier.size(32.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(r.nombre, style = EstilosMonera.nombre.copy(fontSize = 14.5.sp, lineHeight = 18.sp), maxLines = 1)
                                    BarraDivergente(r.resultado, minimo, maximo, espera = i * 90)
                                }
                                Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = 84.dp)) {
                                    Text(privado(eurosConSigno(r.resultado)), style = EstilosMonera.valorPar, maxLines = 1)
                                    r.rentabilidad?.let { Text(porcentajeConSigno(it), style = EstilosMonera.sub, color = colorCambio(it), maxLines = 1) }
                                }
                            }
                        }
                    }
                } else if (semana.porActivo.isNotEmpty()) {
                    TituloBloque("Resultado por activo", arriba = 6.dp)
                    Panel {
                        semana.porActivo.forEachIndexed { i, r ->
                            if (i > 0) Divisor()
                            FilaPar(
                                etiqueta = r.nombre,
                                valor = privado(eurosConSigno(r.resultado)) + (r.rentabilidad?.let { " · ${porcentajeConSigno(it)}" } ?: ""),
                                colorValor = colorCambio(r.resultado),
                                inicio = {
                                    if (r.cripto != null) LogoActivo(r.cripto, 28.dp)
                                    else MosaicoIcono(IconosMonera.Brote, modifier = Modifier.size(28.dp))
                                }
                            )
                        }
                    }
                }

                val deLaSemana = operaciones.filter { it.fecha in desde until hasta }.sortedByDescending { it.fecha }
                // Sin operaciones, en el móvil no se ocupa sitio en decirlo
                if (enPagina || deLaSemana.isNotEmpty()) TituloBloque(
                    if (enPagina) "Operaciones de la semana" else "Lo que hiciste",
                    arriba = 6.dp,
                    accion = onHistorial?.let { { EnlaceAccion("Historial", it) } }
                )
                if (deLaSemana.isEmpty()) {
                    if (enPagina) Text("Esta semana no registraste operaciones.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 3.dp))
                } else {
                    Panel {
                        deLaSemana.forEachIndexed { i, op ->
                            if (i > 0) Divisor()
                            TarjetaOperacion(op, onClick = { onOperacionClick?.invoke(op.id) })
                        }
                    }
                }
            }

            val cierre: @Composable () -> Unit = {
                if (resumen.amigos.isNotEmpty()) {
                    TituloBloque("Tus amigos", arriba = 6.dp, accion = if (enPagina) null else { { EnlaceAccion("Novedades", onVerNovedades) } })
                    Panel {
                        Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            resumen.amigos.forEach { linea ->
                                val amigo = amigos.find { it.uid == linea.uid }
                                Row(verticalAlignment = Alignment.Top) {
                                    if (amigo != null) AvatarDe(amigo.perfil, amigo.foto, 28.dp)
                                    else Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp).padding(4.dp))
                                    Text(linea.texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
                                }
                            }
                        }
                    }
                }

                if (!enPagina) TarjetaDestacada(invertido = true) {
                    Text(resumen.pregunta, style = EstilosMonera.titulo)
                }
                else Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(21.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(16.dp)
                ) {
                    Text("Una pregunta para ti", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(resumen.pregunta, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }

                if (enPagina) BotonPrincipal(
                    texto = "Ver novedades de amigos",
                    onClick = onVerNovedades,
                    icono = IconosMonera.Usuarios,
                    secundario = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (enPagina) Text(
                    origen,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val separados = Arrangement.spacedBy(12.dp)
            if (enPagina) {
                // En ordenador: a la izquierda las cifras de la semana; a la derecha, lo que se cuenta de ella
                Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                    Column(Modifier.weight(1.25f), verticalArrangement = separados) { cifras(); movimientos() }
                    Column(Modifier.weight(1f), verticalArrangement = separados) { texto(); cierre() }
                }
            } else {
                cifras(); texto(); movimientos(); cierre()
            }
            }
        }
    }
}

@Composable
private fun BotonSemana(icono: androidx.compose.ui.graphics.vector.ImageVector, descripcion: String, activo: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = activo,
        // 48 dp, el tamaño táctil mínimo: con menos, IconButton lo agranda igual y el círculo se sale del margen
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (activo) colorPanel() else colorCarril())
    ) {
        Icon(icono, contentDescription = descripcion)
    }
}

/**
 * La semana en móvil: lo ganado en grande y el camino del lunes a hoy escalón a escalón,
 * para que lo que se aportó no parezca ganancia.
 */
@Composable
private fun BloqueSemana(semana: SemanaCartera, enCurso: Boolean) {
    val d = semana.desglose
    TarjetaDestacada {
        when {
            semana.estado == EstadoGrafica.CARGANDO -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { MonedaCargando(tamano = 64.dp) }
            d == null -> Text(
                if (semana.estado == EstadoGrafica.PARCIAL) semana.limitacion ?: "Faltan los precios de esa semana"
                else "Sin datos de esa semana",
                style = EstilosMonera.tituloBloque,
                modifier = Modifier.padding(vertical = 12.dp)
            )
            else -> {
                val perdida = d.resultado < 0
                val aporta = abs(d.aportacion) >= 0.005
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (perdida) "Perdiste" else "Ganaste", style = EstilosMonera.antetitulo, modifier = Modifier.weight(1f))
                    d.rentabilidad?.let { TextoCambio(euros = null, porcentaje = it) }
                }
                CifraRodante(privado(formatearEuros(abs(d.resultado))), Modifier.padding(top = 2.dp, bottom = 18.dp))
                val trasAportar = d.inicial + d.aportacion
                Escalones(
                    listOfNotNull(
                        Escalon(0.0, d.inicial, paleta.puesto, "Lunes", privado(formatearEurosRedondo(d.inicial))),
                        if (aporta) Escalon(d.inicial, trasAportar, if (d.aportacion > 0) paleta.puesto else null, if (d.aportacion > 0) "Pusiste" else "Sacaste", privado(formatearEurosRedondo(abs(d.aportacion)))) else null,
                        Escalon(trasAportar, d.final, if (perdida) null else paleta.ganado, if (perdida) "Perdiste" else "Ganaste", privado(formatearEurosRedondo(abs(d.resultado)))),
                        Escalon(0.0, d.final, paleta.tinta, if (enCurso) "Ahora" else "Domingo", privado(formatearEurosRedondo(d.final)))
                    )
                )
            }
        }
    }
}

/** Bajo un escalón basta con los euros enteros; el detalle está en la Cartera. */
private fun formatearEurosRedondo(importe: Double): String = formatearNumero(importe, if (abs(importe) < 10) 2 else 0) + " €"

/**
 * Tarjeta de la semana: variación del patrimonio, resultado y rentabilidad,
 * una barra que separa lo aportado del resultado y el patrimonio al empezar y al terminar.
 */
@Composable
private fun TarjetaSemana(semana: SemanaCartera, enCurso: Boolean) {
    val ocultos = LocalImportesOcultos.current
    TarjetaDestacada {
        Text(if (enCurso) "Esta semana" else "Aquella semana", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.primary)
        val d = semana.desglose
        when {
            semana.estado == EstadoGrafica.CARGANDO -> Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
            }
            d == null -> Text(
                if (semana.estado == EstadoGrafica.PARCIAL) semana.limitacion ?: "Los precios de esa semana no están disponibles ahora."
                else "Aún no hay datos de tu cartera para esa semana.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
            else -> {
                Text(privado(eurosConSigno(d.variacion)), style = EstilosMonera.cifra, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Variación del patrimonio", style = EstilosMonera.sub)
                    if (d.inicial > 0) TextoCambio(euros = null, porcentaje = d.variacion / d.inicial * 100)
                }

                Spacer(modifier = Modifier.height(14.dp))
                BarraComposicion(aportacion = d.aportacion, resultado = d.resultado)
                if (d.rentabilidad != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Rentabilidad", style = EstilosMonera.sub)
                        TextoCambio(euros = null, porcentaje = d.rentabilidad, ocultarEuros = ocultos)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    DatoResumen("Al empezar", privado(formatearEuros(d.inicial)), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                    DatoResumen(if (enCurso) "Ahora" else "Al terminar", privado(formatearEuros(d.final)), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                }
            }
        }
    }
}

/** Barra con dos tramos: lo aportado (neto) y el resultado, cada uno con su tamaño y su color, y su leyenda. */
@Composable
private fun BarraComposicion(aportacion: Double, resultado: Double) {
    val a = abs(aportacion)
    val r = abs(resultado)
    val total = a + r
    val colorAportacion = MaterialTheme.colorScheme.primary
    val colorResultado = colorCambio(resultado)
    if (total > 0.005) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(colorCarril())
        ) {
            if (a > 0.005) Box(Modifier.weight((a / total).toFloat().coerceAtLeast(0.02f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(colorAportacion))
            if (r > 0.005) Box(Modifier.weight((r / total).toFloat().coerceAtLeast(0.02f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(colorResultado))
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Leyenda(colorAportacion, if (aportacion >= 0) "Aportaste ${privado(formatearEuros(a))}" else "Retiraste ${privado(formatearEuros(a))}")
        Leyenda(colorResultado, "Resultado ${privado(eurosConSigno(resultado))}")
    }
}

@Composable
private fun Leyenda(color: androidx.compose.ui.graphics.Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(6.dp))
        Text(texto, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
