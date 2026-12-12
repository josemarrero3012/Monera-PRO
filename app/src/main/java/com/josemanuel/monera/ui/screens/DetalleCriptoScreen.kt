package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.calcularPosiciones
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.GraficaLinea
import com.josemanuel.monera.ui.components.TextoVariacion
import com.josemanuel.monera.ui.theme.coloresMonera
import java.util.Locale
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.IconButton

@Composable
fun DetalleCriptoScreen(
    cripto: Criptomoneda,
    moneda: MonedaMercado?,
    operaciones: List<OperacionEntity>,
    onVolver: () -> Unit,
    onOperar: () -> Unit,
    siguiendo: Boolean = false,
    onSeguir: (() -> Unit)? = null
) {
    val posicion = remember(operaciones, moneda) {
        calcularPosiciones(
            operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto },
            listOfNotNull(moneda)
        ).firstOrNull()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BarraSuperior(titulo = "", onVolver = onVolver) {
            // Seguir la cripto la añade a tu watchlist (la ven tus amigos si lo permites en Privacidad)
            if (onSeguir != null) {
                IconButton(onClick = onSeguir, modifier = Modifier.padding(end = 8.dp)) {
                    Icon(
                        imageVector = if (siguiendo) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = if (siguiendo) "Dejar de seguir" else "Seguir",
                        tint = if (siguiendo) coloresMonera.botonNaranja else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // Cabecera: logo, nombre, precio y variación en 24 h
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                LogoCripto(cripto = cripto, tamano = 48.dp)
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(text = cripto.nombre, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "  ${cripto.simbolo}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = moneda?.let { formatearPrecio(it.precioActual) } ?: "—",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp, lineHeight = 42.sp)
                )
                if (moneda != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextoVariacion(porcentaje = moneda.porcentajeCambio24h)
                        Text(
                            text = "  últimas 24 h",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "Precio no disponible en este momento",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Gráfica de los últimos 7 días
            val serie = moneda?.evolucion7d.orEmpty()
            if (serie.size >= 2) {
                Spacer(modifier = Modifier.height(24.dp))
                GraficaLinea(
                    valores = serie,
                    color = if (serie.last() >= serie.first()) coloresMonera.ganancia else coloresMonera.perdida,
                    relleno = true,
                    grosorLinea = 2.5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
                Text(
                    text = "Últimos 7 días",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, top = 10.dp)
                )
            }

            // Posición del usuario en esta cripto
            if (posicion != null) {
                SeccionDatos(titulo = "Tu posición") {
                    FilaDato("Unidades", "${formatearUnidades(posicion.unidades)} ${cripto.simbolo}")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FilaDato("Valor actual", formatearEuros(posicion.valor))
                }
            }

            // Datos de mercado
            if (moneda != null) {
                SeccionDatos(titulo = "Estadísticas") {
                    val filas = listOfNotNull(
                        moneda.ranking?.let { "Ranking por capitalización" to "#$it" },
                        moneda.capitalizacion?.let { "Capitalización" to formatearCifraGrande(it) },
                        moneda.volumen24h?.let { "Volumen 24 h" to formatearCifraGrande(it) },
                        moneda.maximo24h?.let { "Máximo 24 h" to formatearPrecio(it) },
                        moneda.minimo24h?.let { "Mínimo 24 h" to formatearPrecio(it) },
                        moneda.maximoHistorico?.let { "Máximo histórico" to formatearPrecio(it) },
                        moneda.suministroCirculante?.let {
                            "Suministro circulante" to "${formatearCifraGrande(it, conEuro = false)} ${cripto.simbolo}"
                        }
                    )
                    filas.forEachIndexed { i, (etiqueta, valor) ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        FilaDato(etiqueta, valor)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Botón fijo en la parte inferior, con el color de la criptomoneda
        val (fondoBoton, textoBoton) = coloresBotonCripto(cripto.color)
        Button(
            onClick = onOperar,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = fondoBoton, contentColor = textoBoton),
            contentPadding = PaddingValues(horizontal = 28.dp),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 16.dp)
                .height(56.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Agregar operación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Fondo y texto del botón con el color de la cripto. Las criptos de color casi negro (XRP, Stellar…)
 * usan el color del texto para que el botón se vea también en modo oscuro.
 */
@Composable
private fun coloresBotonCripto(color: Color): Pair<Color, Color> {
    val luminancia = color.luminance()
    return when {
        luminancia < 0.01f -> MaterialTheme.colorScheme.onSurface to MaterialTheme.colorScheme.surface
        else -> {
            // Texto blanco u oscuro, el que contraste más con el color de la cripto
            val oscuro = Color(0xFF111418)
            val contrasteBlanco = 1.05f / (luminancia + 0.05f)
            val contrasteOscuro = (luminancia + 0.05f) / (oscuro.luminance() + 0.05f)
            color to if (contrasteBlanco >= contrasteOscuro) Color.White else oscuro
        }
    }
}

@Composable
private fun SeccionDatos(titulo: String, contenido: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.Top) { contenido() }
    }
}

/** Abrevia cifras grandes: 1,23 bill. € / 4,56 mil M € / 7,89 M €. */
fun formatearCifraGrande(valor: Double, conEuro: Boolean = true): String {
    val es = Locale.forLanguageTag("es-ES")
    val texto = when {
        valor >= 1e12 -> String.format(es, "%,.2f bill.", valor / 1e12)
        valor >= 1e9 -> String.format(es, "%,.2f mil M", valor / 1e9)
        valor >= 1e6 -> String.format(es, "%,.2f M", valor / 1e6)
        else -> String.format(es, "%,.0f", valor)
    }
    return if (conEuro) "$texto €" else texto
}
