package com.josemanuel.monera.ui.escritorio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.MotorFinanciero
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.PuntoEvolucion
import com.josemanuel.monera.data.calcularCoste
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.sumaDecimal
import com.josemanuel.monera.ui.components.EnlaceAccion
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LogoActivo
import com.josemanuel.monera.ui.components.colorCambio
import com.josemanuel.monera.ui.components.eurosConSigno
import com.josemanuel.monera.ui.components.porcentajeConSigno
import com.josemanuel.monera.ui.screens.AvisoHistorico
import com.josemanuel.monera.ui.screens.LocalRecarga
import com.josemanuel.monera.ui.screens.PanelPosicion
import com.josemanuel.monera.ui.screens.RangoDia
import com.josemanuel.monera.ui.screens.estadisticasMercado
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.screens.formatearPrecio
import com.josemanuel.monera.ui.screens.graficaPrecio
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.theme.LocalTemaMonera
import com.josemanuel.monera.ui.theme.fondoDestacado
import com.josemanuel.monera.viewmodel.EstadoHistorico

/**
 * Una cripto en ordenador: su precio a todo el ancho frente a lo que te costó de media, tus operaciones con ella y,
 * al lado, tu posición y el mercado.
 */
@Composable
fun DetalleCriptoEscritorio(
    cripto: Criptomoneda,
    moneda: MonedaMercado?,
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    actualizado: Long,
    historicos: Map<String, EstadoHistorico>,
    onCargarHistorico: suspend (idCoinGecko: String, dias: Int) -> Unit,
    siguiendo: Boolean,
    onSeguir: (() -> Unit)?,
    onVolver: () -> Unit,
    onOperar: () -> Unit,
    onHistorial: () -> Unit,
    onAvisar: () -> Unit,
    onOperacion: (String) -> Unit
) {
    var periodo by rememberSaveable { mutableStateOf(PeriodoGrafica.SEMANA) }
    LaunchedEffect(cripto, periodo, actualizado / 60_000L, LocalRecarga.current.revision) {
        if (periodo.necesitaHistorico) onCargarHistorico(cripto.idCoinGecko, periodo.dias)
    }
    val propias = remember(operaciones, cripto) { operaciones.filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto } }
    val coste = remember(propias) { calcularCoste(propias) }
    val enEarn = remember(stakings, cripto) { stakings.filter { it.activo && it.criptomoneda == cripto }.sumaDecimal { it.cantidad } }
    val disponibles = remember(propias, stakings, cripto) {
        val ajustes = ajustesCartera(stakings).filter { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) == cripto }
        MotorFinanciero.unidadesNetas(propias + ajustes).coerceAtLeast(0.0)
    }
    val grafica = remember(moneda, periodo, historicos, actualizado) { graficaPrecio(moneda, periodo, historicos, actualizado) }
    val puntos = remember(grafica) { grafica.puntos.map { PuntoEvolucion(it.instante, it.valor) } }
    // Tu precio medio, solo si se ve sin aplastar la gráfica
    val media = coste.costeMedio?.takeIf { coste.baseConocida && coste.unidades > 0 }?.takeIf { m ->
        val alto = puntos.maxOfOrNull { it.valor } ?: return@takeIf false
        val bajo = puntos.minOf { it.valor }
        m in (bajo - (alto - bajo) * 1.2)..(alto + (alto - bajo) * 1.2)
    }
    val acento = LocalTemaMonera.current?.principal?.acento ?: MaterialTheme.colorScheme.primary
    val suave = MaterialTheme.colorScheme.onSurfaceVariant

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().fondoDestacado(RectangleShape)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(start = MARGEN - 12.dp, end = MARGEN, top = 24.dp)
            ) {
                BotonVolver(onVolver)
                LogoActivo(cripto, 36.dp)
                Text(cripto.nombre, style = EstilosMonera.titulo)
                Text(cripto.simbolo, style = EstilosMonera.titulo, color = suave, modifier = Modifier.weight(1f))
                if (onSeguir != null) BotonSuave(if (siguiendo) "Siguiendo" else "Seguir", if (siguiendo) Icons.Filled.Star else IconosMonera.Estrella, onSeguir)
                BotonSuave("Avisarme", IconosMonera.Campana, onAvisar)
            }
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth().padding(horizontal = MARGEN).padding(top = 10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        moneda?.let { formatearPrecio(it.precioActual) } ?: "—",
                        style = EstilosMonera.cifra.copy(fontSize = 60.sp, lineHeight = 68.sp, letterSpacing = (-2.4).sp), maxLines = 1
                    )
                    val pct = grafica.cambioPorcentaje
                    if (moneda == null) Text("Precio no disponible en este momento", style = MaterialTheme.typography.bodyLarge, color = suave)
                    else if (pct != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val estilo = EstilosMonera.valor.copy(fontSize = 19.sp)
                        Text(eurosConSigno(moneda.precioActual - moneda.precioActual / (1 + pct / 100)), style = estilo, color = colorCambio(pct))
                        Text(porcentajeConSigno(pct), style = estilo, color = colorCambio(pct))
                        Text("en ${enPalabras(periodo)}", style = MaterialTheme.typography.bodyLarge, color = suave)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = MARGEN).padding(top = 14.dp, bottom = 6.dp)) {
                Leyenda(acento, "Precio", 3.dp)
                if (media != null) {
                    Spacer(Modifier.width(20.dp))
                    Leyenda(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f), "Tu precio medio de compra, ${formatearPrecio(media)}", 1.5.dp)
                }
                Spacer(Modifier.weight(1f))
                Opciones(PeriodoGrafica.etiquetas, periodo.ordinal, { periodo = PeriodoGrafica.entries[it] }, conCarril = false)
            }
            Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).height(280.dp), contentAlignment = Alignment.Center) {
                when {
                    grafica.cargando -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                    puntos.size >= 2 -> GraficaEscritorio(
                        puntos, periodo, acento, MARGEN, Modifier.fillMaxSize(),
                        base = media?.let { m -> List(puntos.size) { m } },
                        etiquetaEje = { v, rango -> formatearNumero(v, when { rango >= 8 -> 0; rango >= 0.08 -> 2; rango >= 0.0008 -> 4; else -> 8 }) + " €" },
                        datos = { i ->
                            val precio = puntos[i].valor
                            listOfNotNull(
                                "Precio" to formatearPrecio(precio),
                                media?.let { "Frente a tu media" to porcentajeConSigno((precio / it - 1) * 100) }
                            )
                        }
                    )
                    else -> Text(if (grafica.error) "Histórico no disponible ahora" else "Sin datos para este periodo", style = MaterialTheme.typography.bodyLarge, color = suave)
                }
            }
        }
        Box(Modifier.padding(horizontal = MARGEN)) { AvisoHistorico(listOf(cripto.idCoinGecko), periodo, historicos) }

        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = MARGEN, end = MARGEN, top = 26.dp, bottom = 48.dp)) {
            val tuyo: @Composable () -> Unit = {
                TituloSeccion("Tus operaciones con ${cripto.nombre}") { if (propias.isNotEmpty()) EnlaceAccion("Todas", onHistorial) }
                if (propias.isEmpty()) {
                    TextoVacio("Aún no has comprado ${cripto.nombre}.", Modifier.padding(bottom = 14.dp))
                    BotonCompacto("Apuntar una compra", null, onOperar)
                } else TablaOperaciones(propias, conActivo = false, onOperacion)
            }
            val lateral: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                    if (propias.isNotEmpty() || enEarn > 0) Column {
                        TituloSeccion("Tu posición")
                        PanelPosicion(cripto, moneda, coste, disponibles, enEarn)
                    }
                    if (moneda != null) Column {
                        TituloSeccion("Mercado")
                        val minimo = moneda.minimo24h
                        val maximo = moneda.maximo24h
                        if (minimo != null && maximo != null && maximo > minimo) {
                            RangoDia(minOf(minimo, moneda.precioActual), maxOf(maximo, moneda.precioActual), moneda.precioActual)
                        }
                        estadisticasMercado(moneda, cripto).forEach { (nombre, valor) -> LineaCuenta(nombre, valor) }
                        Text("Datos de CoinGecko", style = EstilosMonera.sub, color = suave, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            if (maxWidth >= 860.dp) Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                Column(Modifier.weight(1f)) { tuyo() }
                Box(Modifier.width(320.dp)) { lateral() }
            } else Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                lateral()
                Column { tuyo() }
            }
        }
    }
}
