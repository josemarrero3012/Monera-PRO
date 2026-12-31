package com.josemanuel.monera.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.DesgloseVariacion
import com.josemanuel.monera.data.LineaTramo
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.data.conFechaDeCuenta
import com.josemanuel.monera.data.earn.PosicionConEarn
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.CifraRodante
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.Opciones
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.components.letraGrande
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.components.privado
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.EstadoPreciosDia
import com.josemanuel.monera.viewmodel.MercadoUiState

/** Tu cuenta con una criptomoneda, del tramo que se miraba en Cartera o de siempre, y lo que ha dado cada operación. */
@Immutable
class VistaCripto internal constructor(
    val cripto: Criptomoneda,
    val tramo: Tramo,
    /** null mientras llegan los precios o si no se puede saber. */
    val cuenta: DesgloseVariacion?,
    val palabras: PalabrasCuenta,
    val lineas: List<LineaTramo>,
    val cargando: Boolean,
    val saldoEnganoso: String?,
    /** El tramo de Cartera y «Todo», para pasar de uno a otro; vacío si se mira la cuenta entera y no hay otra. */
    val opciones: List<String>,
    val elegida: Int,
    val onElegir: (Int) -> Unit
)

/**
 * [estado] es el tramo de Cartera cuando se llega desde allí; desde otro sitio (Mercado, una alerta), la cuenta entera.
 * Las cifras son las de su fila en Cartera: las hace el mismo motor con las mismas operaciones.
 */
@Composable
fun recordarVistaCripto(
    cripto: Criptomoneda,
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    estadoMercado: MercadoUiState,
    historicos: Map<String, EstadoHistorico>,
    onCargarHistoricos: suspend (ids: Set<String>, dias: Int) -> Unit,
    preciosDia: Map<Long, EstadoPreciosDia>,
    onCargarPreciosDia: suspend (ids: Set<String>, instantes: Collection<Long>) -> Unit,
    estado: EstadoTramo?
): VistaCripto {
    val ocultos = LocalImportesOcultos.current
    val calculo = recordarCalculo(operaciones, stakings, preciosEarn, estadoMercado, historicos, preciosDia)
    val hayTramo = estado != null && estado.acotado
    var entera by rememberSaveable(hayTramo) { mutableStateOf(!hayTramo) }
    val delTramo = if (hayTramo) estado.tramo(calculo) else calculo.todo()
    val tramo = if (entera) calculo.todo() else delTramo
    val primera = remember(cripto, operaciones, stakings) {
        (operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto }.map { it.conFechaDeCuenta().fecha } +
            stakings.filter { it.criptoCartera == cripto }.map { it.fechaInicio }).minOrNull()
    }
    val exito = estadoMercado as? MercadoUiState.Exito
    val dias = remember(calculo, tramo) { calculo.historicoPara(tramo)?.dias }
    LaunchedEffect(dias, calculo.ids, exito?.actualizado, LocalRecarga.current.revision) {
        if (dias != null && primera != null) onCargarHistoricos(calculo.ids, dias)
    }
    CargarPreciosDelTramo(calculo, tramo, exito != null && primera != null && !entera, onCargarPreciosDia)

    val cargando = exito != null && primera != null && calculo.cargando(tramo)
    val (cuenta, lineas) = remember(calculo, tramo, cargando, cripto) {
        if (exito == null || primera == null) null to emptyList()
        else {
            // Mientras llegan los históricos, la cuenta de siempre ya se sabe por las operaciones
            val cartera = if (cargando) GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, entera) else calculo.cuenta(tramo)
            calculo.cuentaDe(cripto, tramo, cartera) to calculo.lineas(tramo, cripto, cartera)
        }
    }
    val ahora = calculo.ahora
    fun palabras(t: Tramo, desde: Long, total: Boolean, d: DesgloseVariacion?) = palabrasDe(
        t.copy(desde = desde), d ?: DesgloseVariacion(0.0, 0.0, 0.0, t.desde, t.fin(ahora), 0.0), desdeCero = primera == null || t.desde <= primera, ahora, total
    )
    // Con la letra grande las dos fechas no caben en el botón, y ya se leen en la cuenta
    val nombre = if (!hayTramo) null else if (letraGrande()) "Este tramo" else estado.periodo?.takeIf { estado.elegido == null }?.etiqueta ?: palabras(delTramo, delTramo.desde, false, null).tramo
    return VistaCripto(
        cripto, tramo, cuenta,
        if (entera) palabras(tramo, primera ?: ahora, true, cuenta) else palabras(tramo, tramo.desde, false, cuenta),
        lineas, cargando && cuenta == null,
        cuenta?.let { d -> saldoEnganoso(d) { if (ocultos) "$OCULTO €" else formatearEuros(it) } },
        opciones = if (nombre == null) emptyList() else listOf(nombre, "Todo"),
        elegida = if (entera) 1 else 0, onElegir = { entera = it == 1 }
    )
}

