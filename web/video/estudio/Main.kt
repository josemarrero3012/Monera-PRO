/*
 * El plató del vídeo: abre las pantallas de verdad de la app (módulo :ui) con la cartera inventada de la web.
 * No forma parte de la app: preparar.sh lo pone en el sitio de Main.kt en una copia aparte del repositorio. Ver ../guion.md.
 * Se elige qué enseñar en la dirección: ?p=cartera&tema=LILA&comprada=1, o ?escritorio=1.
 */
@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import com.josemanuel.monera.data.*
import com.josemanuel.monera.data.amigos.*
import com.josemanuel.monera.data.earn.*
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.*
import com.josemanuel.monera.ui.escritorio.*
import com.josemanuel.monera.ui.screens.*
import com.josemanuel.monera.ui.theme.*
import com.josemanuel.monera.viewmodel.*
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class M(val id: String, val simbolo: String, val nombre: String, val hoy: Double, val c24: Double, val rango: Int, val serie: List<Double>, val h30: List<List<Double>> = emptyList(), val h365: List<List<Double>> = emptyList())
@Serializable data class O(val id: String, val cripto: String, val importe: Double, val precio: Double, val t: Long, val unidades: Double)
@Serializable data class D(val ahora: Long, val monedas: List<M>, val ops: List<O>, val stake: O)

private fun param(n: String): String = js("new URLSearchParams(location.search).get(n) || ''")
private fun origen(): String = js("location.origin")
private fun quitarCarga() { js("document.getElementById('carga')?.remove()") }
private fun listo() { js("window.listo = true") }

fun main() {
    MainScope().launch {
        cargarFuentes()
        val d = Json { ignoreUnknownKeys = true }.decodeFromString<D>(HttpClient().get(origen() + "/datos.json").bodyAsText())
        quitarCarga()
        ComposeViewport("app") { Estudio(d) }
        delay(1200); listo()
    }
}

@Composable
private fun Estudio(d: D) {
    val monedas = remember { d.monedas.map { MonedaMercado(it.id, it.simbolo, it.nombre, "", it.hoy, it.c24, it.hoy * 19_800_000, it.rango, it.hoy * 410_000, it.hoy * 1.013, it.hoy * 0.982, it.hoy * 1.38, 19_800_000.0, it.serie) } }
    var ops by remember { mutableStateOf(d.ops.map { OperacionEntity(it.id, it.cripto, it.importe, it.precio, it.t, false, it.unidades, creada = it.t) } +
        if (param("comprada") == "1") listOf(OperacionEntity("nueva", "BITCOIN", 500.0, 78400.0, d.ahora - 1000, false, 500.0 / 78400.0, creada = d.ahora)) else emptyList()) }
    val stakings = remember { listOf(Staking("s1", TipoStaking.NORMAL, cripto = d.stake.cripto, cantidad = d.stake.unidades, plataforma = null, fechaInicio = d.stake.t, salidaCartera = d.stake.unidades)) }
    val precios = remember { PreciosEarn(monedas = monedas) }
    val historicos = remember { d.monedas.flatMap { m -> listOf(30 to m.h30, 365 to m.h365).filter { it.second.isNotEmpty() }.map { (dias, h) -> claveHistorico(m.id, dias) to EstadoHistorico.Listo(SeriePrecios(h.map { it[0].toLong() to it[1] })) as EstadoHistorico } }.toMap() }
    val estado = remember { MercadoUiState.Exito(monedas, d.ahora) }
    val tema = TemaMonera.desdeId(param("tema").ifBlank { "VERANO" })
    val lucia = remember {
        Amigo("l", Perfil("Lucía", "Ramos", "lucia_btc", DibujoAvatar.entries.first { it.id == "zorro" }.id), desde = d.ahora - 290 * DIA_MS, estadisticas = EstadisticasAmigo(
            NivelPrivacidad.VISIBLE, listOf(PorcentajeCripto("BITCOIN", 55), PorcentajeCripto("ETHEREUM", 30), PorcentajeCripto("SOLANA", 15)),
            EstiloInversor.HOLDER, 9, 12, List(16) { it > 3 }, 2, d.ahora - 84 * DIA_MS, 18.4,
            mapOf("BITCOIN" to "Lo compro cada lunes y no lo miro"), listOf("CHAINLINK", "SUI"),
            listOf(Novedad(Novedad.WATCHLIST, d.ahora - DIA_MS, "SUI"), Novedad(Novedad.TESIS, d.ahora - 3 * DIA_MS, "BITCOIN", "Lo compro cada lunes y no lo miro"))))
    }
    var pantalla by remember { mutableStateOf(param("p").ifBlank { "cartera" }) }
    val nada = {}
    MoneraTheme(darkTheme = param("oscuro") == "1", tema = tema) {
        CompositionLocalProvider(LocalImportesOcultos provides (param("ocultos") == "1"), LocalCambiarImportesOcultos provides {}) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (param("escritorio") == "1") {
                    Row(Modifier.fillMaxSize()) {
                        MenuLateral(Seccion.CARTERA, false, {}, { }, mapOf(Seccion.ALERTAS to 3), Avatar.Dibujo(DibujoAvatar.COHETE), "AM", "Álex", {})
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            CompositionLocalProvider(LocalMarco provides Marco.PAGINA) {
                                CarteraEscritorio(ops, estado, stakings, precios, historicos, { _, _ -> }, EstadoCarga.LISTA, {}, {}, {}, {}, {})
                            }
                        }
                    }
                    return@Surface
                }
                Column(Modifier.fillMaxSize().padding(top = param("arriba").toIntOrNull()?.dp ?: 0.dp)) {
                    Box(Modifier.weight(1f)) {
                        when (pantalla) {
                            "cartera" -> InicioScreen(ops, estado, { pantalla = "nueva" }, {}, stakings, precios, historicos = historicos, alertasActivas = 3, onAlertasClick = nada)
                            "nueva" -> FormularioNuevaOperacion({ op, fin -> ops = ops + op.copy(id = "n"); fin(ResultadoGuardado.SUBIDO) }, Criptomoneda.BITCOIN, monedas, { pantalla = "cartera" }, { pantalla = "cartera" }, operaciones = ops)
                            "amigo" -> AmigoPerfilScreen(lucia, nada, nada, nada)
                        }
                    }
                    if (pantalla == "cartera") BarraMonera(SeccionMovil.CARTERA, {}, { pantalla = "nueva" }, Modifier.background(MaterialTheme.colorScheme.background))
                }
            }
        }
    }
}
