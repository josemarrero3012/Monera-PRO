package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.GraficaLinea
import com.josemanuel.monera.ui.theme.Outfit
import com.josemanuel.monera.ui.theme.TemaMonera
import com.josemanuel.monera.ui.theme.fondoAurora
import kotlinx.coroutines.launch

private val TextoTema = Color(0xFF16161A)
private val TextoSuave = Color(0xFF5A5A62)
private val Marco = Color(0xFF1C1C20)

/**
 * Personalización: los temas se ven de uno en uno. Arriba, la tarjeta del tema con flechas a los lados
 * (también se puede deslizar); debajo, un móvil que simula la cartera con datos de ejemplo en ese tema.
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
    val irA: (Int) -> Unit = { destino -> scope.launch { pager.animateScrollToPage((destino + temas.size) % temas.size) } }

    Column(modifier = Modifier.fillMaxSize().background(tema.fondo).safeDrawingPadding()) {
        if (bienvenida) {
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Elige tu tema", style = MaterialTheme.typography.headlineMedium, color = TextoTema)
                Text(
                    "Desliza para verlos todos. Puedes cambiarlo cuando quieras en Ajustes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoSuave
                )
            }
        } else {
            BarraSuperior(titulo = "Tema", onVolver = onVolver)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Flecha(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Tema anterior") { irA(pager.currentPage - 1) }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { pagina ->
                val t = temas[pagina]
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    TarjetaTema(t)
                    Spacer(Modifier.height(8.dp))
                    Text(t.nombre, style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp), color = TextoTema)
                    Text(
                        "${t.descripcion.replaceFirstChar { it.uppercase() }} · ${pagina + 1} de ${temas.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSuave
                    )
                }
            }
            Flecha(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Tema siguiente") { irA(pager.currentPage + 1) }
        }

        BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp)) {
            // El móvil ocupa el alto disponible, sin pasar de 2/3 del ancho ni de un tamaño razonable
            val alto = minOf(maxHeight, maxWidth * 0.68f / PROPORCION_MOVIL, 540.dp)
            MovilDeMuestra(tema, Modifier.size(width = alto * PROPORCION_MOVIL, height = alto))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        ) {
            temas.forEachIndexed { i, _ ->
                Box(
                    Modifier.size(6.dp).clip(CircleShape)
                        .background(if (i == pager.currentPage) tema.principal.profundo else Color(0xFFDAD6D0))
                )
            }
        }

        Button(
            onClick = { onElegir(tema) },
            colors = ButtonDefaults.buttonColors(containerColor = tema.principal.profundo, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().padding(20.dp).height(54.dp)
        ) {
            Text(
                text = if (tema == temaActual && !bienvenida) "Tema actual: «${tema.nombre}»" else "Usar «${tema.nombre}»",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun Flecha(icono: androidx.compose.ui.graphics.vector.ImageVector, descripcion: String, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        border = BorderStroke(1.dp, Color(0xFFE4E1DC)),
        modifier = Modifier.size(44.dp)
    ) {
        Icon(icono, contentDescription = descripcion, tint = TextoTema)
    }
}

/** La tarjeta pequeña del tema: su degradado, una cifra y los colores del botón y de Earn. */
@Composable
private fun TarjetaTema(tema: TemaMonera) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .size(width = 170.dp, height = 84.dp)
            .fondoAurora(tema, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics { contentDescription = "Vista previa del tema ${tema.nombre}" }
    ) {
        Text("2.639 €", style = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.ExtraLight, fontSize = 22.sp), color = TextoTema)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(width = 44.dp, height = 14.dp).clip(CircleShape).background(tema.principal.profundo))
            Box(Modifier.size(14.dp).clip(RoundedCornerShape(5.dp)).background(tema.secundario.tinte))
        }
    }
}

private val DatosMuestra = listOf(2410.0, 2455.0, 2398.0, 2480.0, 2460.0, 2510.0, 2488.0, 2560.0, 2540.0, 2600.0, 2585.0, 2639.91)

private const val PROPORCION_MOVIL = 0.52f

/** Un móvil con la cartera de ejemplo pintada en el tema, para ver cómo quedaría la app. */
@Composable
private fun MovilDeMuestra(tema: TemaMonera, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(32.dp))
            .border(6.dp, Marco, RoundedCornerShape(32.dp))
            .background(tema.fondo)
            .padding(6.dp)
            .semantics { contentDescription = "Así se vería tu cartera con el tema ${tema.nombre}" }
    ) {
        Column(modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Cartera", style = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Medium, fontSize = 15.sp), color = TextoTema, modifier = Modifier.weight(1f))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(22.dp).clip(CircleShape).background(tema.principal.tinte2)) {
                    Text("J", fontSize = 10.sp, color = tema.principal.profundo)
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().fondoAurora(tema, RoundedCornerShape(14.dp)).padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text("Patrimonio total", fontSize = 8.sp, fontWeight = FontWeight.Medium, color = tema.principal.profundo)
                Text("2.639,91 €", style = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.ExtraLight, fontSize = 22.sp), color = TextoTema)
                Text("+48,20 € hoy", fontSize = 7.sp, fontWeight = FontWeight.SemiBold, color = tema.principal.profundo)
                GraficaLinea(
                    valores = DatosMuestra,
                    color = tema.principal.acento,
                    relleno = false,
                    grosorLinea = 1.5.dp,
                    modifier = Modifier.fillMaxWidth().height(30.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniTarjeta("Earn", "973,25 €", tema, Modifier.weight(1f))
                MiniTarjeta("Amigos", "4 activos", tema, Modifier.weight(1f))
            }
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Color.White)
                    .border(1.dp, tema.linea, RoundedCornerShape(11.dp)).padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                MiniFila("X", "XRP", "727,29 €", tema)
                MiniFila("Ξ", "Ethereum", "713,27 €", tema)
                MiniFila("τ", "Bittensor", "117,90 €", tema)
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp)
        ) {
            MiniBoton("Buscar", fondo = Color.White, colorTexto = tema.principal.profundo, borde = tema.principal.tinte2, modifier = Modifier.weight(1f))
            MiniBoton("Nueva operación +", fondo = tema.principal.profundo, colorTexto = Color.White, borde = null, modifier = Modifier.weight(1.8f))
        }
    }
}

@Composable
private fun MiniTarjeta(titulo: String, valor: String, tema: TemaMonera, modifier: Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.clip(RoundedCornerShape(11.dp)).background(Color.White)
            .border(1.dp, tema.linea, RoundedCornerShape(11.dp)).padding(7.dp)
    ) {
        Box(Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(tema.secundario.tinte))
        Column {
            Text(titulo, fontSize = 7.sp, color = TextoSuave)
            Text(valor, style = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Light, fontSize = 11.sp), color = TextoTema)
        }
    }
}

@Composable
private fun MiniFila(simbolo: String, nombre: String, valor: String, tema: TemaMonera) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(tema.principal.tinte)) {
            Text(simbolo, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = tema.principal.profundo)
        }
        Text(nombre, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = TextoTema, modifier = Modifier.weight(1f).padding(start = 7.dp))
        Text(valor, style = TextStyle(fontFamily = Outfit, fontSize = 10.sp), color = TextoTema)
    }
}

@Composable
private fun MiniBoton(etiqueta: String, fondo: Color, colorTexto: Color, borde: Color?, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.height(26.dp).clip(CircleShape).background(fondo)
            .then(if (borde != null) Modifier.border(1.dp, borde, CircleShape) else Modifier)
    ) {
        BasicText(
            etiqueta,
            style = TextStyle(fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = colorTexto),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 8.sp),
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}