/** Lo que vale lo que tienes (o tenías al terminar el tramo), escrito; «—» si no se sabe. */
@Composable
internal fun VistaCripto.valor(posicion: PosicionConEarn, moneda: MonedaMercado?): String {
    val valor = cuenta?.final ?: moneda?.takeIf { palabras.ahora }?.let { MotorFinanciero.producto(posicion.total, it.precioActual) } ?: return "—"
    return privado(formatearValor(valor))
}

/** Por qué no se ve la cuenta. */
internal fun VistaCripto.sinCuenta(moneda: MonedaMercado?): String = when {
    moneda == null -> "Sin su precio no se puede saber lo que has ganado"
    cargando -> "Cargando el histórico…"
    palabras.total -> "Falta una compra o su precio para saber lo que has ganado"
    else -> "Sin precios de este tramo"
}

/** Tu cuenta con ella, en el móvil: lo primero de la pantalla, igual que en Cartera. */
@Composable
internal fun TarjetaCuentaCripto(vista: VistaCripto, posicion: PosicionConEarn, moneda: MonedaMercado?, conSubnets: Boolean) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val cuenta = vista.cuenta
    TarjetaDestacada(relleno = PaddingValues(start = 20.dp, end = 20.dp, top = 13.dp, bottom = 14.dp)) {
        TituloConOjo(vista.palabras.final)
        CifraRodante(vista.valor(posicion, moneda))
        if (vista.palabras.ahora) Text(
            privado("${formatearCantidad(posicion.total)} ${vista.cripto.simbolo}", "") + if (conSubnets) ", más lo que está en subnets" else "",
            style = EstilosMonera.sub, color = suave
        )
        if (cuenta != null) CuentaConPila(vista.palabras, cuenta, alInstante = false, modifier = Modifier.padding(top = 6.dp))
        else Text(vista.sinCuenta(moneda), style = EstilosMonera.sub, color = suave, modifier = Modifier.padding(top = 6.dp))
        FraseDeLaCuenta(vista.saldoEnganoso, Modifier.padding(top = 8.dp))
        if (vista.opciones.isNotEmpty()) Opciones(vista.opciones, vista.elegida, vista.onElegir, Modifier.padding(top = 12.dp))
    }
}

/** Lo que tienes de ella, con sus unidades, su precio medio y lo que está en staking. */
@Composable
internal fun datosDePosicion(posicion: PosicionConEarn, cripto: Criptomoneda, conCuenta: Boolean, stakings: List<Staking>): List<Pair<String, String>> {
    val faltaCompra = posicion.coste.ventaSinCompra != null || (posicion.total > 0 && !posicion.costeConocido)
    return buildList {
        posicion.costeMedio?.takeIf { posicion.total > 0 }?.let { add("Precio medio de compra" to privado(formatearPrecio(it))) }
        if (faltaCompra) add((if (conCuenta) "Precio medio de compra" else "Lo que has ganado") to "Falta una compra o su precio")
        val subnets = stakings.filter { it.activo && it.criptoCartera == cripto && it.tipo == TipoStaking.SUBNET }
        if (posicion.enEarn > 0) add(EN_STAKING to privado("${formatearCantidad(posicion.enEarn)} ${cripto.simbolo}", ""))
        else if (subnets.isNotEmpty()) add(EN_STAKING to subnets.joinToString(", ") { it.nombre })
    }
}

internal const val EN_STAKING = "En staking"

@Composable
internal fun textoDeLaSuma(vista: VistaCripto): String {
    val d = vista.cuenta ?: return "Verás lo que ha dado cada una cuando estén sus precios."
    if (vista.lineas.isEmpty()) return "No hay operaciones en este tramo."
    val suma = if (LocalImportesOcultos.current) "$OCULTO €" else eurosConSigno(d.alCentimo().resultado)
    return if (vista.lineas.size == 1) "Lo que ha dado: $suma." else "Cuánto ha dado cada una. Juntas suman $suma."
}

