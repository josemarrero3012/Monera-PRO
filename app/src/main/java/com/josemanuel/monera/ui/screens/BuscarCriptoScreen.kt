package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.GraficaLinea
import com.josemanuel.monera.ui.components.TextoVariacion
import com.josemanuel.monera.ui.theme.coloresMonera
import com.josemanuel.monera.viewmodel.MercadoUiState
import java.util.Locale

@Composable
fun BuscarCriptoScreen(
    estado: MercadoUiState,
    onReintentar: () -> Unit,
    onVolver: () -> Unit,
    onCriptoClick: (Criptomoneda) -> Unit
) {
    var busqueda by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "Criptomonedas", onVolver = onVolver)

        CampoBusqueda(
            texto = busqueda,
            onTextoChange = { busqueda = it },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = estado.mensaje)
                        Button(onClick = onReintentar, modifier = Modifier.padding(top = 8.dp)) {
                            Text("Reintentar")
                        }
                    }
                }

                is MercadoUiState.Exito -> {
                    val consulta = busqueda.trim()
                    val filtradas = estado.monedas.filter {
                        consulta.isEmpty() ||
                            it.nombre.contains(consulta, ignoreCase = true) ||
                            it.simbolo.contains(consulta, ignoreCase = true)
                    }

                    if (filtradas.isEmpty()) {
                        Text(
                            text = "No hay criptomonedas que coincidan con «$consulta»",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            item {
                                Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "${filtradas.size} criptomonedas",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Precio · 24 h",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(filtradas, key = { it.id }) { moneda ->
                                FilaMoneda(
                                    moneda = moneda,
                                    onClick = { Criptomoneda.desdeIdCoinGecko(moneda.id)?.let(onCriptoClick) }
                                )
                            }
                            item {
                                Text(
                                    text = "Datos de CoinGecko",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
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
        placeholder = { Text("Buscar por nombre o símbolo") },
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
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun FilaMoneda(moneda: MonedaMercado, onClick: () -> Unit) {
    val cripto = Criptomoneda.desdeIdCoinGecko(moneda.id)
    val colorTendencia =
        if (moneda.porcentajeCambio24h >= 0) coloresMonera.ganancia else coloresMonera.perdida

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (cripto != null) {
            LogoCripto(cripto = cripto, tamano = 40.dp)
        } else {
            Spacer(modifier = Modifier.size(40.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp, end = 8.dp)
        ) {
            Text(
                text = moneda.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = moneda.simbolo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        GraficaLinea(
            valores = moneda.evolucion7d,
            color = colorTendencia,
            grosorLinea = 1.5.dp,
            modifier = Modifier
                .width(64.dp)
                .height(28.dp)
        )

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .padding(start = 12.dp)
                .width(104.dp)
        ) {
            Text(
                text = formatearPrecio(moneda.precioActual),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            TextoVariacion(porcentaje = moneda.porcentajeCambio24h)
        }
    }
}

/** Precio en euros con más decimales para las criptos de precio muy bajo. */
fun formatearPrecio(precio: Double): String {
    val decimales = when {
        precio >= 1 -> 2
        precio >= 0.01 -> 4
        else -> 8
    }
    return String.format(Locale.forLanguageTag("es-ES"), "%,.${decimales}f €", precio)
}
