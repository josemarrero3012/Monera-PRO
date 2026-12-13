package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.R
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.ui.theme.LocalTemaMonera
import com.josemanuel.monera.ui.theme.fondoDestacado
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.Posicion
import com.josemanuel.monera.data.SIETE_DIAS_MS
import com.josemanuel.monera.data.calcularEvolucionPatrimonio
import com.josemanuel.monera.data.calcularPosiciones
import com.josemanuel.monera.data.inicioEvolucion
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.earn.valorEnStaking
import com.josemanuel.monera.data.earn.valorEnStakingEn
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import com.josemanuel.monera.ui.components.GraficaLinea
import com.josemanuel.monera.viewmodel.MercadoUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onEarnClick: () -> Unit = {}
) {
    val monedas = (estadoMercado as? MercadoUiState.Exito)?.monedas.orEmpty()
    // Lo que está en staking sale de la cartera (si el usuario lo marcó) y se suma aparte, como Earn
    val operacionesCartera = remember(operaciones, stakings) { operaciones + ajustesCartera(stakings) }
    val fechasStaking = remember(stakings) { stakings.map { it.fechaInicio } }
    val posiciones = remember(operacionesCartera, monedas) { calcularPosiciones(operacionesCartera, monedas) }
    val evolucion = remember(operacionesCartera, monedas, stakings, preciosEarn) {
        val ahora = System.currentTimeMillis()
        calcularEvolucionPatrimonio(
            operacionesCartera, monedas, ahora,
            fechasExtra = fechasStaking,
            valorExtra = { instante, esUltimo -> valorEnStakingEn(stakings, preciosEarn, instante, ahora, esUltimo) }
        )
    }
    val activos = stakings.count { it.activo }
    val valorEarn = valorEnStaking(stakings, preciosEarn)
    val patrimonio = posiciones.sumOf { it.valor } + valorEarn

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            item {
                CabeceraInicio(avatar = avatar, iniciales = iniciales, onPerfilClick = onPerfilClick)
            }

            // 1 y 2. Dinero en tiempo real y su evolución, en la tarjeta destacada del tema
            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .fondoDestacado()
                        .padding(vertical = 8.dp)
                ) {
                    BloquePatrimonio(patrimonio = patrimonio, estadoMercado = estadoMercado, incluyeEarn = activos > 0)
                    BloqueGrafica(
                        evolucion = evolucion,
                        desdePrimeraOperacion = (operaciones.isNotEmpty() || stakings.isNotEmpty()) &&
                            System.currentTimeMillis() - inicioEvolucion(operacionesCartera, fechasExtra = fechasStaking) < SIETE_DIAS_MS
                    )
                }
            }

            // Acceso a Earn: lo que hay en staking
            item {
                TarjetaEarn(activos = activos, valor = valorEarn, onClick = onEarnClick)
            }

            // 3. Inversiones cripto
            item {
                Text(
                    text = "Inversiones cripto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 4.dp)
                )
            }

            if (posiciones.isEmpty()) {
                item {
                    Text(
                        text = "Aún no tienes criptomonedas. Registra tu primera compra con «Nueva operación».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            } else {
                items(posiciones, key = { it.nombreGuardado }) { posicion ->
                    FilaPosicion(
                        posicion = posicion,
                        onClick = { posicion.cripto?.let(onCriptoClick) }
                    )
                }
            }
        }

        BotonesFlotantes(
            onBuscarClick = onBuscarClick,
            onNuevaOperacionClick = onNuevaOperacionClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun CabeceraInicio(avatar: Avatar, iniciales: String, onPerfilClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
    ) {
        Text(
            text = "Cartera",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f)
        )
        IconoPerfil(avatar = avatar, iniciales = iniciales, onClick = onPerfilClick)
    }
}

/** Icono de perfil de la esquina superior derecha: abre el perfil y, desde ahí, los ajustes. */
@Composable
fun IconoPerfil(avatar: Avatar, iniciales: String, onClick: () -> Unit) {
    CirculoAvatar(
        avatar = avatar,
        iniciales = iniciales,
        tamano = 44.dp,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClickLabel = "Perfil y ajustes", onClick = onClick)
    )
}

