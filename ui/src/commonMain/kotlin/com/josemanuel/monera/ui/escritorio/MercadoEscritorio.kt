package com.josemanuel.monera.ui.escritorio

import com.josemanuel.monera.ui.components.Opciones
import com.josemanuel.monera.ui.components.CampoBuscar
import com.josemanuel.monera.ui.theme.paleta
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.screens.formatearCifraGrande
import com.josemanuel.monera.ui.screens.formatearPrecio
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.viewmodel.MercadoUiState

/** Todas las criptos en una tabla que se busca, se filtra y se ordena. */
@Composable
fun MercadoEscritorio(
    estado: MercadoUiState,
    onReintentar: () -> Unit,
    onCripto: (Criptomoneda) -> Unit,
    siguiendo: Collection<String>,
    enCartera: Collection<String>,
    onSeguir: ((Criptomoneda) -> Unit)?
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableIntStateOf(0) }
    val orden = recordarOrden("Capitalización")
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val estrella = paleta.boton
    val columnas = buildList<Columna<MonedaMercado>> {
        if (onSeguir != null) add(Columna("", 40.dp, izquierda = true) { m ->
            val cripto = Criptomoneda.desdeIdCoinGecko(m.id)
            if (cripto != null) {
                val seguida = cripto.name in siguiendo
                IconButton(onClick = { onSeguir(cripto) }, modifier = Modifier.size(32.dp).pointerHoverIcon(PointerIcon.Hand)) {
                    Icon(
                        if (seguida) Icons.Filled.Star else IconosMonera.Estrella,
                        contentDescription = if (seguida) "Dejar de seguir ${m.nombre}" else "Seguir ${m.nombre}",
                        tint = if (seguida) estrella else suave,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        })
        add(Columna("Nombre", valor = { it.nombre.lowercase() }) { CeldaActivo(Criptomoneda.desdeIdCoinGecko(it.id), it.nombre, it.simbolo.uppercase()) })
        add(Columna("Precio", 120.dp, valor = { it.precioActual }) { Cifra(formatearPrecio(it.precioActual)) })
        add(columnaCambio { it })
        add(columnaSemana(desde = 640.dp) { it })
        add(Columna("Capitalización", 150.dp, valor = { it.capitalizacion }) { Cifra(it.capitalizacion?.let(::formatearCifraGrande) ?: "—") })
        add(Columna("Volumen 24 h", 140.dp, desde = 860.dp, valor = { it.volumen24h }) { Cifra(it.volumen24h?.let(::formatearCifraGrande) ?: "—", suave) })
    }

    PaginaEscritorio("Mercado", acciones = {
        CampoBuscar(busqueda, { busqueda = it }, "Nombre o símbolo", Modifier.width(280.dp), enfocar = true)
    }) { ancho ->
        item(key = "filtros") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(start = MARGEN, end = MARGEN, bottom = 14.dp)
            ) { Opciones(listOf("Todas", "Siguiendo", "En cartera"), filtro, { filtro = it }) }
        }
        when (estado) {
            is MercadoUiState.Cargando -> item(key = "carga") { CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(horizontal = MARGEN).size(28.dp)) }
            is MercadoUiState.Error -> item(key = "error") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(horizontal = MARGEN)) {
                    TextoVacio(estado.mensaje)
                    BotonCompacto("Reintentar", null, onReintentar)
                }
            }
            is MercadoUiState.Exito -> {
                val consulta = busqueda.trim()
                val filas = estado.monedas.filter { m ->
                    val nombre = Criptomoneda.desdeIdCoinGecko(m.id)?.name
                    when (filtro) { 1 -> nombre in siguiendo; 2 -> nombre in enCartera; else -> true } &&
                        (m.nombre.contains(consulta, ignoreCase = true) || m.simbolo.contains(consulta, ignoreCase = true))
                }
                if (filas.isEmpty()) item(key = "vacio") {
                    TextoVacio(
                        when {
                            consulta.isNotEmpty() -> "No hay criptomonedas que coincidan con «$consulta»."
                            filtro == 1 -> "Aún no sigues ninguna. Pulsa la estrella de una cripto para seguirla."
                            else -> "Aún no tienes criptomonedas en tu cartera."
                        },
                        Modifier.padding(horizontal = MARGEN)
                    )
                } else {
                    val abrir: (MonedaMercado) -> Unit = { m -> Criptomoneda.desdeIdCoinGecko(m.id)?.let(onCripto) }
                    // Sin buscar nada, primero las que tienes
                    val (tuyas, resto) = if (filtro == 0 && consulta.isEmpty()) filas.partition { Criptomoneda.desdeIdCoinGecko(it.id)?.name in enCartera } else emptyList<MonedaMercado>() to filas
                    if (tuyas.isNotEmpty()) {
                        tabla("tuyas", ancho, columnas, tuyas, orden, id = { it.id }, onFila = abrir)
                        item(key = "resto") { TituloSeccion("Todas las demás", Modifier.padding(start = MARGEN, end = MARGEN, top = 30.dp)) }
                    }
                    tabla("mercado", ancho, columnas, resto, orden, id = { it.id }, conCabecera = tuyas.isEmpty(), onFila = abrir)
                }
                item(key = "fuente") {
                    Text("Datos de CoinGecko", style = EstilosMonera.sub, color = suave, modifier = Modifier.padding(start = MARGEN, top = 16.dp))
                }
            }
        }
    }
}
