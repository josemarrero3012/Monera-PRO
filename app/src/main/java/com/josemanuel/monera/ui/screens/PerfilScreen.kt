package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.josemanuel.monera.data.amigos.EstiloInversor
import com.josemanuel.monera.ui.components.Etiqueta
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.R
import com.josemanuel.monera.data.EstadoPerfil
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.ui.components.CirculoAvatar
import com.josemanuel.monera.ui.components.avatar
import com.josemanuel.monera.ui.components.iniciales
import com.josemanuel.monera.viewmodel.Experiencia
import com.josemanuel.monera.ui.theme.coloresMonera

@Composable
fun PerfilScreen(
    estadoPerfil: EstadoPerfil = EstadoPerfil.Cargando,
    onEditarPerfil: () -> Unit = {},
    operaciones: List<OperacionEntity> = emptyList(),
    onOperacionesClick: () -> Unit = {},
    onAjustesClick: () -> Unit = {},
    onCerrarSesion: () -> Unit = {},
    estilo: EstiloInversor? = null,
    solicitudesPendientes: Int = 0,
    privacidadNueva: Boolean = false,
    onAmigosClick: () -> Unit = {},
    onPrivacidadClick: () -> Unit = {},
    onResumenClick: () -> Unit = {},
    onContactoClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val numeroOperaciones = operaciones.size

    val numeroCriptomonedas = operaciones
        .map { it.nombreCriptomoneda.uppercase() }
        .distinct()
        .size

    val totalInvertido = operaciones.filter { !it.esVenta }.sumOf { it.importeEuros }
    val totalRecuperado = operaciones.filter { it.esVenta }.sumOf { it.importeEuros }

    Column (
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val perfil = (estadoPerfil as? EstadoPerfil.Listo)?.perfil
        val experiencia = Experiencia.desdeId(perfil?.experiencia)
        Row(verticalAlignment = Alignment.CenterVertically) {
            CirculoAvatar(
                avatar = estadoPerfil.avatar(),
                iniciales = estadoPerfil.iniciales(),
                tamano = 84.dp,
                modifier = Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = perfil?.nombreCompleto.orEmpty(),
                    style = MaterialTheme.typography.titleLarge
                )
                if (perfil != null) {
                    Text(
                        text = "@${perfil.usuario}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (experiencia != null || estilo != null) Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (experiencia != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Text(
                            text = "${experiencia.etiqueta} en cripto",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (estilo != null) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            text = "Estilo: ${estilo.etiqueta}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                }
            }
        }

        TarjetaResumenSemanal(onClick = onResumenClick)

        // Accesos desde el perfil: historial de operaciones y ajustes de la app
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            OpcionPerfil(
                icono = Icons.Default.Person,
                texto = "Amigos",
                onClick = onAmigosClick,
                destacada = true,
                extra = if (solicitudesPendientes > 0) { { Insignia(solicitudesPendientes) } } else null
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            OpcionPerfil(
                icono = Icons.Default.Lock,
                texto = "Privacidad entre amigos",
                onClick = onPrivacidadClick,
                destacada = true,
                extra = if (privacidadNueva) { {
                    Etiqueta("NUEVO", fondo = MaterialTheme.colorScheme.primaryContainer, color = MaterialTheme.colorScheme.onPrimaryContainer)
                } } else null
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            OpcionPerfil(icono = Icons.Default.Edit, texto = "Editar perfil", onClick = onEditarPerfil)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            OpcionPerfil(icono = Icons.AutoMirrored.Filled.List, texto = "Mis operaciones", onClick = onOperacionesClick)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            OpcionPerfil(icono = Icons.Default.Settings, texto = "Ajustes", onClick = onAjustesClick)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            OpcionPerfil(icono = Icons.Default.Email, texto = "Contacto y sugerencias", onClick = onContactoClick)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            OpcionPerfil(icono = Icons.AutoMirrored.Filled.ExitToApp, texto = "Cerrar sesión", onClick = onCerrarSesion)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TarjetaEstadistica(numeroOperaciones.toString(), "Operaciones", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            TarjetaEstadistica(numeroCriptomonedas.toString(), "Criptomonedas", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TarjetaEstadistica(formatearEuros(totalInvertido), "Invertido", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            TarjetaEstadistica(formatearEuros(totalRecuperado), "Recuperado", coloresMonera.venta, Modifier.weight(1f))
        }

        if (totalInvertido > 0) {
            MisCriptomonedas(operaciones = operaciones, totalInvertido = totalInvertido)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Bienvenido a Monera",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tu diario de criptomonedas: apunta cada compra y venta, consulta su detalle y lleva la cuenta de lo que has invertido. Todo se guarda en tu móvil.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun OpcionPerfil(
    icono: ImageVector,
    texto: String,
    onClick: () -> Unit,
    destacada: Boolean = false,
    extra: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = if (destacada) MaterialTheme.colorScheme.primary else LocalContentColor.current
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = texto, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (extra != null) {
            extra()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Número de solicitudes pendientes, en un círculo naranja. */
@Composable
private fun Insignia(numero: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(coloresMonera.botonNaranja)
            .semantics { contentDescription = if (numero == 1) "1 solicitud" else "$numero solicitudes" }
    ) {
        Text(
            text = numero.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = coloresMonera.sobreBotonNaranja
        )
    }
}

/** Acceso al resumen semanal escrito por IA. */
@Composable
private fun TarjetaResumenSemanal(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(coloresMonera.botonNaranja)
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = coloresMonera.sobreBotonNaranja)
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text("Tu resumen semanal está listo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Tu cartera y la de tus amigos, en 1 minuto de lectura", style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
fun TarjetaEstadistica(valor: String, titulo: String, colorValor: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = valor,
                style = MaterialTheme.typography.titleLarge,
                color = colorValor
            )
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MisCriptomonedas(operaciones: List<OperacionEntity>, totalInvertido: Double) {
    val porCripto = operaciones
        .filter { !it.esVenta }
        .groupBy { it.nombreCriptomoneda.uppercase() }
        .mapValues { (_, compras) -> compras.sumOf { it.importeEuros } }
        .toList()
        .sortedByDescending { it.second }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = "Mis criptomonedas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            porCripto.forEach { (nombre, importe) ->
                val cripto = buscarCripto(nombre)
                val fraccion = (importe / totalInvertido).toFloat()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (cripto != null) LogoCripto(cripto = cripto, tamano = 36.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row {
                            Text(
                                text = cripto?.nombre ?: nombre,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${formatearEuros(importe)} · ${(fraccion * 100).toInt()} %",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { fraccion },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }
        }
    }
}
