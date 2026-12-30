package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.earn.Staking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import com.josemanuel.monera.ui.components.Aviso
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.viewmodel.OperacionViewModel

// La pantalla (ListaOperaciones) es común, en :ui; aquí solo se conecta con el ViewModel de Android.

/** Mis operaciones, leyendo la lista del ViewModel. */
@Composable
fun PantallaPrincipal(
    viewModel: OperacionViewModel,
    onOperacionClick: (String) -> Unit,
    onNuevaOperacionClick: () -> Unit,
    onVolver: (() -> Unit)? = null,
    criptoInicial: Criptomoneda? = null,
    stakings: List<Staking> = emptyList(),
    precioEn: (idCoinGecko: String, instante: Long) -> Double? = { _, _ -> null },
    onAviso: (Aviso) -> Unit = {}
) {
    val operaciones by viewModel.listaOperaciones.collectAsStateWithLifecycle()
    val estados by viewModel.estados.collectAsStateWithLifecycle()
    val rechazados by viewModel.rechazados.collectAsStateWithLifecycle()
    val carga by viewModel.carga.collectAsStateWithLifecycle()
    ListaOperaciones(
        operaciones, onOperacionClick, onNuevaOperacionClick, onVolver, criptoInicial,
        stakings = stakings,
        precioEn = precioEn,
        estados = estados,
        rechazados = rechazados,
        carga = carga,
        onReintentar = { viewModel.reintentar(it) },
        onDescartar = viewModel::descartar,
        onExportar = exportarOperaciones(operaciones, onAviso)
    )
}

/** Pregunta dónde guardar el fichero (Descargas, Drive…) y lo escribe ahí. No hace falta ningún permiso. */
@Composable
private fun exportarOperaciones(operaciones: List<OperacionEntity>, onAviso: (Aviso) -> Unit): () -> Unit {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    val guardar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { destino ->
        if (destino != null) scope.launch {
            val bien = withContext(Dispatchers.IO) {
                runCatching {
                    contexto.contentResolver.openOutputStream(destino, "wt")!!.use { it.write(operacionesEnCsv(operaciones).encodeToByteArray()) }
                }.isSuccess
            }
            onAviso(if (bien) Aviso("Operaciones exportadas") else Aviso("No se ha podido guardar el fichero", esError = true))
        }
    }
    return { guardar.launch(nombreFicheroOperaciones()) }
}

@Preview(showBackground = true)
@Composable
fun ListaOperacionesPreview() {
    MoneraTheme {
        Surface {
            ListaOperaciones(
                operaciones = listOf(
                    OperacionEntity(id = "1", nombreCriptomoneda = "BITCOIN", importeEuros = 100.0, precioUnidad = 50000.0,
                        fecha = 0L, esVenta = false, totalUnidades = 0.002),
                    OperacionEntity(id = "2", nombreCriptomoneda = "ETHEREUM", importeEuros = 40.0, precioUnidad = 2000.0,
                        fecha = 0L, esVenta = true, totalUnidades = 0.02)
                ),
                onOperacionClick = {},
                onNuevaOperacionClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun EstadoVacioPreview() {
    MoneraTheme {
        Surface { EstadoVacio(onNuevaOperacionClick = {}) }
    }
}
