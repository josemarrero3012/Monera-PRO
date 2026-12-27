package com.josemanuel.monera.ui.screens

import androidx.compose.runtime.remember
import com.josemanuel.monera.data.alertas.vigilaLoMismoQue
import com.josemanuel.monera.data.nuevoIdOperacion
import com.josemanuel.monera.ui.components.VigilarCambios
import com.josemanuel.monera.ui.components.UnaVez
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.alertas.Alerta
import com.josemanuel.monera.data.alertas.DatosAlertas
import com.josemanuel.monera.data.alertas.DireccionAlerta
import com.josemanuel.monera.data.alertas.TipoAlerta
import com.josemanuel.monera.data.alertas.UmbralesAlerta
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.earn.TipoStaking
import com.josemanuel.monera.ui.components.coloresInterruptor
import com.josemanuel.monera.ui.components.colorBoton
import com.josemanuel.monera.ui.components.sobreColorBoton
import com.josemanuel.monera.ui.components.AvisoSuave
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.CabeceraPantalla
import com.josemanuel.monera.ui.components.CampoEtiquetado
import com.josemanuel.monera.ui.components.Divisor
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.IconosMonera
import com.josemanuel.monera.ui.components.LogoStaking
import com.josemanuel.monera.ui.components.PieAcciones
import com.josemanuel.monera.ui.components.SelectorSegmentado
import com.josemanuel.monera.ui.components.TarjetaDestacada
import com.josemanuel.monera.ui.components.colorPanel
import com.josemanuel.monera.ui.components.margenPantalla
import com.josemanuel.monera.ui.theme.EstilosMonera
import com.josemanuel.monera.ui.components.Medidas
import com.josemanuel.monera.data.DECIMAL_CERO
import com.josemanuel.monera.data.Decimal
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.doble
import com.josemanuel.monera.data.redondearArriba

private val NOMBRES_TIPO = listOf(
    TipoAlerta.PRECIO to "Precio",
    TipoAlerta.VARIACION to "Subida o caída %",
    TipoAlerta.PRECIO_MEDIO to "Mi precio medio",
    TipoAlerta.CARTERA to "Mi cartera",
    TipoAlerta.STAKING to "Staking"
)

/** Lo que el formulario sabe con los datos escritos: la alerta lista para guardar, o por qué falta algo. */
private data class Borrador(val alerta: Alerta?, val ayuda: String, val resumen: String, val problema: String? = null, val yaSeCumple: Boolean = false)

/**
 * Nueva alerta, como en las maquetas: qué vigilar (5 tipos), la moneda o el staking, el valor y un resumen
 * de cuándo avisará. Todas acaban siendo un umbral en euros que el backend revisa cada 5 minutos.
 */
