package com.josemanuel.monera.ui.screens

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
    criptoInicial: Criptomoneda? = null
) {
    val operaciones by viewModel.listaOperaciones.collectAsStateWithLifecycle()
    val estados by viewModel.estados.collectAsStateWithLifecycle()
    val rechazados by viewModel.rechazados.collectAsStateWithLifecycle()
    val carga by viewModel.carga.collectAsStateWithLifecycle()
    ListaOperaciones(
        operaciones, onOperacionClick, onNuevaOperacionClick, onVolver, criptoInicial,
        estados = estados,
        rechazados = rechazados,
        carga = carga,
        onReintentar = { viewModel.reintentar(it) },
        onDescartar = viewModel::descartar
    )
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
