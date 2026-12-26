package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.components.UnaVez
import androidx.compose.material3.HorizontalDivider
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.formatearPorcentaje
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.data.earn.resultadoRetiro
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.ui.components.Aviso
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.CampoEtiquetado
import com.josemanuel.monera.ui.components.CampoFecha
import com.josemanuel.monera.ui.components.CasillaTexto
import com.josemanuel.monera.ui.components.LogoStaking
import com.josemanuel.monera.ui.components.diasEntre
import com.josemanuel.monera.ui.components.formatearDia
import kotlinx.coroutines.launch

/** Detalle de una posición en staking. Desde aquí se marca como retirada. */
@Composable
fun DetalleStakingScreen(
    staking: Staking?,
    precios: PreciosEarn,
    onVolver: () -> Unit,
    onRetirar: (fecha: Long, recibida: Double?, devolver: Boolean) -> Unit,
    onEliminar: () -> Unit,
    onAviso: (Aviso) -> Unit,
    onAvisar: (() -> Unit)? = null
) {
    var hojaRetirada by rememberSaveable { mutableStateOf(false) }
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            BarraSuperior(
                titulo = staking?.nombre ?: "Staking",
                onVolver = onVolver,
                acciones = {
                    if (staking != null) {
                        IconButton(onClick = { confirmarBorrado = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar staking")
                        }
                    }
                }
            )
            if (staking == null) return@Column

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    // Mismo margen que el botón de abajo
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    LogoStaking(staking = staking, tamano = 48.dp)
                    Column(modifier = Modifier.padding(start = 14.dp)) {
                        Text(
                            text = if (staking.activo) precios.valor(staking)?.let { privado(formatearEuros(it)) } ?: "—" else "Retirado",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = privado("${formatearUnidades(staking.cantidad)} ${staking.simbolo}", "") + " en staking",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // Abre «Nueva alerta» con este staking ya elegido
                if (staking.activo && onAvisar != null) {
                    BotonPrincipal(
                        texto = "Avisarme de este precio",
                        onClick = onAvisar,
                        icono = IconosMonera.Campana,
                        secundario = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                    )
                }
                Spacer16()
                // Los datos en una tarjeta, como el detalle de una operación
                Panel {
                    Column {
                        val filas = buildList {
                            if (staking.tipo == TipoStaking.SUBNET) {
                                add("Subnet" to "${staking.netuid} · ${staking.nombreSubnet ?: "sin nombre"}")
                                precios.precio(staking)?.let { add("Precio de 1 ${staking.simbolo}" to formatearPrecio(it)) }
                                staking.taoAportados?.let { add("TAO que aportaste" to privado("${formatearUnidades(it)} TAO", "")) }
                            } else {
                                add("Plataforma" to (staking.plataforma ?: "Sin indicar"))
                            }
                            val hasta = staking.fechaRetiro ?: ahoraMs()
                            add("Desde" to "${formatearDia(staking.fechaInicio)} · ${diasEntre(staking.fechaInicio, hasta)} días")
                            if (staking.salidaCartera > 0) {
                                add(
                                    "Salió de tu cartera" to
                                        privado("${formatearUnidades(staking.salidaCartera)} ${staking.criptoCartera?.simbolo.orEmpty()}", "")
                                )
                            }
                        }
                        filas.forEachIndexed { i, (etiqueta, valor) ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            FilaDato(etiqueta, valor)
                        }
                    }
                }
                if (!staking.activo) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Retirado el ${formatearDia(staking.fechaRetiro ?: 0L)}", fontWeight = FontWeight.Bold)
                            staking.cantidadRecibida?.let {
                                Text("Recibiste " + privado("${formatearUnidades(it)} ${staking.criptoCartera?.simbolo.orEmpty()}", ""))
                            }
                            staking.resultadoRetiro()?.let { (unidades, porcentaje) ->
                                val cambio = porcentaje?.let { " (${formatearPorcentaje(it)})" }.orEmpty()
                                Text("Resultado · " + privado("${formatearUnidades(unidades)} ${staking.criptoCartera?.simbolo.orEmpty()}", "") + cambio)
                            }
                            Text(if (staking.devueltoACartera) "Volvió a tu cartera" else "No volvió a tu cartera")
                        }
                    }
                }
            }
        }

        if (staking?.activo == true) {
            BotonInferior(
                texto = "Marcar como retirado",
                onClick = { hojaRetirada = true },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (hojaRetirada && staking != null) {
        HojaRetirada(
            staking = staking,
            onCerrar = { hojaRetirada = false },
            onConfirmar = { fecha, recibida, devolver ->
                hojaRetirada = false
                onRetirar(fecha, recibida, devolver)
            },
            onAviso = onAviso
        )
    }

    if (confirmarBorrado && staking != null) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Eliminar este staking?") },
            text = { Text("Se borra el registro de ${staking.nombre}. Si lo sacaste de tu cartera, vuelve a contar en ella.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarBorrado = false
                    onEliminar()
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Spacer16() = Box(modifier = Modifier.padding(top = 10.dp))

/** Hoja «Marcar como retirado»: la fecha es obligatoria (hoy por defecto); lo recibido, opcional. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaRetirada(
    staking: Staking,
    onCerrar: () -> Unit,
    onConfirmar: (fecha: Long, recibida: Double?, devolver: Boolean) -> Unit,
    onAviso: (Aviso) -> Unit
) {
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val alcance = rememberCoroutineScope()
    var fecha by rememberSaveable { mutableLongStateOf(ahoraMs()) }
    var recibida by rememberSaveable { mutableStateOf("") }
    var devolver by rememberSaveable { mutableStateOf(true) }
    val alConfirmar = remember { UnaVez() }
    val simboloRecibido = staking.criptoCartera?.simbolo.orEmpty()

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = estadoHoja,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Marcar como retirado", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "Cuando ya esté libre en tu cartera",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CampoFecha(etiqueta = "¿Qué día lo retiraste?", fecha = fecha, onFecha = { fecha = it }, hoyConNombre = true)
                CampoEtiquetado(
                    etiqueta = "Cantidad recibida (opcional)",
                    valor = recibida,
                    onValorChange = { recibida = it },
                    sufijo = simboloRecibido,
                    numerico = true,
                    pista = if (staking.tipo == TipoStaking.SUBNET) "Los TAO que recibiste al sacar tus ${staking.simbolo}."
                    else "Si recibiste recompensas, pon el total."
                )
                ElegirLectura(recibida) { recibida = it }
                CasillaTexto(
                    texto = "Devolver los $simboloRecibido a mi cartera",
                    marcada = devolver,
                    onCambio = { devolver = it }
                )
            }
            BotonInferior(
                texto = "Confirmar retirada",
                onClick = {
                    val numero = leerNumero(recibida)
                    if (recibida.isNotBlank() && (numero == null || numero <= 0)) {
                        onAviso(Aviso("Revisa la cantidad recibida", esError = true))
                    } else if (fecha < staking.fechaInicio) {
                        onAviso(Aviso("La fecha es anterior al inicio del staking", esError = true))
                    } else alConfirmar.hacer {
                        alcance.launch { estadoHoja.hide() }.invokeOnCompletion { onConfirmar(fecha, numero, devolver) }
                    }
                }
            )
        }
    }
}
