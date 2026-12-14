package com.josemanuel.monera

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import com.josemanuel.monera.ui.screens.AvisoMercado
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.EstadoPerfil
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.amigos.LineaAmigo
import com.josemanuel.monera.data.amigos.ResumenSemanal
import com.josemanuel.monera.data.amigos.semanaDe
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.data.earn.ajustesCartera
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.ColorAvatar
import com.josemanuel.monera.ui.components.DibujoAvatar
import com.josemanuel.monera.ui.components.FondoAvatar
import com.josemanuel.monera.ui.screens.BuscarCriptoScreen
import com.josemanuel.monera.ui.screens.DetalleCriptoScreen
import com.josemanuel.monera.ui.screens.EarnScreen
import com.josemanuel.monera.ui.screens.InicioScreen
import com.josemanuel.monera.ui.screens.ListaOperaciones
import com.josemanuel.monera.ui.screens.PerfilScreen
import com.josemanuel.monera.ui.screens.ResumenScreen
import com.josemanuel.monera.ui.theme.MoneraTheme
import com.josemanuel.monera.ui.theme.TemaMonera
import com.josemanuel.monera.viewmodel.MercadoUiState
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.math.sin

/**
 * Capturas del rediseño con datos de ejemplo (solo de prueba, no salen en la app), para comparar
 * con los mockups en varios temas, en modo oscuro y en un móvil pequeño. Se guardan en
 * Android/data/com.josemanuel.monera/files/capturas.
 */
class CapturasRedisenoTest {

    @get:Rule
    val regla = createComposeRule()

    private val ahora = System.currentTimeMillis()
    private val dia = 24 * 60 * 60 * 1000L

    private fun serie(base: Double, amplitud: Double, tendencia: Double) =
        List(169) { i -> base * (1 + amplitud * sin(i / 9.0) + tendencia * i / 168.0) }

    private val monedas = listOf(
        MonedaMercado("bitcoin", "btc", "Bitcoin", "", 61250.0, 1.84, 1.2e12, 1, 3.1e10, 61900.0, 59800.0, 93000.0, 1.98e7, serie(59000.0, 0.012, 0.035)),
        MonedaMercado("ethereum", "eth", "Ethereum", "", 2310.4, -0.92, 2.8e11, 2, 1.4e10, 2350.0, 2280.0, 4300.0, 1.2e8, serie(2380.0, 0.02, -0.03)),
        MonedaMercado("solana", "sol", "Solana", "", 142.7, 3.1, 6.6e10, 5, 2.1e9, 144.0, 136.0, 250.0, 4.6e8, serie(132.0, 0.03, 0.07)),
        MonedaMercado("hedera-hashgraph", "hbar", "Hedera", "", 0.1834, 0.4, 7e9, 25, 9e7, 0.19, 0.18, 0.5, 3.8e10, serie(0.18, 0.02, 0.01))
    )
    private val mercado = MercadoUiState.Exito(monedas, ahora)

    private val operaciones = listOf(
        op(1, Criptomoneda.BITCOIN, 1500.0, 52000.0, ahora - 120 * dia),
        op(2, Criptomoneda.BITCOIN, 500.0, 60000.0, ahora - 3 * dia, comision = 1.5, nota = "Compra mensual"),
        op(3, Criptomoneda.ETHEREUM, 800.0, 2500.0, ahora - 40 * dia),
        op(4, Criptomoneda.ETHEREUM, 300.0, 2400.0, ahora - 10 * dia, venta = true),
        op(5, Criptomoneda.SOLANA, 400.0, 120.0, ahora - 2 * dia)
    )

    private fun op(id: Int, c: Criptomoneda, importe: Double, precio: Double, fecha: Long, venta: Boolean = false, comision: Double = 0.0, nota: String? = null) =
        OperacionEntity(id, c.name, importe, precio, fecha, venta, importe / precio, comisionEuros = comision, nota = nota)

