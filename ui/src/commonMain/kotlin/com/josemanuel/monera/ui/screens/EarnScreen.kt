package com.josemanuel.monera.ui.screens

import kotlin.math.roundToInt
import com.josemanuel.monera.data.color
import com.josemanuel.monera.ui.components.BotonPrincipal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.Posicion
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.valorEnStaking
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.posiciones
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.FilaActivo
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.LogoStaking
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.formatearDia
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera

/**
 * Earn: lo que tienes en staking con su valor en vivo, qué parte de tu patrimonio es, cómo se reparte,
 * las posiciones activas y retiradas, y por cripto lo que está disponible frente a lo que está en staking.
 * Lo que está en staking ya salió de la cartera (ajustes), así que nada se cuenta dos veces.
 */
@Composable
fun EarnScreen(
    stakings: List<Staking>,
    precios: PreciosEarn,
    onVolver: () -> Unit,
    onStakingClick: (Staking) -> Unit,
    onNuevoStaking: () -> Unit,
    onContacto: () -> Unit,
    /** La valoración única de la app (B3): lo disponible, lo que está en Earn y lo que falta por valorar. */
    valoracion: ValoracionCartera = ValoracionCartera(emptyList(), emptyList()),
    onCriptoClick: ((Criptomoneda) -> Unit)? = null
) {
    val activos = stakings.filter { it.activo }.sortedByDescending { precios.valor(it) ?: 0.0 }
    val retirados = stakings.filter { !it.activo }.sortedByDescending { it.fechaRetiro }
    val posicionesCartera = valoracion.posiciones
    val total = valoracion.valorEarn
    val parcial = !valoracion.earnCompleto
    val patrimonio = valoracion.total
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    val margen = margenPantalla()

    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Earn", onVolver = onVolver)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = margen, end = margen, bottom = 12.dp)
        ) {
            item(key = "hero") {
                TarjetaDestacada(invertido = true) {
                    Text(if (parcial) "Staking · valoración parcial" else "En staking ahora", style = EstilosMonera.antetitulo, color = MaterialTheme.colorScheme.secondary)
                    Text(text = privado(formatearEuros(total)), style = EstilosMonera.cifra, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                    Text(
                        text = listOfNotNull(
                            when (activos.size) {
                                0 -> "Ninguna posición activa"
                                1 -> "1 posición activa"
                                else -> "${activos.size} posiciones activas"
                            },
                            if (parcial) "Faltan precios" else if (patrimonio > 0 && total > 0) "${formatearPorcentajeCorto(total / patrimonio * 100)} de tu patrimonio" else null
                        ).joinToString(" · "),
                        style = EstilosMonera.sub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!parcial && total > 0) {
                        Spacer(modifier = Modifier.height(14.dp))
                        RepartoPatrimonio(total, patrimonio)
                    }
                }
            }

            item(key = "pestanas") {
                SelectorSegmentado(
                    opciones = listOf("Activas · ${activos.size}", "Retiradas · ${retirados.size}"),
                    seleccion = pestana,
                    onSeleccion = { pestana = it },
                    modifier = Modifier.padding(top = 14.dp, bottom = 10.dp)
                )
            }

            val lista = if (pestana == 0) activos else retirados
            item(key = "lista_$pestana") {
                if (lista.isEmpty()) {
                    Text(
                        text = if (pestana == 0) "Registra lo que tienes en staking con «Nuevo staking»: SOL, HBAR, TAO en una subnet…"
                        else "Aún no has retirado ningún staking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                } else {
                    Panel {
                        lista.forEachIndexed { i, staking ->
                            if (i > 0) Divisor()
                            FilaActivo(
                                logo = { LogoStaking(staking = staking, tamano = 36.dp) },
                                titulo = staking.nombre,
                                subtitulo = if (staking.activo) {
                                    listOfNotNull(
                                        if (staking.tipo == TipoStaking.SUBNET) "Subnet ${staking.netuid}" else staking.plataforma ?: "Staking",
                                        "desde ${formatearDia(staking.fechaInicio)}"
                                    ).joinToString(" · ")
                                } else "Retirado el ${formatearDia(staking.fechaRetiro ?: 0L)}",
                                valor = if (staking.activo) precios.valor(staking)?.let { privado(formatearEuros(it)) } ?: "—" else "—",
                                detalle = privado("${formatearUnidades(staking.cantidad)} ${staking.simbolo}", ""),
                                onClick = { onStakingClick(staking) },
                                // Sin relleno lateral, para que los importes acaben donde los de «Por cripto»
                                rellenoLateral = 0.dp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Por cripto: disponible en la cartera, en staking y el total, sin contar nada dos veces
            val grupos = agruparPorCripto(activos, precios, posicionesCartera)
            if (pestana == 0 && grupos.isNotEmpty()) {
                item(key = "por_cripto") {
                    Column {
                        TituloBloque("Por cripto")
                        if (activos.size > 1 && total > 0) {
                            BarraDistribucion(activos, precios, total)
                            Spacer(Modifier.height(12.dp))
                        }
                        Panel {
                            grupos.forEachIndexed { i, grupo ->
                                if (i > 0) Divisor()
                                GrupoCripto(grupo, onCriptoClick)
                            }
                        }
                    }
                }
            }

            item(key = "contacto") {
                Surface(
                    onClick = onContacto,
                    shape = RoundedCornerShape(Medidas.radioPanel),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(IconosMonera.Mensaje, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = buildAnnotatedString {
                                append("¿Tu staking no encaja? ")
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                                    append("Pídeme que lo añada")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        PieAcciones {
            BotonPrincipal(texto = "Nuevo staking", onClick = onNuevoStaking, modifier = Modifier.weight(1f))
        }
    }
}

private fun formatearPorcentajeCorto(valor: Double): String =
    formatearNumero(valor, if (valor < 10) 1 else 0) + " %"

@Composable
private fun RepartoPatrimonio(earn: Double, patrimonio: Double) {
    if (patrimonio <= 0) return
    val proporcion = (earn / patrimonio).toFloat().coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(colorCarril())) {
        Box(Modifier.fillMaxWidth(proporcion).fillMaxHeight().background(MaterialTheme.colorScheme.secondary))
    }
    Row(Modifier.fillMaxWidth().padding(top = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Earn", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.secondary)
        Text("Disponible · ${privado(formatearEuros(patrimonio - earn))}", style = EstilosMonera.sub)
    }
}

/** Barra con el peso de cada staking activo en el total, en el color de su cripto. */
@Composable
private fun BarraDistribucion(activos: List<Staking>, precios: PreciosEarn, total: Double) {
    val partes = activos.mapNotNull { s -> precios.valor(s)?.takeIf { it > 0 }?.let { s to it } }
    if (partes.isEmpty()) return
    val colorSubnet = MaterialTheme.colorScheme.secondary
    fun color(s: Staking): Color = s.criptomoneda?.color ?: colorSubnet
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(colorCarril())
        ) {
            partes.forEach { (s, valor) ->
                Box(
                    modifier = Modifier
                        .weight((valor / total).toFloat().coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(color(s))
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            partes.take(3).forEach { (s, valor) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(color(s), CircleShape))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "${s.simbolo} ${(valor / total * 100).roundToInt()} %",
                        style = EstilosMonera.sub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Una cripto de la cartera con lo que tienes disponible y lo que tienes en staking (las subnets cuentan con TAO). */
private data class GrupoEarn(val cripto: Criptomoneda, val disponible: Double, val enStaking: Double) {
    val total: Double get() = disponible + enStaking
}

private fun agruparPorCripto(activos: List<Staking>, precios: PreciosEarn, posiciones: List<Posicion>): List<GrupoEarn> =
    activos.groupBy { it.criptoCartera }
        .mapNotNull { (cripto, lista) ->
            cripto ?: return@mapNotNull null
            GrupoEarn(
                cripto = cripto,
                disponible = posiciones.find { it.cripto == cripto }?.valor ?: 0.0,
                enStaking = valorEnStaking(lista, precios)
            )
        }
        .sortedByDescending { it.total }

@Composable
private fun GrupoCripto(grupo: GrupoEarn, onCriptoClick: ((Criptomoneda) -> Unit)?) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        FilaPar(
            etiqueta = grupo.cripto.nombre,
            valor = privado(formatearEuros(grupo.total)),
            inicio = { LogoActivo(grupo.cripto, 28.dp) },
            onClick = onCriptoClick?.let { { it(grupo.cripto) } }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            MiniDato("Disponible", privado(formatearEuros(grupo.disponible)), Modifier.weight(1f))
            MiniDato(if (grupo.cripto == Criptomoneda.BITTENSOR) "En staking y subnets" else "En staking", privado(formatearEuros(grupo.enStaking)), Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniDato(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colorCarril())
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(titulo, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(valor, style = EstilosMonera.valorPar, maxLines = 1)
    }
}

/** Botón naranja ancho fijado abajo, sobre un degradado del fondo, como los botones flotantes de Inicio. */
@Composable
fun BotonInferior(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    conMas: Boolean = false,
    activo: Boolean = true,
    /** true para ponerlo dentro de un formulario, sin degradado ni márgenes propios. */
    enLinea: Boolean = false
) {
    val fondo = MaterialTheme.colorScheme.background
    Box(
        modifier = if (enLinea) modifier.fillMaxWidth() else modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(fondo.copy(alpha = 0f), fondo, fondo)))
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp)
    ) {
        // Botón principal del rediseño: píldora de 54 dp, con el «+» a la derecha si lo lleva
        BotonPrincipal(
            texto = texto,
            onClick = onClick,
            icono = if (conMas) Icons.Default.Add else null,
            activo = activo,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
