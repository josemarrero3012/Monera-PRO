package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.VigilarCambios
import com.josemanuel.monera.ui.components.UnaVez
import com.josemanuel.monera.ui.components.AvisoSuave
import com.josemanuel.monera.data.earn.unidadesQueFaltan
import com.josemanuel.monera.data.revisar
import com.josemanuel.monera.data.nuevoIdOperacion
import com.josemanuel.monera.data.TipoEntrada
import com.josemanuel.monera.data.Revision
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.EntradaOperacion
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.SubnetMercado
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.ui.components.Aviso
import com.josemanuel.monera.ui.components.BarraSuperior
import com.josemanuel.monera.ui.components.CampoEtiquetado
import com.josemanuel.monera.ui.components.CampoFecha
import com.josemanuel.monera.ui.components.CasillaTexto
import com.josemanuel.monera.ui.components.LogoSubnet
import kotlinx.coroutines.launch
import kotlin.math.min

/** Subnet elegida en el formulario: de la lista de CoinGecko o escrita a mano por su número. */
private data class SubnetElegida(val netuid: Int, val nombre: String?, val idCoinGecko: String?)

/**
 * Nuevo staking. «Normal» para SOL, HBAR…; «Subnet de Bittensor» para TAO delegado en una subnet,
 * donde se registran los tokens alpha (SN51…) y se valoran con el precio de esa subnet.
 */