@Composable
fun NuevaAlertaScreen(
    datos: DatosAlertas,
    criptoInicial: Criptomoneda?,
    stakingInicial: String?,
    onCrear: (Alerta) -> Unit,
    onVolver: () -> Unit,
    /** Las que ya hay, para no crear dos iguales. */
    alertas: List<Alerta> = emptyList(),
    /** Dónde llega el aviso desde este dispositivo. Cada app dice lo suyo. */
    dondeLlega: String = ""
) {
    var tipo by rememberSaveable { mutableStateOf(if (stakingInicial != null) TipoAlerta.STAKING else TipoAlerta.PRECIO) }
    var direccion by rememberSaveable { mutableStateOf(DireccionAlerta.ARRIBA) }
    var cripto by rememberSaveable { mutableStateOf(criptoInicial ?: Criptomoneda.BITCOIN) }
    var stakingId by rememberSaveable { mutableStateOf(stakingInicial ?: datos.stakings.firstOrNull()?.id) }
    var precio by rememberSaveable { mutableStateOf("") }
    var porcentaje by rememberSaveable { mutableStateOf("5") }
    var objetivoCartera by rememberSaveable { mutableStateOf("") }
    var objetivoStaking by rememberSaveable { mutableStateOf("") }
    var unaVez by rememberSaveable { mutableStateOf(true) }

    val staking = datos.staking(stakingId)
    val borrador = calcularBorrador(tipo, direccion, cripto, staking, precio, porcentaje, objetivoCartera, objetivoStaking, unaVez, datos)
    val repetida = borrador.alerta?.let { nueva -> alertas.any { it.vigilando && it.vigilaLoMismoQue(nueva) } } == true
    val problema = borrador.problema ?: if (repetida) "Ya tienes esta alerta activa." else null
    // Id fijo y una sola pulsación: «Crear alerta» dos veces no crea dos
    val idAlerta = rememberSaveable { nuevoIdOperacion() }
    val alCrear = remember { UnaVez() }
    var creada by remember { mutableStateOf(false) }
    VigilarCambios(!creada && (precio + objetivoCartera + objetivoStaking).isNotBlank())
    val margen = margenPantalla()

    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraPantalla(titulo = "Nueva alerta", onVolver = onVolver)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = margen),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "¿Qué quieres vigilar?",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NOMBRES_TIPO.forEach { (opcion, nombre) ->
                    PildoraTipo(nombre, opcion == tipo) { tipo = opcion }
                }
            }

            when (tipo) {
                TipoAlerta.PRECIO, TipoAlerta.VARIACION, TipoAlerta.PRECIO_MEDIO -> SelectorCripto(
                    seleccionada = cripto,
                    precioMercado = datos.precio(cripto.idCoinGecko),
                    onSeleccion = { cripto = it }
                )
                TipoAlerta.STAKING -> SelectorStaking(staking, datos) { stakingId = it.id }
                TipoAlerta.CARTERA -> Unit
            }

            if (tipo == TipoAlerta.PRECIO || tipo == TipoAlerta.VARIACION) {
                val textos = if (tipo == TipoAlerta.PRECIO) listOf("Supere", "Baje de") else listOf("Suba", "Caiga")
                SelectorSegmentado(
                    opciones = textos,
                    seleccion = if (direccion == DireccionAlerta.ARRIBA) 0 else 1,
                    onSeleccion = { direccion = if (it == 0) DireccionAlerta.ARRIBA else DireccionAlerta.ABAJO }
                )
            }

            when (tipo) {
                TipoAlerta.PRECIO -> CampoEtiquetado("Precio en euros", precio, { precio = it }, sufijo = "€", pista = borrador.ayuda.takeUnless { borrador.yaSeCumple }, numerico = true)
                TipoAlerta.VARIACION -> CampoEtiquetado("Porcentaje", porcentaje, { porcentaje = it }, sufijo = "%", pista = borrador.ayuda, numerico = true)
                TipoAlerta.CARTERA -> CampoEtiquetado("Valor total de tu cartera", objetivoCartera, { objetivoCartera = it }, sufijo = "€", pista = borrador.ayuda, numerico = true)
                TipoAlerta.STAKING -> if (staking != null) {
                    CampoEtiquetado("Valor objetivo", objetivoStaking, { objetivoStaking = it }, sufijo = "€", pista = borrador.ayuda, numerico = true)
                }
                TipoAlerta.PRECIO_MEDIO -> borrador.alerta?.let {
                    Column {
                        Text("Tu precio medio", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatearUmbral(it.umbral), style = EstilosMonera.cifra)
                        Text(borrador.ayuda, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            when (tipo) {
                TipoAlerta.PRECIO -> ElegirLectura(precio) { precio = it }
                TipoAlerta.CARTERA -> ElegirLectura(objetivoCartera) { objetivoCartera = it }
                TipoAlerta.STAKING -> ElegirLectura(objetivoStaking) { objetivoStaking = it }
                TipoAlerta.VARIACION, TipoAlerta.PRECIO_MEDIO -> Unit
            }

            if (problema == null && borrador.resumen.isNotEmpty()) {
                TarjetaDestacada {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            IconosMonera.Campana,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 12.dp, top = 1.dp).size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(borrador.resumen, style = MaterialTheme.typography.bodyMedium)
                            if (dondeLlega.isNotEmpty()) {
                                Text(dondeLlega, style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Avisar solo una vez", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text("Si lo apagas, avisa cada vez que cruce", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = unaVez,
                    onCheckedChange = { unaVez = it },
                    modifier = Modifier.semantics { contentDescription = "Avisar solo una vez" },
                    colors = coloresInterruptor()
                )
            }
        }
        val aviso = problema ?: borrador.ayuda.takeIf { borrador.yaSeCumple }
        PieAcciones(aviso = aviso?.let { { AvisoSuave(it, error = problema != null) } }) {
            BotonPrincipal(
                texto = "Crear alerta",
                icono = null,
                activo = borrador.alerta != null && problema == null,
                onClick = {
                    borrador.alerta?.let { alerta ->
                        alCrear.hacer {
                            creada = true
                            onCrear(alerta.copy(id = idAlerta))
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PildoraTipo(texto: String, elegida: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (elegida) colorBoton() else colorPanel(),
        contentColor = if (elegida) sobreColorBoton() else MaterialTheme.colorScheme.onSurface,
        border = if (elegida) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .semantics { selected = elegida; role = Role.Tab }
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

/** Fila con la posición de staking elegida; al pulsarla sube una hoja con tus stakings activos. */
@Composable
private fun SelectorStaking(staking: Staking?, datos: DatosAlertas, onSeleccion: (Staking) -> Unit) {
    var abierta by rememberSaveable { mutableStateOf(false) }
    if (datos.stakings.isEmpty()) {
        AvisoSuave("Aún no tienes ningún staking")
        return
    }
    Surface(
        onClick = { abierta = true },
        shape = RoundedCornerShape(Medidas.radioPanel),
        color = colorPanel(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            if (staking != null) LogoStaking(staking = staking, tamano = 38.dp)
            Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Posición en staking", style = EstilosMonera.sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = staking?.let { "${nombreStaking(it)} · ${formatearUnidades(it.cantidad)} ${if (it.tipo == TipoStaking.SUBNET) "alpha" else it.simbolo}" } ?: "Elige un staking",
                    style = EstilosMonera.nombre
                )
            }
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Cambiar staking")
        }
    }
    if (abierta) {
        HojaInferior(titulo = "Elige el staking", onCerrar = { abierta = false }) {
            datos.stakings.forEachIndexed { i, s ->
                if (i > 0) Divisor()
                Surface(
                    onClick = { onSeleccion(s); abierta = false },
                    color = colorPanel(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
                        LogoStaking(staking = s, tamano = 36.dp)
                        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(s.nombre, style = EstilosMonera.nombre)
                            Text(
                                "${formatearUnidades(s.cantidad)} ${s.simbolo}",
                                style = EstilosMonera.sub,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Nombre corto de un staking para los textos: «lium SN51», «Solana». */
private fun nombreStaking(s: Staking): String = s.nombre.replace(" · ", " ")

private fun decimal(texto: String): Decimal? = leerNumero(texto)?.takeIf { it > 0 }?.let { it.decimal() }

private fun porcentajeDistancia(umbral: Decimal, actual: Double): String =
    UmbralesAlerta.distancia(umbral, actual.decimal())
        ?.redondearArriba(1)?.let(::formatearPorcentajeAlerta).orEmpty()

private fun calcularBorrador(
    tipo: TipoAlerta,
    direccion: DireccionAlerta,
    cripto: Criptomoneda,
    staking: Staking?,
    precioTexto: String,
    porcentajeTexto: String,
    carteraTexto: String,
    stakingTexto: String,
    unaVez: Boolean,
    datos: DatosAlertas
): Borrador {
    val actual = datos.precio(cripto.idCoinGecko)
    val base = Alerta(
        tipo = tipo,
        direccion = direccion,
        umbral = DECIMAL_CERO,
        moneda = cripto.idCoinGecko,
        nombre = cripto.nombre,
        cripto = cripto.name,
        unaVez = unaVez
    )
    return when (tipo) {
        TipoAlerta.PRECIO -> {
            val umbral = decimal(precioTexto) ?: return Borrador(null, ayudaPrecioActual(actual), "")
            val yaSeCumple = actual != null && if (direccion == DireccionAlerta.ARRIBA) umbral.doble() <= actual else umbral.doble() >= actual
            val ayuda = when {
                actual == null -> ayudaPrecioActual(null)
                yaSeCumple -> "Ya se cumple: ahora está a ${formatearPrecio(actual)}. Avisará en la próxima revisión"
                else -> "Un ${porcentajeDistancia(umbral, actual)} por ${if (direccion == DireccionAlerta.ARRIBA) "encima" else "debajo"} del precio actual"
            }
            val verbo = if (direccion == DireccionAlerta.ARRIBA) "supere los" else "baje de"
            Borrador(base.copy(umbral = umbral), ayuda, "Te avisaremos cuando ${cripto.nombre} $verbo ${formatearUmbral(umbral)}.", yaSeCumple = yaSeCumple)
        }
        TipoAlerta.VARIACION -> {
            val pct = decimal(porcentajeTexto)
            when {
                actual == null -> Borrador(null, ayudaPrecioActual(null), "", "Aún no tenemos el precio de ${cripto.nombre}. Espera un momento.")
                pct == null -> Borrador(null, "Escribe un porcentaje", "")
                direccion == DireccionAlerta.ABAJO && pct >= 100L.decimal() -> Borrador(null, "", "", "Una caída tiene que ser menor del 100 %.")
                else -> {
                    val referencia = actual.decimal()
                    val umbral = UmbralesAlerta.variacion(referencia, pct, direccion)
                    val verbo = if (direccion == DireccionAlerta.ARRIBA) "suba" else "caiga"
                    Borrador(
                        base.copy(umbral = umbral, porcentaje = pct, precioReferencia = referencia),
                        "Desde el precio de ahora: avisará a ${formatearUmbral(umbral)}",
                        "Te avisaremos cuando ${cripto.nombre} $verbo un ${formatearPorcentajeAlerta(pct)} desde ahora (${formatearUmbral(umbral)})."
                    )
                }
            }
        }
        TipoAlerta.PRECIO_MEDIO -> {
            val medio = datos.precioMedio(cripto)
                ?: return Borrador(null, "", "", "No tienes ${cripto.nombre} en tu cartera o no se conoce tu precio medio.")
            val umbral = UmbralesAlerta.redondear(medio.decimal())
            val dir = UmbralesAlerta.direccionHacia(umbral, actual?.let { it.decimal() })
            val ahora = actual?.let { " Ahora está a ${formatearPrecio(it)}." }.orEmpty()
            Borrador(
                base.copy(umbral = umbral, direccion = dir),
                "Se actualiza solo si compras o vendes más ${cripto.simbolo}",
                "Te avisaremos cuando ${cripto.nombre} vuelva a tu precio medio de compra (${formatearUmbral(umbral)}).$ahora"
            )
        }
        TipoAlerta.CARTERA -> {
            val ayuda = if (datos.carteraParcial) "Valor estimado ${formatearEuros(datos.valorCartera)} · faltan precios de " +
                datos.valoracion.faltantes.joinToString(", ")
            else "Ahora vale ${formatearEuros(datos.valorCartera)} · incluye Earn"
            if (datos.posicionesCartera.isEmpty()) return Borrador(null, ayuda, "", "Tu cartera está vacía: añade alguna operación primero.")
            // Si el servidor no puede valorar algo, no podría vigilar la cartera entera: mejor no crearla que avisar en falso
            if (!datos.servidorPuedeValorarla) return Borrador(null, ayuda, "",
                "Falta la cotización de alguna cripto: usa alertas de precio o de staking.")
            val objetivo = decimal(carteraTexto) ?: return Borrador(null, ayuda, "")
            val dir = UmbralesAlerta.direccionHacia(objetivo, datos.valorCartera.decimal())
            val verbo = if (dir == DireccionAlerta.ARRIBA) "alcance los" else "baje de"
            Borrador(
                Alerta(
                    tipo = tipo, direccion = dir, umbral = objetivo, nombre = "Tu cartera", unaVez = unaVez,
                    objetivo = objetivo, posiciones = datos.posicionesCartera
                ),
                ayuda,
                "Te avisaremos cuando tu cartera, con Earn incluido, $verbo ${formatearUmbral(objetivo)}."
            )
        }
        TipoAlerta.STAKING -> {
            if (staking == null) return Borrador(null, "", "")
            val valor = datos.precios.valor(staking)
            val ayuda = valor?.let { "Ahora vale ${formatearEuros(it)}" } ?: "Buscando el precio…"
            val objetivo = decimal(stakingTexto) ?: return Borrador(null, ayuda, "")
            val umbral = UmbralesAlerta.staking(objetivo, staking.cantidad.decimal()) ?: return Borrador(null, ayuda, "")
            val subnet = staking.tipo == TipoStaking.SUBNET
            val moneda = if (subnet) staking.idCoinGecko ?: "subnet-${staking.netuid}" else staking.criptomoneda?.idCoinGecko
                ?: return Borrador(null, ayuda, "", "No sabemos el precio de este staking.")
            val dir = UmbralesAlerta.direccionHacia(objetivo, valor?.let { it.decimal() })
            Borrador(
                Alerta(
                    tipo = tipo, direccion = dir, umbral = umbral, moneda = moneda, nombre = nombreStaking(staking),
                    cripto = staking.criptomoneda?.name, unaVez = unaVez, objetivo = objetivo,
                    stakingId = staking.id, netuid = if (subnet) staking.netuid else null
                ),
                ayuda,
                "Te avisaremos cuando tu staking en ${nombreStaking(staking)} ${if (dir == DireccionAlerta.ARRIBA) "valga" else "baje a"} ${formatearUmbral(objetivo)}."
            )
        }
    }
}

private fun ayudaPrecioActual(actual: Double?): String =
    actual?.let { "Ahora está a ${formatearPrecio(it)}" } ?: "Buscando el precio actual…"
