package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DatosAlertas
import com.josemanuel.monera.data.alertas.DireccionAlerta
import com.josemanuel.monera.data.alertas.EnvioAviso
import com.josemanuel.monera.data.alertas.EstadoAlerta
import com.josemanuel.monera.data.alertas.TipoAlerta
import com.josemanuel.monera.data.alertas.UmbralesAlerta
import com.josemanuel.monera.data.DECIMAL_CERO
import com.josemanuel.monera.data.Decimal
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.decimalesUsados
import com.josemanuel.monera.data.doble
import com.josemanuel.monera.data.redondearArriba
import com.josemanuel.monera.data.textoPlano
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LocalImportesOcultos
import com.josemanuel.monera.ui.components.LogoSubnet
import com.josemanuel.monera.ui.components.Panel
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.TituloBloque
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.coloresMonera


/**
 * Mis alertas: las que vigilan ahora (con su interruptor) y las que ya avisaron.
 * El backend las revisa cada 5 minutos, también con la app cerrada.
 */
@Composable
fun AlertasScreen(
    alertas: List<Alerta>,
    datos: DatosAlertas,
    onVolver: () -> Unit,
    onNueva: () -> Unit,
    onActivar: (id: String, activa: Boolean) -> Unit,
    onEliminar: (Alerta) -> Unit,
    /** Lo que pide cada sistema para avisar con la app cerrada (en Android, el permiso de notificaciones). */
    permisoAvisos: @Composable () -> Unit = {},
    /** Alerta que se abre al entrar (la del aviso que se ha tocado); si ya no existe, se dice. */
    alertaInicial: String? = null,
    onAlertaInicialVista: () -> Unit = {}
) {
    val margen = margenPantalla()
    val activas = alertas.filter { it.estado == EstadoAlerta.ACTIVA || it.estado == EstadoAlerta.PAUSADA }
    val avisadas = alertas.filter { it.estado == EstadoAlerta.DISPARADA || it.estado == EstadoAlerta.AVISADA }
    val vigilando = alertas.count { it.vigilando }
    var elegida by remember { mutableStateOf<Alerta?>(null) }
    var alertaYaNoExiste by remember { mutableStateOf(false) }
    val alertasActuales by rememberUpdatedState(alertas)
    // La del aviso tocado: se espera un poco a que lleguen las alertas antes de decir que ya no existe
    LaunchedEffect(alertaInicial) {
        val id = alertaInicial?.takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        val encontrada = withTimeoutOrNull(3_000) {
            snapshotFlow { alertasActuales.find { it.id == id } }.filterNotNull().first()
        }
        if (encontrada != null) elegida = encontrada else alertaYaNoExiste = true
        onAlertaInicialVista()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Mis alertas", onVolver = onVolver)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = margen)
        ) {
            TarjetaDestacada {
                Text("Vigilando ahora", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(vigilando.toString(), style = EstilosMonera.cifra)
                    Text(
                        text = if (vigilando == 1) "alerta activa" else "alertas activas",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 10.dp, bottom = 9.dp)
                    )
                }
                Text(
                    "Se revisan cada 5 min, también con la app cerrada",
                    style = EstilosMonera.sub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (alertas.isEmpty()) {
                Text(
                    text = "Aún no tienes alertas. Crea una para que Monera te avise de un precio, de tu precio medio, " +
                        "del valor de tu cartera o de un staking.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 22.dp, start = 3.dp, end = 3.dp)
                )
            }

            if (activas.isNotEmpty()) {
                TituloBloque(texto = "Activas")
                Panel {
                    activas.forEachIndexed { i, alerta ->
                        if (i > 0) Divisor()
                        FilaAlerta(
                            alerta = alerta,
                            datos = datos,
                            onClick = { elegida = alerta },
                            interruptor = { onActivar(alerta.id, it) }
                        )
                    }
                }
            }

            if (avisadas.isNotEmpty()) {
                TituloBloque(texto = "Ya avisadas")
                Panel {
                    avisadas.forEachIndexed { i, alerta ->
                        if (i > 0) Divisor()
                        FilaAlerta(alerta = alerta, datos = datos, onClick = { elegida = alerta })
                    }
                }
            }

            Text(
                text = "Precios: Powered by CoinGecko",
                style = EstilosMonera.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 3.dp, top = 14.dp, bottom = 16.dp)
            )
        }
        PieAcciones {
            BotonPrincipal(texto = "Nueva alerta", onClick = onNueva, modifier = Modifier.weight(1f))
        }
    }

    if (alertaYaNoExiste) {
        HojaInferior(titulo = "Esta alerta ya no existe", onCerrar = { alertaYaNoExiste = false }) {
            Text(
                text = "Se borró después de avisarte. Aquí tienes las que sigues teniendo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 18.dp)
            )
        }
    }

    elegida?.let { alerta ->
        HojaInferior(titulo = tituloAlerta(alerta), onCerrar = { elegida = null }) {
            Text(
                text = detalleAlerta(alerta, datos.valorActual(alerta), LocalImportesOcultos.current),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 18.dp)
            )
            BotonPrincipal(
                texto = if (alerta.vigilando) "Pausar" else "Activar de nuevo",
                icono = null,
                onClick = {
                    onActivar(alerta.id, !alerta.vigilando)
                    elegida = null
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            BotonPrincipal(
                texto = "Borrar alerta",
                icono = null,
                secundario = true,
                onClick = {
                    onEliminar(alerta)
                    elegida = null
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (alertas.isNotEmpty()) permisoAvisos()
}

@Composable
private fun FilaAlerta(
    alerta: Alerta,
    datos: DatosAlertas,
    onClick: () -> Unit,
    interruptor: ((Boolean) -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        LogoAlerta(alerta, 40.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 8.dp)
        ) {
            Text(tituloAlerta(alerta), style = EstilosMonera.nombre, maxLines = 2)
            Text(
                text = detalleAlerta(alerta, datos.valorActual(alerta), LocalImportesOcultos.current),
                style = EstilosMonera.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (interruptor != null) {
            Switch(
                checked = alerta.estado == EstadoAlerta.ACTIVA,
                onCheckedChange = interruptor,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = coloresMonera.botonNaranja,
                    checkedThumbColor = coloresMonera.sobreBotonNaranja
                )
            )
        }
    }
}

/** Logo de la moneda vigilada; «€» en las de cartera. */
@Composable
internal fun LogoAlerta(alerta: Alerta, tamano: Dp) {
    val cripto = alerta.cripto?.let { Criptomoneda.desdeNombreGuardado(it) }
        ?: alerta.moneda?.let { Criptomoneda.desdeIdCoinGecko(it) }
    when {
        alerta.tipo == TipoAlerta.CARTERA -> LetraLogo("€", tamano)
        alerta.netuid != null -> LogoSubnet(netuid = alerta.netuid, tamano = tamano)
        cripto != null -> LogoCripto(cripto = cripto, tamano = tamano)
        else -> LetraLogo(alerta.nombre.take(1).ifEmpty { "?" }, tamano)
    }
}

@Composable
internal fun LetraLogo(texto: String, tamano: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        Text(texto, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
    }
}

/* ───────────────────────── Textos ───────────────────────── */

/** Importe de un umbral: «60.000 €» si es redondo; si no, con los decimales de un precio. */
fun formatearUmbral(valor: Decimal): String =
    when {
        valor.decimalesUsados() <= 0 -> formatearNumero(valor.doble(), 0) + " €"
        valor.decimalesUsados() <= 2 -> formatearEuros(valor.doble())
        else -> formatearPrecio(valor.doble())
    }

fun formatearPorcentajeAlerta(valor: Decimal): String =
    valor.textoPlano().replace('.', ',') + " %"

/** «Bitcoin supera 60.000 €», «Ethereum cae un 5 %», «Mi cartera alcanza 20.000 €»… */
fun tituloAlerta(a: Alerta): String {
    val arriba = a.direccion == DireccionAlerta.ARRIBA
    return when (a.tipo) {
        TipoAlerta.PRECIO -> "${a.nombre} ${if (arriba) "supera" else "baja de"} ${formatearUmbral(a.umbral)}"
        TipoAlerta.VARIACION -> "${a.nombre} ${if (arriba) "sube" else "cae"} un ${a.porcentaje?.let(::formatearPorcentajeAlerta) ?: ""}"
        TipoAlerta.PRECIO_MEDIO -> "${a.nombre} llega a mi precio medio"
        TipoAlerta.STAKING -> "Staking ${a.nombre} vale ${formatearUmbral(a.objetivo ?: a.umbral)}"
        TipoAlerta.CARTERA -> "Mi cartera ${if (arriba) "alcanza" else "baja de"} ${formatearUmbral(a.objetivo ?: a.umbral)}"
    }
}

/** Qué pasó con la notificación del último aviso; null en avisos de antes de guardarlo. */
fun textoEnvio(a: Alerta): String? = when (a.envio) {
    EnvioAviso.ENVIADO -> a.envioMoviles?.takeIf { it > 1 }?.let { "enviado a $it móviles" } ?: "enviado"
    EnvioAviso.SIN_CONFIRMAR -> "envío sin confirmar"
    EnvioAviso.FALLIDO -> "no se pudo enviar"
    EnvioAviso.SIN_DISPOSITIVO -> "sin móviles con avisos"
    null -> null
}

/** Línea de debajo: dónde está ahora, cuánto falta o cuándo avisó. */
fun detalleAlerta(a: Alerta, actual: Double?, ocultos: Boolean = false, ahora: Long = ahoraMs()): String {
    a.ultimoAviso?.takeIf { !a.vigilando || a.estado == EstadoAlerta.DISPARADA }?.let { cuando ->
        val avisada = "Avisada ${cuandoFue(cuando, ahora)}" + (textoEnvio(a)?.let { " · $it" } ?: "")
        return when (a.estado) {
            EstadoAlerta.DISPARADA -> "$avisada · se rearma si vuelve a ${formatearUmbral(UmbralesAlerta.redondear(a.precioRearme))}"
            EstadoAlerta.AVISADA -> "$avisada · en pausa"
            else -> "$avisada · pausada"
        }
    }
    if (a.estado == EstadoAlerta.PAUSADA) return "Pausada"
    // Con los importes ocultos (el ojo de Cartera) no se enseña lo que vale tu cartera ni tu staking
    if (ocultos && (a.tipo == TipoAlerta.CARTERA || a.tipo == TipoAlerta.STAKING)) {
        return if (a.tipo == TipoAlerta.CARTERA) "Importes ocultos · se revisa cada 15 min" else "Importes ocultos"
    }
    val ahoraTexto = actual?.let { if (a.tipo == TipoAlerta.CARTERA || a.tipo == TipoAlerta.STAKING) formatearEuros(it) else formatearPrecio(it) }
    return when (a.tipo) {
        TipoAlerta.PRECIO -> if (actual == null) "Esperando el precio…"
            else "Ahora $ahoraTexto · faltan ${formatearPorcentajeAlerta(faltaPorcentaje(a.umbral, actual))}"
        TipoAlerta.VARIACION -> "Avisa a ${formatearUmbral(a.umbral)}" + (ahoraTexto?.let { " · ahora $it" } ?: "")
        TipoAlerta.PRECIO_MEDIO -> "Precio medio ${formatearUmbral(a.umbral)}" + (ahoraTexto?.let { " · ahora $it" } ?: "")
        TipoAlerta.STAKING -> if (actual == null) "Esperando el precio…" else {
            val falta = (a.objetivo?.doble() ?: 0.0) - actual
            "Ahora ${formatearEuros(actual)}" + if (falta > 0) " · faltan ${formatearEuros(falta)}" else ""
        }
        TipoAlerta.CARTERA -> (ahoraTexto?.let { "Ahora $it · " } ?: "Faltan precios para valorarla · ") + "se revisa cada 15 min"
    }
}

private fun faltaPorcentaje(umbral: Decimal, actual: Double): Decimal =
    (UmbralesAlerta.distancia(umbral, actual.decimal()) ?: DECIMAL_CERO).redondearArriba(1)

/** «hoy a las 18:42», «ayer a las 18:42» o «el 12 dic». */
private fun cuandoFue(instante: Long, ahora: Long): String {
    val hora = formatearFechaPatron(instante, "HH:mm")
    return when (diaLocal(ahora) - diaLocal(instante)) {
        0L -> "hoy a las $hora"
        1L -> "ayer a las $hora"
        else -> "el " + formatearFechaPatron(instante, "d MMM").replace(".", "")
    }
}
