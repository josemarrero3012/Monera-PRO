package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.valorEnStaking
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.Etiqueta
import com.josemanuel.monera.ui.components.LogoStaking
import com.josemanuel.monera.ui.components.formatearDia
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.ui.theme.fondoDestacado

/** Earn: lo que el usuario tiene en staking, con su valor en vivo, y lo que ya retiró. */
@Composable
fun EarnScreen(
    stakings: List<Staking>,
    precios: PreciosEarn,
    onVolver: () -> Unit,
    onStakingClick: (Staking) -> Unit,
    onNuevoStaking: () -> Unit,
    onContacto: () -> Unit
) {
    val activos = stakings.filter { it.activo }
    val retirados = stakings.filter { !it.activo }.sortedByDescending { it.fechaRetiro }
    val total = valorEnStaking(stakings, precios)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            item { BarraSuperior(titulo = "Earn", onVolver = onVolver) }

            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .fillMaxWidth()
                        .fondoDestacado(invertido = true)
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = "En staking ahora",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = formatearEuros(total),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 46.sp)
                    )
                    Text(
                        text = when (activos.size) {
                            0 -> "Ninguna posición activa"
                            1 -> "1 posición activa · precios en vivo"
                            else -> "${activos.size} posiciones activas · precios en vivo"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { TituloSeccion("Activas") }
            if (activos.isEmpty()) {
                item {
                    Text(
                        text = "Registra lo que tienes en staking con «Nuevo staking»: SOL, HBAR, TAO en una subnet…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(activos, key = { it.id }) { staking ->
                    FilaStaking(
                        staking = staking,
                        subtitulo = listOfNotNull(
                            if (staking.tipo == TipoStaking.SUBNET) "Subnet ${staking.netuid}" else staking.plataforma ?: "Staking",
                            formatearDia(staking.fechaInicio)
                        ).joinToString(" · "),
                        valor = precios.valor(staking)?.let { formatearEuros(it) } ?: "—",
                        onClick = { onStakingClick(staking) }
                    )
                }
            }

            if (retirados.isNotEmpty()) {
                item { TituloSeccion("Retiradas") }
                items(retirados, key = { it.id }) { staking ->
                    FilaStaking(
                        staking = staking,
                        subtitulo = "Retirado el ${formatearDia(staking.fechaRetiro ?: 0L)}",
                        valor = "—",
                        onClick = { onStakingClick(staking) }
                    )
                }
            }

            item {
                Surface(
                    onClick = onContacto,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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

        BotonInferior(
            texto = "Nuevo staking",
            conMas = true,
            onClick = onNuevoStaking,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 4.dp)
    )
}

@Composable
private fun FilaStaking(staking: Staking, subtitulo: String, valor: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        LogoStaking(staking = staking, tamano = 40.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp, end = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = staking.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (staking.tipo == TipoStaking.SUBNET) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Etiqueta(
                        "Subnet",
                        fondo = MaterialTheme.colorScheme.primaryContainer,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(text = valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "${formatearUnidades(staking.cantidad)} ${staking.simbolo}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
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
        Surface(
            onClick = onClick,
            enabled = activo,
            shape = RoundedCornerShape(20.dp),
            color = if (activo) coloresMonera.botonNaranja else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (activo) coloresMonera.sobreBotonNaranja else MaterialTheme.colorScheme.onSurfaceVariant,
            shadowElevation = if (activo) 6.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (conMas) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
