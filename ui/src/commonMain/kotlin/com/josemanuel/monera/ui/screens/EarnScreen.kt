package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.Posicion
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.color
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.valorEnStaking
import com.josemanuel.monera.data.posiciones
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CifraRodante
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.FilaActivo
import com.josemanuel.monera.ui.components.FilaPar
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.LogoStaking
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.VacioConMoneda
import com.josemanuel.monera.ui.components.colorCarril
import com.josemanuel.monera.ui.components.formatearDia
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.parteAnimada
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.paleta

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
        CabeceraPantalla(titulo = "Staking", onVolver = onVolver)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = margen, end = margen, bottom = 12.dp)
        ) {
            item(key = "hero") {
                TarjetaDestacada(invertido = true) {
                    Text(if (parcial) "En staking · faltan precios" else "En staking", style = EstilosMonera.antetitulo)
                    CifraRodante(if (parcial && total <= 0) "—" else privado(formatearEuros(total)), Modifier.padding(top = 2.dp))
                    if (!parcial && total > 0 && patrimonio > 0) RepartoEnBloques(total, patrimonio)
                }
            }

            // Con todo activo no hay nada entre lo que elegir
            if (retirados.isNotEmpty()) item(key = "pestanas") {
                SelectorSegmentado(
                    opciones = listOf("Activos · ${activos.size}", "Retirados · ${retirados.size}"),
                    seleccion = pestana,
                    onSeleccion = { pestana = it },
                    modifier = Modifier.padding(top = 14.dp, bottom = 10.dp)
                )
            }

            val lista = if (pestana == 0) activos else retirados
            item(key = "lista_$pestana") {
                if (lista.isEmpty()) {
                    VacioConMoneda(textoSinStaking(pestana == 0))
                } else {
                    Panel(Modifier.padding(top = if (retirados.isEmpty()) 14.dp else 0.dp)) {
                        lista.forEachIndexed { i, staking ->
                            if (i > 0) Divisor()
                            FilaActivo(
                                logo = { LogoStaking(staking = staking, tamano = 36.dp) },
                                titulo = staking.nombre,
                                subtitulo = if (staking.activo) {
                                    listOfNotNull(
                                        if (staking.tipo == TipoStaking.SUBNET) "Subnet ${staking.netuid}" else staking.plataforma ?: "Staking",
                                        formatearDia(staking.fechaInicio)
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

            // De lo que también tienes en la cartera, cuánto está en staking
            val grupos = agruparPorCripto(activos, precios, posicionesCartera).filter { it.disponible > 0 }
            if (pestana == 0 && grupos.isNotEmpty()) {
                item(key = "por_cripto") {
                    Column {
                        TituloBloque("Disponible y en staking")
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
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                    EnlaceAccion("¿Falta tu staking? Pídelo", onContacto)
                }
            }
        }

        PieAcciones {
            BotonPrincipal(texto = "Nuevo staking", onClick = onNuevoStaking, modifier = Modifier.weight(1f))
        }
    }
}

/** Lo que se lee cuando no hay ningún staking que enseñar, en el móvil y en el ordenador. */
internal fun textoSinStaking(activos: Boolean): String =
    if (activos) "Registra lo que tienes en staking y se sumará a tu cartera." else "No has retirado ningún staking."

internal fun formatearPorcentajeCorto(valor: Double): String =
    formatearNumero(valor, if (valor < 10) 1 else 0) + " %"

@Composable
internal fun RepartoPatrimonio(earn: Double, patrimonio: Double) {
    if (patrimonio <= 0) return
    val proporcion = (earn / patrimonio).toFloat().coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(colorCarril())) {
        Box(Modifier.fillMaxWidth(proporcion).fillMaxHeight().background(paleta.puesto))
    }
    FlowRow(Modifier.fillMaxWidth().padding(top = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("En staking · ${formatearPorcentajeCorto(proporcion * 100.0)}", style = EstilosMonera.sub)
        Text("Disponible · ${privado(formatearEuros(patrimonio - earn))}", style = EstilosMonera.sub)
    }
}

/** El patrimonio partido en dos bloques a escala: lo que está libre en la cartera y lo que trabaja en Earn, que cae en su hueco. */
@Composable
private fun RepartoEnBloques(earn: Double, patrimonio: Double) {
    val parte = (earn / patrimonio).toFloat().coerceIn(0f, 1f)
    val abre = parteAnimada(parte, espera = 200)
    val p = paleta
    val papel = if (p.oscura) p.tinta.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.62f)
    Column(Modifier.padding(top = 14.dp)) {
        Canvas(Modifier.fillMaxWidth().height(58.dp)) {
            val r = CornerRadius(16.dp.toPx())
            val hueco = 4.dp.toPx()
            val anchoEarn = (size.width * abre()).coerceAtLeast(size.height * 0.35f)
            val libre = size.width - anchoEarn - hueco
            if (libre > 0) drawRoundRect(papel, size = Size(libre, size.height), cornerRadius = r)
            drawRoundRect(p.tinta, Offset(size.width - anchoEarn, 0f), Size(anchoEarn, size.height), r)
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Disponible · ${privado(formatearEuros(patrimonio - earn))}", style = EstilosMonera.sub)
            Text("En staking · ${formatearPorcentajeCorto(earn / patrimonio * 100)}", style = EstilosMonera.sub.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

/** Una cripto de la cartera con lo que tienes disponible y lo que tienes en staking (las subnets cuentan con TAO). */
internal data class GrupoEarn(val cripto: Criptomoneda, val disponible: Double, val enStaking: Double) {
    val total: Double get() = disponible + enStaking
}

/** Sin las criptos con algún staking sin precio: su reparto no se sabe, y un precio ausente no es cero. */
internal fun agruparPorCripto(activos: List<Staking>, precios: PreciosEarn, posiciones: List<Posicion>): List<GrupoEarn> =
    activos.groupBy { it.criptoCartera }
        .mapNotNull { (cripto, lista) ->
            if (cripto == null || lista.any { precios.valor(it) == null }) return@mapNotNull null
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
        val parte = if (grupo.total > 0) (grupo.enStaking / grupo.total).toFloat() else 0f
        val crece = parteAnimada(parte)
        val color = paleta.puesto
        val carril = colorCarril()
        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(carril, cornerRadius = r)
            drawRoundRect(color, size = Size((size.width * crece()).coerceAtLeast(size.height), size.height), cornerRadius = r)
        }
        Text(
            "${formatearPorcentajeCorto(parte * 100.0)} en staking",
            style = EstilosMonera.sub,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
        )
    }
}

/** Botón ancho fijado abajo, sobre un degradado del fondo, como los botones flotantes de Inicio. */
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
