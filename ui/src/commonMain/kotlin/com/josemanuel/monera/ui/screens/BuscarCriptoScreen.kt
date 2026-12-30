package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.CampoBuscar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.ultimasHoras
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.FilaActivo
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.VacioConMoneda
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.theme.paleta
import com.josemanuel.monera.viewmodel.MercadoUiState

private val FILTROS = listOf("Todas", "Siguiendo", "En cartera")

/**
 * Buscador de criptomonedas: campo de búsqueda, filtros (todas, las que sigues y las que tienes),
 * contador de resultados y una lista compacta con estrella para seguir cada una.
 */
@Composable
fun BuscarCriptoScreen(
    estado: MercadoUiState,
    onReintentar: () -> Unit,
    /** null cuando es la sección «Mercado» de la barra inferior. */
    onVolver: (() -> Unit)?,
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
        CabeceraPantalla(titulo = "Mercado", onVolver = onVolver, grande = onVolver == null)

        CampoBuscar(
            texto = busqueda,
            onTexto = { busqueda = it },
            marcador = "Nombre o símbolo",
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
                is MercadoUiState.Cargando -> MonedaCargando(tamano = 64.dp)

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
                        VacioConMoneda(
                            titulo = when {
                                consulta.isNotEmpty() -> "Ni rastro de «$consulta»"
                                filtro == 1 -> "Aún no sigues ninguna"
                                filtro == 2 -> "Tu cartera está vacía"
                                else -> "Sin precios ahora"
                            },
                            nota = if (consulta.isEmpty() && filtro == 1) "Toca la estrella de una cripto" else null
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = margen - 3.dp, end = margen - 3.dp, bottom = 8.dp)
                        ) {
                            // Al mirar todo el mercado, primero las tuyas
                            val tuyas = if (filtro == 0 && consulta.isEmpty()) filtradas.filter { m ->
                                Criptomoneda.desdeIdCoinGecko(m.id)?.name.let { it in enCartera || it in siguiendo }
                            } else emptyList()
                            val resto = if (tuyas.isEmpty()) filtradas else filtradas - tuyas.toSet()
                            val fila: @Composable (MonedaMercado) -> Unit = { moneda ->
                                val cripto = Criptomoneda.desdeIdCoinGecko(moneda.id)
                                FilaMoneda(
                                    moneda = moneda,
                                    cripto = cripto,
                                    seguida = cripto != null && cripto.name in siguiendo,
                                    onSeguir = if (onSeguir != null && cripto != null) { { onSeguir(cripto) } } else null,
                                    onClick = { cripto?.let(onCriptoClick) }
                                )
                            }
                            if (tuyas.isEmpty()) item { Spacer(Modifier.height(10.dp)) }
                            else {
                                item(key = "tuyas") { TituloBloque("Las tuyas") }
                                items(tuyas, key = { it.id }) { fila(it) }
                                item(key = "resto") { TituloBloque("Todas las demás") }
                            }
                            items(resto, key = { it.id }) { fila(it) }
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
        detalle = moneda.porcentajeCambio24h?.let { porcentajeConSigno(it) } ?: "—",
        colorDetalle = moneda.porcentajeCambio24h?.let { colorCambio(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
        minigrafica = moneda.evolucion7d?.ultimasHoras(24),
        colorGrafica = colorCambio(moneda.porcentajeCambio24h ?: 0.0),
        anchoValor = 92.dp,
        onClick = onClick,
        final = onSeguir?.let { seguir ->
            {
                IconButton(onClick = seguir, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (seguida) Icons.Filled.Star else IconosMonera.Estrella,
                        contentDescription = if (seguida) "Dejar de seguir ${moneda.nombre}" else "Seguir ${moneda.nombre}",
                        tint = if (seguida) paleta.tinta else MaterialTheme.colorScheme.onSurfaceVariant,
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
        precio >= 0.000001 || precio <= 0 -> 8
        else -> 12
    }
    return formatearNumero(precio, decimales) + " €"
}
