package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.FilaActivo
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.viewmodel.MercadoUiState
import java.util.Locale

private val FILTROS = listOf("Todas", "Siguiendo", "En cartera")

/**
 * Buscador de criptomonedas: campo de búsqueda, filtros (todas, las que sigues y las que tienes),
 * contador de resultados y una lista compacta con estrella para seguir cada una.
 */
@Composable
fun BuscarCriptoScreen(
    estado: MercadoUiState,
    onReintentar: () -> Unit,
    onVolver: () -> Unit,
    onCriptoClick: (Criptomoneda) -> Unit,
    siguiendo: Collection<String> = emptyList(),
    enCartera: Collection<String> = emptyList(),
    onSeguir: ((Criptomoneda) -> Unit)? = null,
    mostrarSiguiendo: Boolean = false
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableIntStateOf(if (mostrarSiguiendo) 1 else 0) }
    val margen = margenPantalla()

    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Criptomonedas", onVolver = onVolver)

        CampoBusqueda(
            texto = busqueda,
            onTextoChange = { busqueda = it },
            modifier = Modifier.padding(horizontal = margen, vertical = 4.dp)
        )
        SelectorSegmentado(
            opciones = FILTROS,
            seleccion = filtro,
            onSeleccion = { filtro = it },
            modifier = Modifier.padding(start = margen, end = margen, top = 10.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when (estado) {
                is MercadoUiState.Cargando -> CircularProgressIndicator()

                is MercadoUiState.Error -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = margen)
                    ) {
                        Text(text = estado.mensaje, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BotonPrincipal(texto = "Reintentar", onClick = onReintentar, icono = null)
                    }
                }

                is MercadoUiState.Exito -> {
                    val consulta = busqueda.trim()
                    val filtradas = estado.monedas.filter { moneda ->
                        val nombre = Criptomoneda.desdeIdCoinGecko(moneda.id)?.name
                        val pasaFiltro = when (filtro) {
                            1 -> nombre != null && nombre in siguiendo
                            2 -> nombre != null && nombre in enCartera
                            else -> true
                        }
                        pasaFiltro && (consulta.isEmpty() ||
                            moneda.nombre.contains(consulta, ignoreCase = true) ||
                            moneda.simbolo.contains(consulta, ignoreCase = true))
                    }

                    if (filtradas.isEmpty()) {
                        Text(
                            text = when {
                                consulta.isNotEmpty() -> "No hay criptomonedas que coincidan con «$consulta»"
                                filtro == 1 -> "Aún no sigues ninguna. Pulsa la estrella de una cripto para seguirla"
                                filtro == 2 -> "Aún no tienes criptomonedas en tu cartera"
                                else -> "No hay criptomonedas disponibles"
                            },
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = margen - 3.dp, end = margen - 3.dp, bottom = 8.dp)
                        ) {
                            item {
                                Row(modifier = Modifier.padding(start = 3.dp, end = 3.dp, top = 14.dp, bottom = 6.dp)) {
                                    Text(
                                        text = if (filtradas.size == 1) "1 criptomoneda" else "${filtradas.size} criptomonedas",
                                        style = EstilosMonera.sub,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Precio · 24 h",
                                        style = EstilosMonera.sub,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(filtradas, key = { it.id }) { moneda ->
                                val cripto = Criptomoneda.desdeIdCoinGecko(moneda.id)
                                FilaMoneda(
                                    moneda = moneda,
                                    cripto = cripto,
                                    seguida = cripto != null && cripto.name in siguiendo,
                                    onSeguir = if (onSeguir != null && cripto != null) { { onSeguir(cripto) } } else null,
                                    onClick = { cripto?.let(onCriptoClick) }
                                )
                            }
                            item {
                                Text(
                                    text = "Datos de CoinGecko",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampoBusqueda(
    texto: String,
    onTextoChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        value = texto,
        onValueChange = onTextoChange,
        placeholder = { Text("Nombre o símbolo") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { onTextoChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = "Borrar búsqueda")
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colorPanel(),
            unfocusedContainerColor = colorPanel(),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    )
}

@Composable
private fun FilaMoneda(
    moneda: MonedaMercado,
    cripto: Criptomoneda?,
    seguida: Boolean,
    onSeguir: (() -> Unit)?,
    onClick: () -> Unit
) {
    FilaActivo(
        logo = { LogoActivo(cripto, 36.dp) },
        titulo = moneda.nombre,
        subtitulo = moneda.simbolo.uppercase(),
        valor = formatearPrecio(moneda.precioActual),
        detalle = porcentajeConSigno(moneda.porcentajeCambio24h),
        colorDetalle = colorCambio(moneda.porcentajeCambio24h),
        anchoValor = 92.dp,
        onClick = onClick,
        final = onSeguir?.let { seguir ->
            {
                IconButton(onClick = seguir, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (seguida) Icons.Filled.Star else IconosMonera.Estrella,
                        contentDescription = if (seguida) "Dejar de seguir ${moneda.nombre}" else "Seguir ${moneda.nombre}",
                        tint = if (seguida) coloresMonera.botonNaranja else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    )
}

/** Precio en euros con más decimales para las criptos de precio muy bajo. */
fun formatearPrecio(precio: Double): String {
    val decimales = when {
        precio >= 1 -> 2
        precio >= 0.01 -> 4
        else -> 8
    }
    return String.format(Locale.forLanguageTag("es-ES"), "%,.${decimales}f €", java.math.BigDecimal.valueOf(precio).setScale(decimales, java.math.RoundingMode.HALF_EVEN))
}