@Composable
private fun BloquePatrimonio(patrimonio: Double, estadoMercado: MercadoUiState, incluyeEarn: Boolean = false) {
    val estado = when (estadoMercado) {
        is MercadoUiState.Exito -> "Actualizado a las ${formatearHora(estadoMercado.actualizado)}" +
            if (incluyeEarn) " · incluye Earn" else ""
        is MercadoUiState.Cargando -> "Actualizando precios…"
        is MercadoUiState.Error -> "${estadoMercado.mensaje} · valor según tus operaciones"
    }

    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(
            text = "Patrimonio total",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatearEuros(patrimonio),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp, lineHeight = 50.sp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (estadoMercado is MercadoUiState.Exito) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = estado,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BloqueGrafica(evolucion: List<Double>, desdePrimeraOperacion: Boolean) {
    Column(modifier = Modifier.padding(top = 4.dp)) {
        if (evolucion.size >= 2 && evolucion.any { it > 0 }) {
            GraficaLinea(
                valores = evolucion,
                color = LocalTemaMonera.current?.principal?.acento ?: MaterialTheme.colorScheme.primary,
                relleno = true,
                grosorLinea = 2.5.dp,
                rangoMinimoRelativo = 0.01,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Aquí verás la evolución de tu patrimonio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = if (desdePrimeraOperacion) "Desde tu primera operación" else "Últimos 7 días",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 4.dp)
        )
    }
}

/** Tarjeta que lleva a Earn, con lo que hay en staking. */
@Composable
private fun TarjetaEarn(activos: Int, valor: Double, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (LocalTemaMonera.current != null) Color.White else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(text = "Earn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = when (activos) {
                        0 -> "Registra lo que tienes en staking"
                        1 -> "1 en staking"
                        else -> "$activos en staking"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (activos > 0) {
                Text(text = formatearEuros(valor), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Light, fontSize = 20.sp))
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilaPosicion(posicion: Posicion, onClick: () -> Unit) {
    val cripto = posicion.cripto
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = cripto != null, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        if (cripto != null) {
            LogoCripto(cripto = cripto, tamano = 40.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color.Gray, CircleShape)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        ) {
            Text(
                text = cripto?.nombre ?: posicion.nombreGuardado,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatearUnidades(posicion.unidades)} ${cripto?.simbolo.orEmpty()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatearEuros(posicion.valor),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BotonesFlotantes(
    onBuscarClick: () -> Unit,
    onNuevaOperacionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fondo = MaterialTheme.colorScheme.background
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(fondo.copy(alpha = 0f), fondo, fondo)))
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp)
    ) {
        BotonFlotante(
            texto = "Buscar",
            icono = Icons.Default.Search,
            onClick = onBuscarClick,
            secundario = LocalTemaMonera.current != null,
            modifier = Modifier.weight(1f)
        )
        BotonFlotante(
            texto = "Nueva operación",
            icono = Icons.Default.Add,
            onClick = onNuevaOperacionClick,
            modifier = Modifier.weight(1.35f)
        )
    }
}

@Composable
private fun BotonFlotante(
    texto: String,
    icono: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secundario: Boolean = false
) {
    // Con un tema: botones en forma de píldora; «Buscar» blanco con borde y «Nueva operación» en el tono profundo
    val conTema = LocalTemaMonera.current != null
    Surface(
        onClick = onClick,
        shape = if (conTema) CircleShape else RoundedCornerShape(20.dp),
        color = if (secundario) Color.White else coloresMonera.botonNaranja,
        contentColor = if (secundario) MaterialTheme.colorScheme.primary else coloresMonera.sobreBotonNaranja,
        border = if (secundario) BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer) else null,
        shadowElevation = if (conTema) 2.dp else 6.dp,
        modifier = modifier.height(if (conTema) 56.dp else 60.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            Text(
                text = texto,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(imageVector = icono, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

fun formatearHora(instante: Long): String =
    SimpleDateFormat("HH:mm", Locale.forLanguageTag("es-ES")).format(Date(instante))