@Composable
fun NuevoStakingScreen(
    precios: PreciosEarn,
    unidadesEnCartera: (Criptomoneda) -> Double,
    onVigilarSubnet: (Int) -> Unit,
    /** El staking y, si faltaban unidades en la cartera y se ha pedido, el saldo inicial que las apunta. */
    onGuardar: (Staking, OperacionEntity?) -> Unit,
    onVolver: () -> Unit,
    onContacto: () -> Unit,
    onAviso: (Aviso) -> Unit
) {
    var tipo by rememberSaveable { mutableStateOf(TipoStaking.NORMAL) }
    var cripto by rememberSaveable { mutableStateOf(Criptomoneda.SOLANA) }
    var cantidad by rememberSaveable { mutableStateOf("") }
    var plataforma by rememberSaveable { mutableStateOf("") }
    var taoAportados by rememberSaveable { mutableStateOf("") }
    var sacarDeCartera by rememberSaveable { mutableStateOf(true) }
    var apuntarFaltan by rememberSaveable { mutableStateOf(false) }
    var precioFaltan by rememberSaveable { mutableStateOf("") }
    var fecha by rememberSaveable { mutableLongStateOf(ahoraMs()) }
    var netuid by rememberSaveable { mutableStateOf<Int?>(null) }
    var nombreSubnet by rememberSaveable { mutableStateOf<String?>(null) }
    var idSubnet by rememberSaveable { mutableStateOf<String?>(null) }

    val esSubnet = tipo == TipoStaking.SUBNET
    // Por defecto se propone lium (subnet 51) si CoinGecko lo cotiza
    LaunchedEffect(precios.subnets.isNotEmpty()) {
        if (netuid == null) precios.subnets.find { it.netuid == 51 }?.let {
            netuid = it.netuid; nombreSubnet = it.nombre; idSubnet = it.idCoinGecko
        }
    }
    LaunchedEffect(netuid) { netuid?.let(onVigilarSubnet) }

    val cantidadNumero = leerNumero(cantidad)
    val taoNumero = leerNumero(taoAportados)
    val borrador = Staking(
        tipo = tipo,
        cripto = if (esSubnet) null else cripto.name,
        netuid = if (esSubnet) netuid else null,
        nombreSubnet = if (esSubnet) nombreSubnet else null,
        idCoinGecko = if (esSubnet) idSubnet else null,
        cantidad = cantidadNumero ?: 0.0,
        fechaInicio = fecha
    )
    val criptoCartera = if (esSubnet) Criptomoneda.BITTENSOR else cripto
    val enCartera = unidadesEnCartera(criptoCartera)
    val saleDeCartera = if (esSubnet) taoNumero ?: 0.0 else cantidadNumero ?: 0.0
    // Lo que se pone en staking y no está apuntado en la cartera
    val faltan = if (sacarDeCartera || enCartera <= 0) unidadesQueFaltan(saleDeCartera, enCartera) else 0.0
    val precioUnidad = precios.precio(borrador)
    // Ids fijos y una sola pulsación: «Guardar» dos veces no crea dos stakings
    val idStaking = rememberSaveable { nuevoIdOperacion() }
    val idSaldo = rememberSaveable { nuevoIdOperacion() }
    val alGuardar = remember { UnaVez() }
    var guardado by remember { mutableStateOf(false) }
    VigilarCambios(!guardado && (cantidad + plataforma + taoAportados + precioFaltan).isNotBlank())
    val formularioValido = cantidadNumero != null && cantidadNumero > 0 && (!esSubnet || netuid != null)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            BarraSuperior(titulo = "Nuevo staking", onVolver = onVolver)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SelectorTipoStaking(tipo = tipo, onCambio = { tipo = it })

                if (esSubnet) {
                    SelectorSubnet(
                        netuid = netuid,
                        nombre = nombreSubnet,
                        subnets = precios.subnets,
                        onSeleccion = { netuid = it.netuid; nombreSubnet = it.nombre; idSubnet = it.idCoinGecko }
                    )
                } else {
                    SelectorCripto(
                        seleccionada = cripto,
                        precioMercado = precios.monedas.find { it.id == cripto.idCoinGecko }?.precioActual,
                        onSeleccion = { cripto = it }
                    )
                }

                CampoEtiquetado(
                    etiqueta = if (esSubnet) "Cantidad de alpha" else "Cantidad en staking",
                    valor = cantidad,
                    onValorChange = { cantidad = it },
                    sufijo = borrador.simbolo,
                    numerico = true
                )

                ElegirLectura(cantidad) { cantidad = it }

                if (esSubnet && netuid != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = when {
                                    precioUnidad == null -> "Buscando el precio de la subnet…"
                                    cantidadNumero == null -> "Escribe cuántos ${borrador.simbolo} tienes"
                                    else -> "≈ ${formatearEuros(cantidadNumero * precioUnidad)} ahora"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (precioUnidad != null) {
                                Text(
                                    text = "1 ${borrador.simbolo} = ${formatearPrecio(precioUnidad)} · precio de la subnet en directo",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                if (esSubnet) {
                    CampoEtiquetado(
                        etiqueta = "TAO que aportaste (opcional)",
                        valor = taoAportados,
                        onValorChange = { taoAportados = it },
                        sufijo = "TAO",
                        numerico = true
                    )
                    ElegirLectura(taoAportados) { taoAportados = it }
                } else {
                    CampoEtiquetado(
                        etiqueta = "Plataforma (opcional)",
                        valor = plataforma,
                        onValorChange = { plataforma = it },
                        marcador = "Ej.: Phantom, HashPack, Binance…"
                    )
                }

                // Solo tiene sentido si esas monedas estaban en la cartera de la app
                if (enCartera > 0 && saleDeCartera > 0) {
                    CasillaTexto(
                        texto = "Sacar esos ${criptoCartera.simbolo} de mi cartera para no contarlos dos veces",
                        marcada = sacarDeCartera,
                        onCambio = { sacarDeCartera = it }
                    )
                }

                if (faltan > 0 && apuntarFaltan) {
                    CampoEtiquetado(
                        etiqueta = "Precio medio de compra de lo que falta (opcional)",
                        valor = precioFaltan,
                        onValorChange = { precioFaltan = it },
                        sufijo = "€",
                        numerico = true,
                        pista = "Si lo dejas vacío, se usa el precio de hoy"
                    )
                    ElegirLectura(precioFaltan) { precioFaltan = it }
                }

                CampoFecha(etiqueta = "Fecha de inicio", fecha = fecha, onFecha = { fecha = it })

                if (esSubnet) {
                    Text(
                        text = buildAnnotatedString {
                            append("¿No está tu subnet? ")
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                                append("Pídela aquí")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onContacto)
                            .padding(vertical = 6.dp)
                    )
                }
            }

            PieAcciones(aviso = if (faltan > 0) { {
                FaltanEnCartera(criptoCartera.simbolo, enCartera, faltan, apuntarFaltan) { apuntarFaltan = it }
            } } else null) {
                BotonPrincipal(
                    texto = "Guardar staking",
                    icono = null,
                    activo = formularioValido,
                    onClick = guardar@{
                        if (taoAportados.isNotBlank() && (taoNumero == null || taoNumero <= 0)) {
                            onAviso(Aviso("Revisa los TAO que aportaste", esError = true))
                            return@guardar
                        }
                        // Lo que faltaba se apunta como saldo inicial y sale de la cartera con el resto
                        val saldo = if (faltan > 0 && apuntarFaltan) {
                            val ahora = ahoraMs()
                            val entrada = EntradaOperacion(
                                cripto = criptoCartera.name,
                                tipo = TipoEntrada.SALDO_INICIAL,
                                cantidad = faltan,
                                precio = if (precioFaltan.isBlank()) null else leerNumero(precioFaltan) ?: -1.0,
                                precioManual = true,
                                fecha = null,
                                precioMercado = precios.monedas.find { it.id == criptoCartera.idCoinGecko }?.precioActual,
                                textos = listOf(precioFaltan)
                            )
                            when (val r = revisar(entrada, idSaldo, ahora, finDelDia(ahora))) {
                                is Revision.Lista -> r.borrador.operacion
                                is Revision.Errores -> {
                                    onAviso(Aviso("Revisa el saldo inicial", r.errores.joinToString(" · "), esError = true))
                                    return@guardar
                                }
                            }
                        } else null
                        val salida = when {
                            saldo != null -> saleDeCartera
                            sacarDeCartera && enCartera > 0 -> min(saleDeCartera, enCartera)
                            else -> 0.0
                        }
                        alGuardar.hacer {
                            guardado = true
                            onGuardar(
                                borrador.copy(
                                    id = idStaking,
                                    plataforma = if (esSubnet) null else plataforma.trim().ifEmpty { null },
                                    taoAportados = if (esSubnet) taoNumero else null,
                                    salidaCartera = salida
                                ),
                                saldo
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** Avisa de que se pone en staking más de lo apuntado, como en las ventas, y deja apuntar el resto. */
@Composable
private fun FaltanEnCartera(simbolo: String, tienes: Double, faltan: Double, apuntar: Boolean, onApuntar: (Boolean) -> Unit) {
    val resto = "${formatearUnidades(faltan)} $simbolo"
    AvisoSuave(
        if (tienes > 0) "Solo tienes ${formatearUnidades(tienes)} $simbolo en tu cartera: $resto no tienen compra apuntada."
        else "No tienes $simbolo en tu cartera: $resto no tienen compra apuntada.",
        error = true
    )
    CasillaTexto(texto = "Apuntar $resto como saldo inicial", marcada = apuntar, onCambio = onApuntar)
}

/** Interruptor Normal / Subnet de Bittensor, con el mismo estilo que Comprar / Vender. */
@Composable
private fun SelectorTipoStaking(tipo: TipoStaking, onCambio: (TipoStaking) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp)
    ) {
        listOf(TipoStaking.NORMAL to "Normal", TipoStaking.SUBNET to "Subnets").forEach { (opcion, texto) ->
            val seleccionado = tipo == opcion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (seleccionado) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onCambio(opcion) }
            ) {
                Text(
                    text = texto,
                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                    color = if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** Fila con la subnet elegida; al pulsarla sube una hoja con buscador por nombre o número. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorSubnet(
    netuid: Int?,
    nombre: String?,
    subnets: List<SubnetMercado>,
    onSeleccion: (SubnetElegida) -> Unit
) {
    var hojaAbierta by rememberSaveable { mutableStateOf(false) }
    Surface(
        onClick = { hojaAbierta = true },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            LogoSubnet(netuid = netuid, tamano = 44.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(
                    text = if (netuid == null) "Elige la subnet" else nombre ?: "Subnet $netuid",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (netuid == null) "Red: Bittensor (TAO) · lium, Chutes…" else "Bittensor · subnet $netuid · token SN$netuid",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Cambiar subnet")
        }
    }

    if (hojaAbierta) {
        val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val alcance = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { hojaAbierta = false },
            sheetState = estadoHoja,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            HojaSubnets(
                elegida = netuid,
                subnets = subnets,
                onSeleccion = { s ->
                    onSeleccion(s)
                    alcance.launch { estadoHoja.hide() }.invokeOnCompletion { hojaAbierta = false }
                }
            )
        }
    }
}

@Composable
private fun HojaSubnets(elegida: Int?, subnets: List<SubnetMercado>, onSeleccion: (SubnetElegida) -> Unit) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    val consulta = busqueda.trim().removePrefix("SN").removePrefix("sn").trim()
    val numero = consulta.toIntOrNull()
    val filtradas = subnets.filter {
        consulta.isEmpty() || it.nombre.contains(consulta, ignoreCase = true) || it.netuid.toString() == consulta
    }
    val opciones = filtradas.map { SubnetElegida(it.netuid, it.nombre, it.idCoinGecko) } +
        // Una subnet que CoinGecko no cotiza se puede añadir por su número: su precio se lee de la red
        if (numero != null && numero in 0..1024 && filtradas.none { it.netuid == numero }) {
            listOf(SubnetElegida(numero, null, null))
        } else emptyList()

    Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        Text(
            text = "Elige la subnet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Text(
            text = "Red: Bittensor (TAO)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 14.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 14.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                if (busqueda.isEmpty()) {
                    Text("Nombre o número (51)", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BasicTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (opciones.isEmpty()) {
            Text(
                text = if (subnets.isEmpty()) "Cargando subnets… También puedes escribir su número."
                else "No hay subnets que coincidan. Escribe su número para añadirla.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(opciones, key = { it.netuid }) { s ->
                    val esElegida = s.netuid == elegida
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (esElegida) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { onSeleccion(s) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        LogoSubnet(netuid = s.netuid, tamano = 36.dp)
                        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(
                                text = s.nombre ?: "Subnet ${s.netuid}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (esElegida) FontWeight.SemiBold else FontWeight.Medium
                            )
                            if (s.nombre == null) {
                                Text(
                                    "Precio desde la red de Bittensor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text("SN${s.netuid}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Box(modifier = Modifier.padding(start = 10.dp).size(20.dp)) {
                            if (esElegida) {
                                Icon(Icons.Default.Check, contentDescription = "Seleccionada", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
