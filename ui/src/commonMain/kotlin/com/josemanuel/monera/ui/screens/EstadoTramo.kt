package com.josemanuel.monera.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.PeriodoGrafica
import com.josemanuel.monera.data.Tramo
import com.josemanuel.monera.data.ValoracionCartera
import com.josemanuel.monera.data.Visitas
import com.josemanuel.monera.data.earn.PreciosEarn
import com.josemanuel.monera.data.earn.Staking
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.data.valorarCartera
import com.josemanuel.monera.ui.components.DibujoCuenta
import com.josemanuel.monera.ui.components.Frenada
import com.josemanuel.monera.ui.components.OCULTO
import com.josemanuel.monera.ui.components.movimientoReducido
import com.josemanuel.monera.viewmodel.EstadoHistorico
import com.josemanuel.monera.viewmodel.EstadoPreciosDia
import com.josemanuel.monera.viewmodel.MercadoUiState
import kotlinx.coroutines.delay

/** Lo que se veía en un momento: lo que abarcaba la gráfica, el tramo y el dibujo. De ahí parte el cambio a otro tramo. */
@Immutable
internal class Escena(
    val desde: Long, val hasta: Long, val a: Long, val b: Long, val dibujo: DibujoCuenta?,
    /** El tramo llega hasta ahora mismo, aunque «ahora» avance mientras se cambia de uno a otro. */
    val hastaAhora: Boolean
)

/**
 * Qué parte de tu historia se está mirando en Cartera. La gráfica abarca un [periodo] hasta ahora o unas fechas
 * ([libre]) y, dentro, se puede elegir un trozo ([elegido]). Vive por encima de las pantallas: al abrir una
 * criptomoneda se ve su cuenta de ese mismo tramo, y al volver sigue ahí.
 */
@Stable
class EstadoTramo internal constructor(
    periodo: PeriodoGrafica?, libre: Tramo?, elegido: Tramo?,
    /** El periodo que se veía antes de acercar la gráfica a unas fechas; null si no se ha acercado sola. */
    private var antes: PeriodoGrafica? = null
) {
    constructor() : this(PeriodoGrafica.TODO, null, null)

    /** null si la gráfica abarca unas fechas y no un periodo hasta ahora. */
    var periodo by mutableStateOf(periodo)
        private set
    internal var libre by mutableStateOf(libre)
        private set

    /** El trozo elegido dentro de lo que se ve; null si se mira todo lo que abarca la gráfica. */
    var elegido by mutableStateOf(elegido)
        private set

    /** true mientras se arrastra: las cifras van con el dedo, y lo que tarda (pedir precios, ordenar) espera. */
    var moviendo by mutableStateOf(false)
        private set

    /** Cambia cada vez que se elige otro tramo sin arrastrar: la gráfica pasa del uno al otro. */
    internal var cambios by mutableIntStateOf(0)
        private set
    internal var visible: Escena? = null
    internal var origen: Escena? = null

    /** Lo que abarca la gráfica. */
    fun ventana(calculo: CalculoTramo): Tramo = libre ?: calculo.tramoDe(periodo ?: PeriodoGrafica.TODO)

    /** El tramo cuya cuenta se mira. */
    fun tramo(calculo: CalculoTramo): Tramo = elegido ?: ventana(calculo)

    /** true si no se mira la cuenta entera. */
    val acotado: Boolean get() = elegido != null || libre != null || periodo != PeriodoGrafica.TODO

    private fun cambiar(periodo: PeriodoGrafica?, libre: Tramo?, elegido: Tramo?, antes: PeriodoGrafica? = null) {
        origen = visible
        this.antes = antes
        this.periodo = periodo
        this.libre = libre
        this.elegido = elegido
        moviendo = false
        cambios++
    }

    fun ver(periodo: PeriodoGrafica) = cambiar(periodo, null, null)

    /** Un tramo con nombre llena la gráfica. */
    fun ver(tramo: Tramo) = cambiar(null, tramo, null)

    /** Unas fechas se eligen dentro de toda la historia, o de cerca si son pocos días. */
    fun elegir(tramo: Tramo, calculo: CalculoTramo) {
        val todo = Tramo(calculo.principio)
        val cerca = ventanaPara(tramo, todo, calculo.ahora)
        val nuevo = if (cerca == todo) PeriodoGrafica.TODO else null
        cambiar(
            nuevo, cerca.takeIf { nuevo == null },
            tramo.takeIf { it != cerca && !(it.desde <= cerca.desde && it.fin(calculo.ahora) >= cerca.fin(calculo.ahora)) },
            antes = if (nuevo == null) periodo ?: antes ?: PeriodoGrafica.TODO else null
        )
    }

    /** Sin tramo se ve lo mismo que antes de elegirlo: las fechas a las que se acercó la gráfica no las ha pedido nadie. */
    fun quitar() = antes.let { a -> if (a != null) cambiar(a, null, null) else cambiar(periodo, libre, null) }

    fun ampliar() { elegido?.let { cambiar(null, it, null) } }

    /** El dedo, el ratón o el teclado mueven el tramo de [a] a [b]; si es todo lo que se ve, no hay tramo. */
    internal fun mover(a: Long, b: Long, acabado: Boolean, desde: Long, hasta: Long, ahora: Long) {
        origen = null
        moviendo = !acabado
        elegido = if (a <= desde && b >= hasta) null else Tramo(a, b.takeIf { it < ahora })
    }

    companion object {
        val Guardar = listSaver<EstadoTramo, Any>(
            { e -> listOf(e.periodo?.name.orEmpty(), e.libre?.desde ?: -1L, e.libre?.hasta ?: -1L, e.elegido?.desde ?: -1L, e.elegido?.hasta ?: -1L, e.antes?.name.orEmpty()) },
            { l ->
                fun tramo(i: Int) = (l[i] as Long).takeIf { it >= 0 }?.let { Tramo(it, (l[i + 1] as Long).takeIf { h -> h >= 0 }) }
                fun periodo(i: Int) = PeriodoGrafica.entries.find { it.name == l[i] }
                EstadoTramo(periodo(0), tramo(1), tramo(3), periodo(5))
            }
        )
    }
}

