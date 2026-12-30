package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CampoFecha
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.letraGrande
import com.josemanuel.monera.ui.theme.EstilosMonera
import kotlin.math.abs

/**
 * Elegir un tramo sin arrastrar: dos fechas o uno con nombre. Cada nombre lleva ya su resultado, así que muchas veces
 * ni hace falta abrirlo.
 */
@Composable
fun HojaElegirTramo(
    calculo: CalculoTramo,
    actual: Tramo,
    /** Cuándo se usó la app la vez anterior, si se sabe. */
    ultimaVisita: Long?,
    onCargarHistoricos: suspend (ids: Set<String>, dias: Int) -> Unit,
    onCargarPreciosDia: suspend (ids: Set<String>, instantes: Collection<Long>) -> Unit,
    /** Unas fechas: se ven dentro de toda la historia. */
    onFechas: (Tramo) -> Unit,
    /** Uno con nombre: llena la gráfica. */
    onNombre: (Tramo) -> Unit,
    onCerrar: () -> Unit
) {
    val primera = calculo.primera ?: return
    // Los nombres no se mueven mientras la hoja está abierta, aunque lleguen precios nuevos
    val ahora = remember { calculo.ahora }
    val nombres = remember(primera, ultimaVisita) { tramosConNombre(primera, ahora, ultimaVisita, calculo.principio) }
    val principio = calculo.principio
    val dias = remember(calculo) { calculo.historicoPara(calculo.todo())?.dias }
    LaunchedEffect(dias, calculo.ids) { if (dias != null) onCargarHistoricos(calculo.ids, dias) }
    val instantes = remember(calculo, nombres) { nombres.flatMap { calculo.preciosQuePedir(it.tramo) }.distinct() }
    val listo = dias == null || !calculo.cargando(calculo.todo())
    LaunchedEffect(instantes, listo) { if (listo && instantes.isNotEmpty()) onCargarPreciosDia(calculo.ids, instantes) }

    HojaInferior(titulo = "Elegir un tramo", onCerrar = onCerrar) {
        var desde by rememberSaveable { mutableLongStateOf(maxOf(actual.desde, principio)) }
        var hasta by rememberSaveable { mutableLongStateOf(actual.fin(ahora)) }
        var error by rememberSaveable { mutableStateOf(false) }
        val entre = principio..ahora
        val campos: @Composable (Modifier) -> Unit = { m ->
            CampoFecha("Desde", desde, { desde = it; error = false }, modifier = m, entre = entre)
            CampoFecha("Hasta", hasta, { hasta = it; error = false }, modifier = m, entre = entre)
        }
        if (letraGrande()) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { campos(Modifier) }
        else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { campos(Modifier.weight(1f)) }
        if (error) Text(
            "La segunda fecha no puede ser anterior a la primera.",
            style = EstilosMonera.sub, color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }
        )
        BotonPrincipal(
            "Ver este tramo",
            {
                if (diaLocal(hasta) < diaLocal(desde)) error = true
                else onFechas(Tramo(maxOf(instanteLocal(diaLocal(desde)), principio), finDelDia(hasta).takeIf { it < ahora }))
            },
            icono = null, modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp)
        )
        nombres.forEach { n ->
            Divisor()
            FilaTramo(n, calculo, listo) { onNombre(n.tramo) }
        }
    }
}

@Composable
private fun FilaTramo(n: TramoConNombre, calculo: CalculoTramo, listo: Boolean, onClick: () -> Unit) {
    // Se enseña cuando ya tiene sus precios exactos (o no se han podido pedir): una cifra que cambia sola confunde
    val desglose = remember(calculo, n, listo) { if (listo && !calculo.afinando(n.tramo)) calculo.cuenta(n.tramo).desglose else null }
    val ocultos = LocalImportesOcultos.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val nombre: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            Text(n.nombre, style = EstilosMonera.nombre)
            Text(n.detalle, style = EstilosMonera.sub, color = suave)
        }
    }
    val cifras: @Composable (Alignment.Horizontal) -> Unit = { lado ->
        Column(horizontalAlignment = lado) {
            Resultado(desglose?.resultado)
            if (desglose != null) Text(
                "${verboPuesto(desglose.aportacion, total = false)} ${if (ocultos) "$OCULTO €" else formatearEuros(abs(desglose.aportacion))}",
                style = EstilosMonera.sub.copy(fontFeatureSettings = "tnum"), color = suave, textAlign = TextAlign.End
            )
        }
    }
    val fila = Modifier.fillMaxWidth().clickable(onClickLabel = "Ver este tramo", onClick = onClick).heightIn(min = 60.dp).padding(vertical = 9.dp)
    if (letraGrande()) Column(fila) { nombre(Modifier); cifras(Alignment.Start) }
    else Row(fila, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { nombre(Modifier.weight(1f)); cifras(Alignment.End) }
}