/** Qué años están abiertos: todos si son pocas operaciones; si no, el último. */
@Composable
internal fun recordarGruposAbiertos(vista: VistaCripto): Pair<(Int, GrupoLineas) -> Boolean, (GrupoLineas) -> Unit> {
    val pocas = vista.lineas.size <= 12
    var cambiados by rememberSaveable(vista.tramo.desde, vista.tramo.hasta, pocas) { mutableStateOf("") }
    val lista = cambiados.split('|')
    return Pair(
        { i, g -> (pocas || i == 0) != (g.titulo in lista) },
        { g -> cambiados = (if (g.titulo in lista) lista - g.titulo else lista + g.titulo).filter { it.isNotEmpty() }.joinToString("|") }
    )
}

/** Lo que ha dado cada operación, por años, en el móvil. Al tocar una se abre. */
@Composable
internal fun OperacionPorOperacion(vista: VistaCripto, onOperacion: (String) -> Unit, onHistorial: (() -> Unit)?) {
    TituloBloque("Operación por operación", accion = onHistorial?.let { { EnlaceAccion("Operaciones", it) } })
    Text(
        textoDeLaSuma(vista), style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 3.dp).padding(bottom = 4.dp)
    )
    val grupos = remember(vista.lineas) { gruposDe(vista.lineas) }
    val (abierto, cambiar) = recordarGruposAbiertos(vista)
    grupos.forEachIndexed { i, g ->
        val esta = abierto(i, g)
        CabeceraGrupo(g, esta, { cambiar(g) }, Modifier.padding(horizontal = 3.dp))
        AnimatedVisibility(esta, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                g.lineas.forEach { l ->
                    FilaLinea(l, vista, onClick = l.operacion?.let { { onOperacion(it.id) } })
                    if (l !== g.lineas.last()) Divisor(Modifier.padding(horizontal = 3.dp))
                }
            }
        }
    }
}

/** «2026» y lo que han dado sus operaciones; se puede plegar. */
@Composable
internal fun CabeceraGrupo(grupo: GrupoLineas, abierto: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, dentro: PaddingValues = PaddingValues(0.dp)) {
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Medidas.radioPieza))
            .clickable(onClickLabel = if (abierto) "Ocultar" else "Mostrar", onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(dentro)
            .semantics { heading() }
    ) {
        Text(grupo.titulo, style = EstilosMonera.nombre)
        Icon(
            if (abierto) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.weight(1f))
        Resultado(grupo.ganado)
    }
}

@Composable
private fun FilaLinea(l: LineaTramo, vista: VistaCripto, onClick: (() -> Unit)?) {
    val texto = textoDeLinea(l, vista.cripto, vista.cuenta?.inicial ?: 0.0, LocalImportesOcultos.current)
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val sub = EstilosMonera.sub.copy(fontFeatureSettings = "tnum")
    val lado: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            Text(listOfNotNull(texto.que, texto.importe).joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
            Text(listOfNotNull(texto.cuando, texto.precio?.let { "a $it" } ?: texto.unidades).joinToString(" · "), style = sub, color = suave)
            if (texto.queda != null) Text(texto.queda, style = sub, color = suave)
            if (l.sinCompra) Text("Falta su compra", style = sub, color = suave)
            if (texto.nota != null) Text(texto.nota, style = sub, color = suave, maxLines = 2)
        }
    }
    val cifras: @Composable (Alignment.Horizontal) -> Unit = { a ->
        Column(horizontalAlignment = a) {
            Resultado(l.ganado)
            l.rentabilidad?.let { Text(porcentajeConSigno(it), style = sub, color = suave) }
        }
    }
    val fila = Modifier.fillMaxWidth().clip(RoundedCornerShape(Medidas.radioPieza))
        .then(if (onClick != null) Modifier.clickable(onClickLabel = "Abrir la operación", onClick = onClick) else Modifier.semantics(mergeDescendants = true) {})
        .padding(horizontal = 3.dp, vertical = 10.dp)
    if (letraGrande()) Column(fila) { lado(Modifier); cifras(Alignment.Start) }
    else Row(fila, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { lado(Modifier.weight(1f)); cifras(Alignment.End) }
}