/** Un tramo por cuenta de usuario: al cambiar de cuenta se empieza por el principio. */
@Composable
fun recordarEstadoTramo(uid: String?): EstadoTramo = rememberSaveable(uid, saver = EstadoTramo.Guardar) { EstadoTramo() }

/**
 * Cuándo terminó la visita anterior de esta cuenta en este dispositivo; null la primera vez. Mientras se usa la app se
 * apunta cada minuto que sigue en uso, y al volver después de una hora empieza otra visita.
 */
@Composable
fun recordarUltimaVisita(uid: String?, leer: (uid: String) -> String?, guardar: (uid: String, texto: String) -> Unit): Long? {
    var visitas by remember(uid) { mutableStateOf(uid?.let { Visitas.leer(leer(it)) }) }
    val enUso = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(uid, enUso) {
        while (uid != null && enUso) {
            visitas = Visitas.conActividad(visitas, ahoraMs()).also { guardar(uid, it.texto()) }
            delay(60_000)
        }
    }
    return visitas?.anterior
}

/** Todo lo que enseña Cartera, ya calculado para el tramo que se mira. */
@Immutable
class VistaCartera internal constructor(
    val calculo: CalculoTramo,
    val valoracion: ValoracionCartera,
    /** El tramo que se ve ahora mismo, también a mitad de un cambio, y su cuenta. */
    val tramo: Tramo,
    val cuenta: GraficaCartera,
    val palabras: PalabrasCuenta?,
    val filas: List<FilaCuenta>,
    /** null si no hay nada que dibujar. */
    val dibujo: DibujoCuenta?,
    /** Lo que se ve en la gráfica, de un lado a otro. */
    val desde: Long,
    val hasta: Long,
    /** false mientras se arrastra o la gráfica pasa de un periodo a otro. */
    val quieta: Boolean,
    /** Se están descargando los precios del periodo pedido. */
    val cargando: Boolean,
    /** La gráfica del periodo pedido, para decir por qué no se ve. */
    val grafica: GraficaCartera,
    /** «El saldo subió…, pero perdiste dinero», solo cuando pasa; y lo que haya que saber de las cifras. */
    val saldoEnganoso: String?,
    val aviso: String?,
    val ids: Set<String>,
    val diasHistorico: Int?
) {
    val total: Boolean get() = palabras?.total ?: true
    val a: Long get() = tramo.desde.coerceIn(desde, hasta)
    val b: Long get() = tramo.fin(calculo.ahora).coerceIn(desde, hasta)
}

private const val CAMBIO_MS = 460

/** El motor con el que se calcula cualquier tramo; se rehace cuando cambian las operaciones o los precios. */
@Composable
fun recordarCalculo(
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    estadoMercado: MercadoUiState,
    historicos: Map<String, EstadoHistorico>,
    preciosDia: Map<Long, EstadoPreciosDia>
): CalculoTramo {
    val exito = estadoMercado as? MercadoUiState.Exito
    return remember(operaciones, stakings, preciosEarn, exito, historicos, preciosDia) {
        val actualizado = exito?.actualizado ?: ahoraMs()
        CalculoTramo(
            operaciones, stakings, preciosEarn, exito?.monedas.orEmpty(), actualizado, historicos, preciosDia,
            // Con precios guardados, «ahora» es cuando se guardaron
            ahora = if (exito != null && exito.aviso == null) maxOf(ahoraMs(), actualizado) else actualizado
        )
    }
}