    private val stakings = listOf(
        Staking(id = "s1", tipo = TipoStaking.NORMAL, cripto = Criptomoneda.SOLANA.name, cantidad = 1.5, plataforma = "Phantom", fechaInicio = ahora - 1 * dia, salidaCartera = 1.5)
    )
    private val avatar = Avatar.Dibujo(DibujoAvatar.entries.first(), ColorAvatar.NARANJA, FondoAvatar.CARBON)
    private val perfil = Perfil("Lucía", "Martín", "lucia", avatar = DibujoAvatar.entries.first().id, avatarColor = "naranja", avatarFondo = "carbon")

    private fun capturar(nombre: String, ancho: Int = 412, alto: Int = 915, oscuro: Boolean = false, tema: TemaMonera = TemaMonera.PREDETERMINADO, contenido: @Composable () -> Unit) {
        // Reloj manual: algunas pantallas tienen animaciones infinitas (cargando, estado vacío)
        regla.mainClock.autoAdvance = false
        regla.setContent {
            MoneraTheme(darkTheme = oscuro, tema = tema) {
                // Como en la app, que pone las pantallas dentro de un Scaffold (fija el color del texto)
                androidx.compose.material3.Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .requiredSize(ancho.dp, alto.dp)
                        .testTag("pantalla")
                ) { contenido() }
            }
        }
        regla.mainClock.advanceTimeBy(2_000)
        // La captura fuerza un redibujado que a veces tarda en el emulador: se reintenta
        var imagen: Bitmap? = null
        for (intento in 1..3) {
            val r = runCatching { regla.onNodeWithTag("pantalla").captureToImage().asAndroidBitmap() }
            imagen = r.getOrNull()
            if (imagen != null) break
            if (intento == 3) throw r.exceptionOrNull()!!
            regla.mainClock.autoAdvance = true
            regla.waitForIdle()
        }
        imagen!!
        val carpeta = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "capturas").apply { mkdirs() }
        File(carpeta, "$nombre.png").outputStream().use { imagen!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Cartera() = InicioScreen(
        operaciones = operaciones, estadoMercado = mercado, avatar = avatar, iniciales = "LM",
        onPerfilClick = {}, onBuscarClick = {}, onNuevaOperacionClick = {}, onCriptoClick = {},
        stakings = stakings, preciosEarn = PreciosEarn(monedas)
    )

    @Test fun cartera() = capturar("1_cartera") { Cartera() }
    @Test fun carteraLavanda() = capturar("1_cartera_lavanda", tema = TemaMonera.LAVANDA) { Cartera() }
    @Test fun carteraOscuro() = capturar("1_cartera_oscuro", oscuro = true) { Cartera() }
    @Test fun carteraPequeno() = capturar("1_cartera_pequeno", ancho = 340, alto = 640) { Cartera() }
    @Test fun carteraTablet() = capturar("1_cartera_tablet", ancho = 800, alto = 1280) { Cartera() }
    @Test fun carteraSinPreciosPermiteReintentarSinDuplicarElAviso() {
        val error = MercadoUiState.Error("Sin conexión")
        var reintentos = 0
        regla.setContent {
            MoneraTheme {
                Column {
                    AvisoMercado(error.mensaje) { reintentos++ }
                    InicioScreen(operaciones, error, avatar, "LM", {}, {}, {}, {})
                }
            }
        }
        regla.onAllNodesWithText(error.mensaje, substring = true).assertCountEquals(1)
        regla.onNodeWithText("Valor estimado según tus operaciones").assertExists()
        regla.onNodeWithText("Reintentar").performClick()
        regla.runOnIdle { org.junit.Assert.assertEquals(1, reintentos) }
    }

    @Test fun carteraVacia() = capturar("1_cartera_vacia") {
        InicioScreen(emptyList(), mercado, avatar, "LM", {}, {}, {}, {})
    }
    @Test fun carteraCargando() = capturar("1_cartera_cargando") {
        InicioScreen(operaciones, MercadoUiState.Cargando, avatar, "LM", {}, {}, {}, {})
    }

    @Test fun detalle() = capturar("2_detalle_bitcoin") {
        DetalleCriptoScreen(Criptomoneda.BITCOIN, monedas[0], operaciones, {}, {}, siguiendo = true, onSeguir = {}, actualizado = ahora, onHistorial = {})
    }
    @Test fun detalleOscuro() = capturar("2_detalle_bitcoin_oscuro", oscuro = true) {
        DetalleCriptoScreen(Criptomoneda.BITCOIN, monedas[0], operaciones, {}, {}, siguiendo = true, onSeguir = {}, actualizado = ahora, onHistorial = {})
    }

    @Test fun buscador() = capturar("3_buscador") {
        BuscarCriptoScreen(mercado, {}, {}, {}, siguiendo = listOf("BITCOIN", "SOLANA"), enCartera = listOf("BITCOIN"), onSeguir = {})
    }
    @Test fun buscadorError() = capturar("3_buscador_error") {
        BuscarCriptoScreen(MercadoUiState.Error("No se han podido cargar los precios. Revisa tu conexión"), {}, {}, {})
    }

    @Test fun siguiendoDesdePerfil() {
        regla.setContent {
            MoneraTheme {
                BuscarCriptoScreen(mercado, {}, {}, {}, siguiendo = listOf("BITCOIN"), mostrarSiguiendo = true)
            }
        }
        regla.onNodeWithText("Bitcoin").assertExists()
        regla.onNodeWithText("Ethereum").assertDoesNotExist()
        regla.onNodeWithText("Todas").performClick()
        regla.onNodeWithText("Ethereum").assertExists()
    }

    @Test fun formulario() = capturar("4_nueva_operacion") {
        com.josemanuel.monera.ui.screens.FormularioNuevaOperacion(
            viewModel = com.josemanuel.monera.viewmodel.OperacionViewModel(com.josemanuel.monera.data.OperacionRepository()),
            criptoInicial = Criptomoneda.BITCOIN, monedas = monedas, onVolver = {}, onGuardada = {}, operaciones = operaciones
        )
    }

    @Test fun operaciones() = capturar("5_operaciones") { ListaOperaciones(operaciones, {}, {}, onVolver = {}) }
    @Test fun operacionesVacio() = capturar("5_operaciones_vacio") { ListaOperaciones(emptyList(), {}, {}, onVolver = {}) }

    @Test fun earn() = capturar("6_earn") {
        EarnScreen(
            stakings, PreciosEarn(monedas), {}, {}, {}, {},
            posicionesCartera = com.josemanuel.monera.data.calcularPosiciones(operaciones + ajustesCartera(stakings), monedas)
        )
    }

    @Test fun resumen() = capturar("7_resumen") {
        val semana = semanaDe(ahora)
        ResumenScreen(
            guardados = listOf(
                ResumenSemanal(
                    semana, "8 – 14 dic", null, null,
                    "Ejemplo de texto: has comprado Solana y tu cartera ha seguido al mercado.",
                    listOf(LineaAmigo(null, "Ejemplo: un amigo empezó a seguir Ethereum.")),
                    "Ejemplo de pregunta: ¿es el reparto que quieres?", porIA = true
                )
            ),
            amigos = emptyList(),
            generar = { error("sin red en la prueba") },
            onVerNovedades = {}, onVolver = {},
            operaciones = operaciones, stakings = stakings, preciosEarn = PreciosEarn(monedas), monedas = monedas,
            actualizado = ahora, onHistorial = {}
        )
    }

    @Test fun perfil() = capturar("8_perfil") {
        PerfilScreen(
            estadoPerfil = EstadoPerfil.Listo(perfil), operaciones = operaciones, onVolver = {},
            onCambiarAvatar = { _, _, _ -> }, stakingsActivos = 1, siguiendo = 2, numeroAmigos = 3,
            nombreTema = "Melocotón", onTemaClick = {}, onModoOscuroChange = {}, solicitudesPendientes = 1
        )
    }
    @Test fun perfilOscuro() = capturar("8_perfil_oscuro", oscuro = true) {
        PerfilScreen(
            estadoPerfil = EstadoPerfil.Listo(perfil), operaciones = operaciones, onVolver = {},
            onCambiarAvatar = { _, _, _ -> }, stakingsActivos = 1, siguiendo = 2, numeroAmigos = 3,
            nombreTema = "Oscuro", onTemaClick = {}, modoOscuro = true, onModoOscuroChange = {}
        )
    }
}
