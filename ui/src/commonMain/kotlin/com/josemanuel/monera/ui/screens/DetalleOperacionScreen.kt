package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.components.letraGrande
import com.josemanuel.monera.ui.components.MonedaCargando
import com.josemanuel.monera.ui.components.DialogoMonera
import com.josemanuel.monera.ui.components.formatearDia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.sinFecha
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.theme.EstilosMonera
import androidx.compose.ui.text.style.TextAlign

@Composable
fun DetalleOperacion(
    /** La operación; null mientras se carga. */
    operacion: OperacionEntity?,
    onVolver: () -> Unit,
    onEditar: (String) -> Unit,
    onEliminar: (OperacionEntity) -> Unit,
    /** Error al cargarla, en lugar de la operación. */
    error: String? = null
) {
    var mostrarDialogo by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        when {
            error != null -> {
                Text(text = error, color = MaterialTheme.colorScheme.error)
            }

            operacion == null -> {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    MonedaCargando()
                }
            }

            else -> {
                val op = operacion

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

                    BotonPrincipal(
                        texto = "Eliminar",
                        onClick = { mostrarDialogo = true },
                        icono = Icons.Default.Delete,
                        peligroso = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (mostrarDialogo) {
                    DialogoMonera(
                        titulo = "¿Eliminar operación?",
                        texto = "Se borrará ${if (op.esSaldoInicial) "el saldo inicial" else if (op.esVenta) "la venta" else "la compra"} de " +
                            "${formatearUnidades(op.totalUnidades)} ${buscarCripto(op.nombreCriptomoneda)?.simbolo ?: ""}" +
                            "${if (op.sinFecha()) "" else " del ${formatearDia(op.fecha)}"}.",
                        confirmar = "Eliminar",
                        onConfirmar = {
                            mostrarDialogo = false
                            onEliminar(op)
                            onVolver()
                        },
                        onCerrar = { mostrarDialogo = false },
                        peligroso = true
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
                privado(formatearEuros(operacion.importeNeto))
            },
            style = EstilosMonera.cifra,
            textAlign = TextAlign.Center
        )
        if (operacion.comisionEuros > 0) Text(
            "${if (operacion.esVenta) "Descontada" else "Incluye"} una comisión de ${privado(formatearEuros(operacion.comisionEuros)).replace(' ', '\u00A0')}",
            style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Text(
            text = if (operacion.esSaldoInicial) {
                "Te costó ${privado(formatearEuros(operacion.importeEuros))}"
            } else {
                privado("${formatearUnidades(operacion.totalUnidades)} $simbolo", " $simbolo")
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
            FilaDato("Fecha", if (operacion.sinFecha()) "Sin fecha" else formatearDia(operacion.fecha))
            operacion.nota?.let {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaDato("Nota", it)
            }
        }
    }
}

@Composable
fun FilaDato(etiqueta: String, valor: String) {
    // Con la letra grande, el dato va debajo de su nombre para no partir los importes
    if (letraGrande()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Text(text = etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = valor, style = EstilosMonera.valorPar)
        }
        return
    }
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
