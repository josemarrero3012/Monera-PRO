package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.GraficaLinea
import com.josemanuel.monera.ui.components.IconoTema
import com.josemanuel.monera.ui.components.PilaMonedas
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.ui.theme.TemaMonera
import com.josemanuel.monera.ui.theme.paleta
import kotlinx.coroutines.launch

private const val PROPORCION_MOVIL = 0.55f

/**
 * Personalización: los temas se ven de uno en uno en un móvil con la cartera de ejemplo, que se desliza o se cambia
 * con las flechas. Toda la pantalla se viste con el tema que se está mirando, en claro o en oscuro según la app.
 */
@Composable
fun ElegirTemaScreen(
    temaActual: TemaMonera,
    bienvenida: Boolean,
    onElegir: (TemaMonera) -> Unit,
    onVolver: () -> Unit
) {
    val temas = TemaMonera.entries
    val pager = rememberPagerState(initialPage = temas.indexOf(temaActual)) { temas.size }
    val scope = rememberCoroutineScope()
    val tema = temas[pager.currentPage]
    val oscura = paleta.oscura
    val irA: (Int) -> Unit = { destino -> scope.launch { pager.animateScrollToPage((destino + temas.size) % temas.size) } }

    MoneraTheme(darkTheme = oscura, tema = tema) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
                CabeceraPantalla(titulo = if (bienvenida) "Elige tu color" else "Tema", onVolver = if (bienvenida) null else onVolver, grande = bienvenida)

                BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp)) {
                    // El móvil ocupa el alto disponible, sin pasar de 3/4 del ancho ni de un tamaño razonable
                    val alto = minOf(maxHeight, maxWidth * 0.8f / PROPORCION_MOVIL, 620.dp)
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { pagina ->
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            MoneraTheme(darkTheme = oscura, tema = temas[pagina]) {
                                MovilDeMuestra(temas[pagina], Modifier.size(width = alto * PROPORCION_MOVIL, height = alto))
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp)
                ) {
                    Flecha(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Tema anterior") { irA(pager.currentPage - 1) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(paleta.campo)
                        ) {
                            IconoTema(tema, Modifier.size(38.dp))
                        }
                        Text(tema.nombre, style = EstilosMonera.tituloGrande.copy(fontSize = 30.sp), maxLines = 1, modifier = Modifier.padding(start = 12.dp))
                    }
                    Flecha(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Tema siguiente") { irA(pager.currentPage + 1) }
                }

                BotonPrincipal(
                    texto = if (tema == temaActual && !bienvenida) "Es tu tema" else "Usar ${tema.nombre}",
                    onClick = { onElegir(tema) },
                    icono = Icons.Default.Check,
                    modifier = Modifier.fillMaxWidth().padding(20.dp)
                )
            }
        }
    }
}

@Composable
private fun Flecha(icono: ImageVector, descripcion: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp).clip(CircleShape).background(colorPanel())) {
        Icon(icono, contentDescription = descripcion)
    }
}

private val DatosMuestra = listOf(2410.0, 2455.0, 2398.0, 2480.0, 2460.0, 2510.0, 2488.0, 2560.0, 2540.0, 2600.0, 2585.0, 2639.91)

/** Un móvil con la cartera de ejemplo pintada en el tema: los mismos bloques, monedas y barra que la app. */
@Composable
private fun MovilDeMuestra(tema: TemaMonera, modifier: Modifier) {
    val p = paleta
    val suave = p.tinta.copy(alpha = 0.7f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(34.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(6.dp, if (p.oscura) Color(0xFF3A332D) else Color(0xFF17130E), RoundedCornerShape(34.dp))
            .padding(6.dp)
            .clearAndSetSemantics { contentDescription = "Así se vería tu cartera con el tema ${tema.nombre}" }
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cartera", style = EstilosMonera.titulo.copy(fontSize = 21.sp, lineHeight = 24.sp), modifier = Modifier.padding(start = 3.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.campo).padding(top = 11.dp)) {
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Patrimonio total", fontSize = 9.sp, lineHeight = 12.sp, color = suave)
                        Text("2.639 €", style = EstilosMonera.cifra.copy(fontSize = 29.sp, lineHeight = 33.sp), color = p.tinta)
                        MiniOrigen("Pusiste", "2.110 €", p.puesto)
                        MiniOrigen("Ganaste", "529 €", p.ganado)
                    }
                    PilaMonedas(2110.0, 529.0, ancho = 56.dp, monedas = 5)
                }
                GraficaLinea(DatosMuestra, p.tinta, Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp).height(38.dp), grosorLinea = 2.dp)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.suelo).padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text("Earn", style = EstilosMonera.tituloBloque.copy(fontSize = 14.sp, lineHeight = 17.sp), color = p.tinta, modifier = Modifier.weight(1f))
                Text("973 €", style = EstilosMonera.tituloBloque.copy(fontSize = 14.sp, lineHeight = 17.sp), color = p.tinta)
            }
            MiniFila(Criptomoneda.BITCOIN, "1.208 €")
            MiniFila(Criptomoneda.ETHEREUM, "713 €")
            MiniFila(Criptomoneda.SOLANA, "718 €")
        }
        // La barra inferior, en pequeño
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp).fillMaxWidth().clip(CircleShape).background(colorPanel()).padding(4.dp)
        ) {
            Box(Modifier.size(width = 38.dp, height = 26.dp).clip(CircleShape).background(p.campo))
            Box(Modifier.size(7.dp).clip(CircleShape).background(suave))
            Box(Modifier.size(28.dp).clip(CircleShape).background(p.boton))
            Box(Modifier.size(7.dp).clip(CircleShape).background(suave))
            Box(Modifier.padding(end = 12.dp).size(7.dp).clip(CircleShape).background(suave))
        }
    }
}

@Composable
private fun MiniOrigen(verbo: String, importe: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(verbo, fontSize = 8.5.sp, lineHeight = 11.sp, color = paleta.tinta.copy(alpha = 0.7f), modifier = Modifier.padding(start = 4.dp).width(38.dp))
        Text(importe, style = EstilosMonera.valorPar.copy(fontSize = 9.5.sp, lineHeight = 11.sp), color = paleta.tinta)
    }
}

@Composable
private fun MiniFila(cripto: Criptomoneda, valor: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp)) {
        LogoCripto(cripto, tamano = 22.dp)
        Text(cripto.nombre, style = EstilosMonera.nombre.copy(fontSize = 11.sp, lineHeight = 14.sp), modifier = Modifier.weight(1f).padding(start = 8.dp))
        Text(valor, style = EstilosMonera.valorPar.copy(fontSize = 11.sp, lineHeight = 14.sp))
    }
}