/** Pide los precios exactos de los extremos de [tramo] que falten, cuando ya no se está moviendo. */
@Composable
fun CargarPreciosDelTramo(calculo: CalculoTramo, tramo: Tramo, activo: Boolean, onCargar: suspend (ids: Set<String>, instantes: Collection<Long>) -> Unit) {
    val faltan = if (activo) remember(calculo, tramo) { calculo.preciosQuePedir(tramo) } else emptyList()
    LaunchedEffect(faltan, calculo.ids, LocalRecarga.current.revision) {
        if (faltan.isEmpty()) return@LaunchedEffect
        // Con el teclado se pasa por muchos días seguidos: solo cuenta en el que se para
        delay(250)
        onCargar(calculo.ids, faltan)
    }
}

/**
 * La cuenta del tramo que se mira, para el móvil y para el ordenador. Pide los históricos y los precios de los extremos,
 * y al cambiar de tramo pasa por todos los de en medio, para que se vea de dónde sale cada cifra.
 */
@Composable
fun recordarVistaCartera(
    operaciones: List<OperacionEntity>,
    stakings: List<Staking>,
    preciosEarn: PreciosEarn,
    estadoMercado: MercadoUiState,
    historicos: Map<String, EstadoHistorico>,
    onCargarHistoricos: suspend (ids: Set<String>, dias: Int) -> Unit,
    preciosDia: Map<Long, EstadoPreciosDia>,
    onCargarPreciosDia: suspend (ids: Set<String>, instantes: Collection<Long>) -> Unit,
    estado: EstadoTramo,
    ocultos: Boolean
): VistaCartera {
    val exito = estadoMercado as? MercadoUiState.Exito
    val monedas: List<MonedaMercado> = exito?.monedas.orEmpty()
    // Una sola valoración (B3): lo mismo que ven Staking y Alertas. Un precio que falta deja la valoración parcial, no a cero
    val valoracion = remember(operaciones, stakings, monedas, preciosEarn) { valorarCartera(operaciones, stakings, monedas, preciosEarn) }
    val calculo = recordarCalculo(operaciones, stakings, preciosEarn, estadoMercado, historicos, preciosDia)
    val ahora = calculo.ahora
    val ventana = estado.ventana(calculo)
    val elegido = estado.elegido

    val dias = remember(calculo, ventana) { calculo.historicoPara(ventana)?.dias }
    LaunchedEffect(dias, calculo.ids, exito?.actualizado, LocalRecarga.current.revision) {
        if (dias != null && calculo.ids.isNotEmpty()) onCargarHistoricos(calculo.ids, dias)
    }
    // Los periodos de siempre no piden nada más: sus precios ya llegan con el histórico o con el listado
    CargarPreciosDelTramo(calculo, elegido ?: ventana, exito != null && !estado.moviendo && (elegido != null || estado.libre != null), onCargarPreciosDia)

    val grafica = remember(calculo, ventana, estadoMercado) {
        when (estadoMercado) {
            is MercadoUiState.Exito -> calculo.grafica(ventana)
            is MercadoUiState.Cargando -> GraficaCartera(emptyList(), null, EstadoGrafica.CARGANDO, false)
            is MercadoUiState.Error -> GraficaCartera(emptyList(), null, EstadoGrafica.SIN_DATOS, false)
        }
    }
    val cargando = grafica.estado == EstadoGrafica.CARGANDO
    val dibujo = remember(grafica) {
        if (grafica.puntos.size < 2 || grafica.puntos.none { it.valor > 0 }) null
        else DibujoCuenta(grafica.puntos, grafica.flujos, grafica.desglose?.inicial ?: grafica.puntos.first().valor)
    }
    // Si los precios no llegan tan atrás, se ve lo que hay
    val desdeVentana = maxOf(ventana.desde, dibujo?.desde ?: ventana.desde)
    val destino = Escena(desdeVentana, ventana.fin(ahora), (elegido ?: ventana).desde.coerceAtLeast(desdeVentana), (elegido ?: ventana).fin(ahora), dibujo, (elegido ?: ventana).fin(ahora) >= ahora)

    val reducido = movimientoReducido()
    val avance = remember(estado.cambios) { Animatable(if (estado.origen == null || reducido) 1f else 0f) }
    LaunchedEffect(avance, cargando) {
        // Mientras llegan los precios del periodo nuevo se sigue viendo el de antes
        if (!cargando && avance.value < 1f) avance.animateTo(1f, tween(CAMBIO_MS, easing = Frenada))
        if (!cargando) estado.origen = null
    }
    val origen = estado.origen
    val k = avance.value.toDouble()
    val escena = if (origen == null || k >= 1.0) destino else {
        fun entre(x: Long, y: Long) = x + ((y - x) * k).toLong()
        // De los dos dibujos, el que abarca más: al acercarse, el de antes; al alejarse, el nuevo
        val mayor = listOfNotNull(origen.dibujo, destino.dibujo).maxByOrNull { it.hasta - it.desde }
        if (k <= 0.0) Escena(origen.desde, origen.hasta, origen.a, origen.b, origen.dibujo ?: mayor, origen.hastaAhora)
        else Escena(entre(origen.desde, destino.desde), entre(origen.hasta, destino.hasta), entre(origen.a, destino.a), entre(origen.b, destino.b), mayor, origen.hastaAhora && destino.hastaAhora)
    }
    SideEffect { estado.visible = escena }

    val quieta = escena === destino
    val tramo = if (quieta) elegido ?: ventana else Tramo(escena.a, escena.b.takeIf { it < ahora && !escena.hastaAhora })
    val cuenta = remember(calculo, tramo, grafica) {
        if (exito == null) grafica
        else (if (tramo == ventana || (cargando && origen == null)) grafica else calculo.cuenta(tramo))
            .conCuentaDeSiempre(tramo == calculo.todo(), operaciones, stakings, preciosEarn, calculo.ahora)
    }
    val desdeCero = calculo.primera.let { it != null && tramo.desde <= it }
    val palabras = remember(cuenta, tramo) {
        // Si los precios no llegan hasta el principio del tramo, la fecha es la del primero que hay
        cuenta.desglose?.let { d -> palabrasDe(if (desdeCero) tramo else tramo.copy(desde = maxOf(tramo.desde, d.desde)), d, desdeCero, ahora) }
    }
    val total = palabras?.total ?: (desdeCero && tramo.hasta == null)

    val asentado = quieta && !estado.moviendo
    val sinOrden = remember(valoracion, cuenta, total) {
        if (total || cuenta.desglose == null) filasDeCuenta(valoracion, cuenta, total, operaciones, stakings, preciosEarn, calculo.ahora, historicos)
        else filasDelTramo(cuenta, operaciones, tramo, ahora)
    }
    // Mientras se arrastra cada fila se queda en su sitio: si se cruzaran a cada paso no se podría leer ninguna
    val orden = remember { mutableStateOf(emptyMap<String, Int>()) }
    if (asentado || orden.value.isEmpty()) SideEffect { orden.value = sinOrden.withIndex().associate { (i, f) -> f.clave to i } }
    val filas = if (asentado) sinOrden else sinOrden.sortedBy { orden.value[it.clave] ?: Int.MAX_VALUE }

    // Se dice cuando el tramo está quieto, para no leerlo a medias; mientras se mueve se queda lo último
    val ultimaFrase = remember { mutableStateOf<String?>(null) }
    val frase = if (asentado) remember(cuenta, ocultos) { cuenta.desglose?.let { d -> saldoEnganoso(d) { if (ocultos) "$OCULTO €" else formatearEuros(it) } } } else ultimaFrase.value
    SideEffect { ultimaFrase.value = frase }

    val estimados = textoEstimados(cuenta, tramo, ahora)
    val aviso = when {
        !asentado -> null
        cuenta.estado == EstadoGrafica.PARCIAL && cuenta.desglose != null -> "${cuenta.limitacion ?: "Histórico parcial"}, desde el ${formatearFechaPatron(cuenta.desglose!!.desde, "d MMM yyyy")}"
        estimados != null -> estimados
        calculo.aproximado(tramo) && (elegido != null || estado.libre != null) -> "Con los precios de esa semana: los de ese día no se han podido cargar"
        else -> null
    }
    return VistaCartera(
        calculo, valoracion, tramo, cuenta, palabras, filas, escena.dibujo, escena.desde, escena.hasta,
        quieta = quieta && !cargando, cargando = cargando, grafica = grafica, saldoEnganoso = frase, aviso = aviso, ids = calculo.ids, diasHistorico = dias
    )
}

/** Las operaciones de una cripto dentro de un tramo, para saber si hubo alguna. */
internal fun operacionesEn(operaciones: List<OperacionEntity>, tramo: Tramo, ahora: Long): Map<Criptomoneda?, Int> =
    operaciones.filter { it.fecha in tramo.desde..tramo.fin(ahora) }.groupingBy { Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda) }.eachCount()
