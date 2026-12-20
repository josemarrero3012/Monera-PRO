package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.theme.EstilosMonera
import androidx.compose.ui.text.style.TextAlign
import com.josemanuel.monera.viewmodel.DetalleOperacionViewModel
import com.josemanuel.monera.viewmodel.DetalleUiState

@Composable
fun DetalleOperacionScreen(
    operacionId: String,
    viewModel: DetalleOperacionViewModel,
    onVolver: () -> Unit,
    onEditar: (String) -> Unit
) {
    LaunchedEffect(operacionId) { viewModel.cargarDetalle(operacionId) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var mostrarDialogo by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        when (val state = uiState) {
            is DetalleUiState.Cargando -> {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is DetalleUiState.Error -> {
                Text(text = state.mensaje, color = MaterialTheme.colorScheme.error)
            }

            is DetalleUiState.Exito -> {
                val op = state.operacion

                CabeceraDetalle(operacion = op)

                Spacer(modifier = Modifier.height(20.dp))

                TarjetaDetalle(operacion = op)

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BotonPrincipal(
                        texto = "Editar",
                        onClick = { onEditar(op.id) },
                        icono = IconosMonera.Lapiz,
                        secundario = true,
                        modifier = Modifier.weight(1f)
                    )

                    FilledTonalButton(
                        onClick = { mostrarDialogo = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(Medidas.alturaBoton)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Eliminar")
                    }
                }

                if (mostrarDialogo) {
                    AlertDialog(
                        onDismissRequest = { mostrarDialogo = false },
                        title = { Text("¿Eliminar operación?") },
                        text = {
                            Text(
                                "Se borrará ${if (op.esSaldoInicial) "el saldo inicial" else if (op.esVenta) "la venta" else "la compra"} de " +
                                    "${formatearUnidades(op.totalUnidades)} ${buscarCripto(op.nombreCriptomoneda)?.simbolo ?: ""}" +
                                    "${if (op.sinFecha()) "" else " del ${formatearFecha(op.fecha)}"}. No se puede deshacer."
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                mostrarDialogo = false
                                viewModel.eliminar(op)
                                onVolver()
                            }) {
                                Text("Eliminar", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { mostrarDialogo = false }) { Text("Cancelar") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CabeceraDetalle(operacion: OperacionEntity) {
    val cripto = buscarCripto(operacion.nombreCriptomoneda)
    val nombre = cripto?.nombre ?: operacion.nombreCriptomoneda
    val simbolo = cripto?.simbolo ?: ""
    val signoUnidades = if (operacion.esVenta) "−" else "+"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (cripto != null) {
            LogoCripto(cripto = cripto, tamano = 72.dp)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = " · $simbolo",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        EtiquetaTipo(esVenta = operacion.esVenta, esSaldoInicial = operacion.esSaldoInicial)
        Spacer(modifier = Modifier.height(10.dp))
        // En el saldo inicial lo principal son las unidades; debajo, su coste
        Text(
            text = if (operacion.esSaldoInicial) {
                privado("${formatearUnidades(operacion.totalUnidades)} $simbolo", " $simbolo")
            } else {
                privado(formatearEuros(operacion.importeEuros))
            },
            style = EstilosMonera.cifra
        )
        Text(
            text = if (operacion.esSaldoInicial) {
                "Coste: ${privado(formatearEuros(operacion.importeEuros))}"
            } else {
                privado("$signoUnidades${formatearUnidades(operacion.totalUnidades)} $simbolo", " $simbolo")
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TarjetaDetalle(operacion: OperacionEntity) {

    val simbolo = buscarCripto(operacion.nombreCriptomoneda)?.simbolo ?: ""

    Panel {
        Column {
            FilaDato(
                etiqueta = when {
                    !operacion.esSaldoInicial -> "Precio por unidad"
                    operacion.precioMedioConocido -> "Precio medio"
                    else -> "Precio al registrarlo"
                },
                valor = formatearPrecio(operacion.precioUnidad)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FilaDato("Unidades", privado("${formatearUnidades(operacion.totalUnidades)} $simbolo", " $simbolo"))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FilaDato("Fecha", if (operacion.sinFecha()) "Sin fecha" else formatearFecha(operacion.fecha))
            // Comisión y nota, si se indicaron (las operaciones antiguas no las tienen)
            if (operacion.comisionEuros > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaDato("Comisión", privado(formatearEuros(operacion.comisionEuros)))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaDato(if (operacion.esVenta) "Recibido" else "Total pagado", privado(formatearEuros(operacion.importeNeto)))
            }
            operacion.nota?.let {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaDato("Nota", it)
            }
        }
    }
}

@Composable
fun FilaDato(etiqueta: String, valor: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = valor, style = EstilosMonera.valorPar, textAlign = TextAlign.End, modifier = Modifier.padding(start = 16.dp).weight(1f, fill = false))
    }
}
