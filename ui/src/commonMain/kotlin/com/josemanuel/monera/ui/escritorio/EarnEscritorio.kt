package com.josemanuel.monera.ui.escritorio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.posiciones
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.LogoStaking
import com.josemanuel.monera.ui.components.diasEntre
import com.josemanuel.monera.ui.components.formatearDia
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.screens.GrupoEarn
import com.josemanuel.monera.ui.screens.RepartoPatrimonio
import com.josemanuel.monera.ui.screens.agruparPorCripto
import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.ui.screens.formatearCantidad
import com.josemanuel.monera.ui.screens.formatearEuros
import com.josemanuel.monera.ui.screens.formatearPorcentajeCorto
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.fondoDestacado

/** Earn en ordenador: cuánto tienes en staking y qué parte es de tu patrimonio, y debajo las posiciones en tablas. */
@Composable
fun EarnEscritorio(
    stakings: List<Staking>,
    precios: PreciosEarn,
    valoracion: ValoracionCartera,
    onStaking: (Staking) -> Unit,
    onNuevo: () -> Unit,
    onContacto: () -> Unit,
    onCripto: (Criptomoneda) -> Unit
) {
    val activos = stakings.filter { it.activo }
    val retirados = stakings.filter { !it.activo }
    val total = valoracion.valorEarn
    val parcial = !valoracion.earnCompleto
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    var pestana by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().fondoDestacado(RectangleShape, invertido = true).padding(start = MARGEN, end = MARGEN, top = 24.dp, bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(if (parcial) "En staking, con precios por llegar" else "En staking tienes", style = EstilosMonera.nombre)
                    Text(if (parcial && total <= 0) "—" else privado(formatearEuros(total)), style = EstilosMonera.cifra.copy(fontSize = 60.sp, lineHeight = 68.sp, letterSpacing = (-2.4).sp), maxLines = 1)
                    if (!parcial && total > 0 && valoracion.total > 0) {
                        Text("El ${formatearPorcentajeCorto(total / valoracion.total * 100)} de tu patrimonio", style = MaterialTheme.typography.bodyLarge, color = suave)
                    }
                }
                BotonCompacto("Nuevo staking", null, onNuevo)
            }
            if (!parcial && total > 0) Column(Modifier.padding(top = 22.dp)) { RepartoPatrimonio(total, valoracion.total) }
        }
        Column(Modifier.padding(start = MARGEN - SANGRIA_FILA, end = MARGEN - SANGRIA_FILA, top = 26.dp, bottom = 48.dp)) {
            val sangria = Modifier.padding(horizontal = SANGRIA_FILA)
            Opciones(listOf("Activas, ${activos.size}", "Retiradas, ${retirados.size}"), pestana, { pestana = it }, sangria.padding(bottom = 14.dp))
            val lista = if (pestana == 0) activos else retirados
            if (lista.isEmpty()) TextoVacio(
                if (pestana == 0) "Apunta lo que tienes en staking (SOL, HBAR, TAO en una subnet…) y se sumará a tu cartera."
                else "Aún no has retirado ningún staking.",
                sangria.padding(vertical = 8.dp)
            ) else TablaStaking(lista, precios, activas = pestana == 0, onStaking)

            val grupos = agruparPorCripto(activos, precios, valoracion.posiciones)
            if (pestana == 0 && grupos.isNotEmpty()) {
                TituloSeccion("Disponible y en staking, por cripto", sangria.padding(top = 34.dp))
                Tabla(
                    listOf<Columna<GrupoEarn>>(
                        Columna("Cripto", valor = { it.cripto.nombre }) { CeldaActivo(it.cripto, it.cripto.nombre, it.cripto.simbolo) },
                        Columna("Disponible", 150.dp, valor = { it.disponible }) { Cifra(privado(formatearEuros(it.disponible))) },
                        Columna("En staking", 150.dp, valor = { it.enStaking }) { Cifra(privado(formatearEuros(it.enStaking))) },
                        Columna("Total", 150.dp, valor = { it.total }) { Cifra(privado(formatearEuros(it.total))) }
                    ),
                    grupos, recordarOrden("Total")
                ) { onCripto(it.cripto) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = sangria.padding(top = 26.dp)) {
                Text("¿Falta tu staking?", style = MaterialTheme.typography.bodyMedium, color = suave)
                EnlaceAccion("Pídeme que lo añada", onContacto)
            }
        }
    }
}

@Composable
private fun TablaStaking(lista: List<Staking>, precios: PreciosEarn, activas: Boolean, onStaking: (Staking) -> Unit) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val columnas = buildList<Columna<Staking>> {
        add(Columna("Posición", valor = { it.nombre.lowercase() }) { s ->
            CeldaNombre({ LogoStaking(s, 34.dp) }, s.nombre, if (s.tipo == TipoStaking.SUBNET) "Subnet ${s.netuid}" else s.plataforma ?: "Staking")
        })
        add(Columna("Desde", 124.dp, izquierda = true, valor = { it.fechaInicio }) { Text(formatearDia(it.fechaInicio), style = MaterialTheme.typography.bodyMedium, maxLines = 1) })
        if (activas) add(Columna("Días", 72.dp, desde = 640.dp, valor = { diasEntre(it.fechaInicio, ahoraMs()) }) { Cifra(diasEntre(it.fechaInicio, ahoraMs()).toString(), suave) })
        else add(Columna("Retirado", 124.dp, izquierda = true, valor = { it.fechaRetiro }) { Text(it.fechaRetiro?.let { f -> formatearDia(f) } ?: "—", style = MaterialTheme.typography.bodyMedium, maxLines = 1) })
        add(Columna("Cantidad", 170.dp, valor = { it.cantidad }) { Cifra(privado("${formatearCantidad(it.cantidad)} ${it.simbolo}", "")) })
        if (activas) add(Columna("Valor", 130.dp, valor = { precios.valor(it) }) { Cifra(precios.valor(it)?.let { v -> privado(formatearEuros(v)) } ?: "—") })
    }
    Tabla(columnas, lista, recordarOrden(if (activas) "Valor" else "Retirado"), onFila = onStaking)
}
