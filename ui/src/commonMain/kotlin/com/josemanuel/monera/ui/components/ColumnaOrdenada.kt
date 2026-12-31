package com.josemanuel.monera.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.Layout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Lo que tarda una pieza en ir a su sitio nuevo. */
private const val CRUCE_MS = 340

/**
 * Una columna cuyas piezas, al cambiar de orden, se deslizan cada una desde su sitio hasta el nuevo: se ve cuál ha subido.
 *
 * Los sitios se cuentan desde arriba de la propia columna. Así, si a la vez cambia de altura lo que hay encima, las piezas van
 * pegadas a su título. `animateItem` de `LazyColumn` los cuenta desde la ventana: las filas se quedaban atrás y lo tapaban.
 */
@Composable
fun ColumnaOrdenada(claves: List<String>, modifier: Modifier = Modifier, pieza: @Composable (clave: String) -> Unit) {
    val quieta = movimientoReducido()
    val fondo = MaterialTheme.colorScheme.background
    val ambito = rememberCoroutineScope()
    val sitios = remember { Sitios() }
    Layout(
        content = {
            for (clave in claves) key(clave) {
                val sitio = remember { sitios.de(clave) }
                // Mientras se cruzan, cada pieza lleva su fondo: la que sube tapa a la otra y los textos no se mezclan
                Box(Modifier.drawBehind { if (sitio.desvio != 0f) drawRect(fondo) }) { pieza(clave) }
            }
        },
        modifier = modifier
    ) { medibles, restricciones ->
        val hechas = medibles.map { it.measure(restricciones.copy(minHeight = 0)) }
        layout(hechas.maxOfOrNull { it.width } ?: restricciones.minWidth, hechas.sumOf { it.height }) {
            sitios.colocar(claves, hechas.map { it.height }, ambito.takeIf { !quieta })
            hechas.forEachIndexed { i, hecha ->
                val sitio = sitios.de(claves[i])
                hecha.placeWithLayer(0, sitio.y, zIndex = if (sitio.sube) 1f else 0f) { translationY = sitio.desvio }
            }
        }
    }
}

/** Dónde va una pieza y cuánto le falta por recorrer. */
private class Sitio {
    var y = 0
    var colocada = false
    var sube = false
    var desvio by mutableFloatStateOf(0f)
    var viaje: Job? = null
}

private class Sitios {
    private val porClave = mutableMapOf<String, Sitio>()
    private var orden = emptyList<String>()

    fun de(clave: String) = porClave.getOrPut(clave, ::Sitio)

    /** Da su sitio a cada pieza. Si ha cambiado el orden y hay [ambito], salen de donde se estuvieran viendo. */
    fun colocar(claves: List<String>, altos: List<Int>, ambito: CoroutineScope?) {
        val cruce = ambito != null && claves != orden
        var y = 0
        claves.forEachIndexed { i, clave ->
            val sitio = de(clave)
            val falta = sitio.y + sitio.desvio - y
            sitio.y = y
            y += altos[i]
            if (cruce) sitio.sube = sitio.colocada && falta > 0
            if (cruce && sitio.colocada && falta != 0f) {
                sitio.desvio = falta
                sitio.viaje?.cancel()
                sitio.viaje = ambito.launch { animate(falta, 0f, animationSpec = tween(CRUCE_MS, easing = Frenada)) { v, _ -> sitio.desvio = v } }
            }
            sitio.colocada = true
        }
        if (claves != orden) {
            // Las que se han ido no vuelven desde donde estaban: aparecen en su sitio
            (porClave.keys - claves.toSet()).forEach { porClave.remove(it)?.viaje?.cancel() }
            orden = claves
        }
    }
}
