package com.josemanuel.monera.data.alertas

import com.josemanuel.monera.data.Decimal
import com.josemanuel.monera.data.absoluto
import com.josemanuel.monera.data.cifrasSignificativas
import com.josemanuel.monera.data.decimal
import com.josemanuel.monera.data.decimalDeTexto
import com.josemanuel.monera.data.doble
import com.josemanuel.monera.data.entre
import com.josemanuel.monera.data.minus
import com.josemanuel.monera.data.plus
import com.josemanuel.monera.data.redondearArriba
import com.josemanuel.monera.data.signo
import com.josemanuel.monera.data.textoExacto
import com.josemanuel.monera.data.times

/** Qué vigila una alerta. El backend (Cloud Functions en Python) las revisa cada 5 minutos. */
enum class TipoAlerta { PRECIO, VARIACION, PRECIO_MEDIO, CARTERA, STAKING }

/** ARRIBA: avisar cuando el valor llegue o supere el umbral. ABAJO: cuando baje hasta él. */
enum class DireccionAlerta { ARRIBA, ABAJO }

/**
 * ACTIVA: vigilando. DISPARADA: avisó y espera a volver atrás para rearmarse (alertas repetibles).
 * AVISADA: avisó y queda en pausa (alertas de una vez). PAUSADA: la paró el usuario.
 */
enum class EstadoAlerta { ACTIVA, DISPARADA, AVISADA, PAUSADA }

/**
 * Qué pasó con la notificación del último aviso (lo escribe el servidor, C3).
 * SIN_CONFIRMAR: se intentó enviar y no consta la respuesta de Firebase; no se da por entregado.
 */
enum class EnvioAviso { ENVIADO, SIN_CONFIRMAR, FALLIDO, SIN_DISPOSITIVO }

/**
 * Una alerta del usuario, en Firestore: usuarios/{uid}/alertas/{id}.
 *
 * Todas se guardan como «avisar cuando el valor cruce [umbral] euros»: la app calcula ese umbral al crearla
 * (el precio de ahora menos un 5 %, el precio medio, el objetivo ÷ las unidades en staking) y lo recalcula si
 * cambian tus operaciones o tu staking. Las de cartera guardan además las unidades de cada moneda.
 */
data class Alerta(
    val id: String = "",
    val tipo: TipoAlerta,
    val direccion: DireccionAlerta,
    /** Umbral exacto en euros (precio de una unidad, o valor total en las de cartera). */
    val umbral: Decimal,
    val estado: EstadoAlerta = EstadoAlerta.ACTIVA,
    /** Id de CoinGecko de la moneda vigilada («bitcoin», «celium»…). null en las de cartera. */
    val moneda: String? = null,
    /** Nombre que sale en la notificación: «Bitcoin», «lium SN51». */
    val nombre: String = "",
    /** Nombre de la [com.josemanuel.monera.data.Criptomoneda] para el logo (BITCOIN…), si es del catálogo. */
    val cripto: String? = null,
    /** true: avisa una vez y queda en pausa. false: avisa cada vez que cruce (con un margen del 1 %). */
    val unaVez: Boolean = true,
    /** Alertas de subida o caída: el porcentaje y el precio desde el que se cuenta. */
    val porcentaje: Decimal? = null,
    val precioReferencia: Decimal? = null,
    /** Alertas de staking y cartera: el valor total que quieres alcanzar, en euros. */
    val objetivo: Decimal? = null,
    /** Alertas de cartera: unidades de cada moneda (id de CoinGecko), con lo que está en Earn. */
    val posiciones: Map<String, Decimal> = emptyMap(),
    /** Alertas de staking: la posición vigilada y, si es una subnet, su número (respaldo de precio). */
    val stakingId: String? = null,
    val netuid: Int? = null,
    val creada: Long = 0,
    val ultimoAviso: Long? = null,
    /** Resultado del envío del último aviso y a cuántos móviles llegó (lo escribe el servidor). */
    val envio: EnvioAviso? = null,
    val envioMoviles: Int? = null
) {
    val vigilando: Boolean get() = estado == EstadoAlerta.ACTIVA || estado == EstadoAlerta.DISPARADA

    /** Precio al que una alerta repetible que ya avisó se vuelve a armar (1 % más atrás del umbral). */
    val precioRearme: Decimal
        get() = if (direccion == DireccionAlerta.ARRIBA) umbral * decimalDeTexto("0.99")!! else umbral * decimalDeTexto("1.01")!!

    /** Campos tal como se guardan en Firestore. Los importes van como texto exacto y umbralNum como número para consultar. */
    fun aMapa(): Map<String, Any?> = buildMap {
        put("tipo", tipo.name)
        put("direccion", direccion.name)
        put("umbral", umbral.textoExacto())
        put("umbralNum", umbral.doble())
        put("estado", estado.name)
        put("unaVez", unaVez)
        put("nombre", nombre)
        put("creada", creada)
        moneda?.let { put("moneda", it) }
        cripto?.let { put("cripto", it) }
        porcentaje?.let { put("porcentaje", it.textoExacto()) }
        precioReferencia?.let { put("precioReferencia", it.textoExacto()) }
        objetivo?.let { put("objetivo", it.textoExacto()) }
        if (posiciones.isNotEmpty()) put("posiciones", posiciones.mapValues { it.value.textoExacto() })
        stakingId?.let { put("stakingId", it) }
        netuid?.let { put("netuid", it.toLong()) }
    }

    companion object {
        /** Lee una alerta de Firestore. Devuelve null si le falta algo imprescindible. */
        fun desdeMapa(id: String, datos: Map<String, Any?>): Alerta? {
            val tipo = enumOrNull<TipoAlerta>(datos["tipo"]) ?: return null
            val umbral = decimalOrNull(datos["umbral"]) ?: return null
            return Alerta(
                id = id,
                tipo = tipo,
                direccion = enumOrNull<DireccionAlerta>(datos["direccion"]) ?: DireccionAlerta.ARRIBA,
                umbral = umbral,
                estado = enumOrNull<EstadoAlerta>(datos["estado"]) ?: EstadoAlerta.ACTIVA,
                moneda = datos["moneda"] as? String,
                nombre = datos["nombre"] as? String ?: "",
                cripto = datos["cripto"] as? String,
                unaVez = datos["unaVez"] as? Boolean ?: true,
                porcentaje = decimalOrNull(datos["porcentaje"]),
                precioReferencia = decimalOrNull(datos["precioReferencia"]),
                objetivo = decimalOrNull(datos["objetivo"]),
                posiciones = (datos["posiciones"] as? Map<*, *>).orEmpty()
                    .mapNotNull { (k, v) -> (k as? String)?.let { clave -> decimalOrNull(v)?.let { clave to it } } }.toMap(),
                stakingId = datos["stakingId"] as? String,
                netuid = (datos["netuid"] as? Number)?.toInt(),
                creada = (datos["creada"] as? Number)?.toLong() ?: 0,
                ultimoAviso = (datos["ultimoAviso"] as? Number)?.toLong(),
                envio = enumOrNull<EnvioAviso>(datos["envio"]),
                envioMoviles = (datos["envioMoviles"] as? Number)?.toInt()
            )
        }

        private inline fun <reified T : Enum<T>> enumOrNull(valor: Any?): T? =
            (valor as? String)?.let { texto -> enumValues<T>().firstOrNull { it.name == texto } }

        private fun decimalOrNull(valor: Any?): Decimal? = when (valor) {
            is String -> decimalDeTexto(valor)
            is Long -> valor.decimal()
            is Int -> valor.toLong().decimal()
            is Number -> valor.toDouble().takeIf { it.isFinite() }?.decimal()
            else -> null
        }
    }
}

/** Cálculos de umbrales, con la misma precisión decimal que el MotorFinanciero. */
object UmbralesAlerta {
    private val CIEN = 100L.decimal()
    private val UNO = 1L.decimal()

    /** «Caiga un 5 %» desde 1.368 € → 1.299,60 €. «Suba un 5 %» → 1.436,40 €. */
    fun variacion(precioActual: Decimal, porcentaje: Decimal, direccion: DireccionAlerta): Decimal {
        val factor = if (direccion == DireccionAlerta.ARRIBA) UNO + porcentaje.entre(CIEN) else UNO - porcentaje.entre(CIEN)
        return redondear(precioActual * factor)
    }

    /** Precio por unidad al que la posición de staking vale el objetivo: 500 € ÷ 27,36 alpha. */
    fun staking(objetivo: Decimal, unidades: Decimal): Decimal? =
        if (unidades.signo() <= 0) null else redondear(objetivo.entre(unidades))

    /** La dirección natural según el precio de ahora: si el umbral está por encima, ARRIBA. */
    fun direccionHacia(umbral: Decimal, actual: Decimal?): DireccionAlerta =
        if (actual == null || umbral >= actual) DireccionAlerta.ARRIBA else DireccionAlerta.ABAJO

    /** Cuánto falta, en % del valor actual: de 54.210 € a 60.000 € faltan un 10,68 %. */
    fun distancia(umbral: Decimal, actual: Decimal): Decimal? =
        if (actual.signo() <= 0) null else (umbral - actual).absoluto().entre(actual) * CIEN

    /** 2 decimales a partir de 1 €; para precios pequeños, 8 cifras significativas. */
    fun redondear(valor: Decimal): Decimal =
        if (valor.absoluto() >= UNO) valor.redondearArriba(2)
        else valor.cifrasSignificativas(8)
}

/**
 * Las alertas que dependen de tus datos (precio medio, staking, cartera) se recalculan cuando cambian.
 * Devuelve, por id, la alerta con los valores nuevos; solo las que han cambiado de verdad.
 */
fun alertasARecalcular(
    alertas: List<Alerta>,
    precioMedio: (moneda: String) -> Decimal?,
    unidadesStaking: (stakingId: String) -> Decimal?,
    posicionesCartera: Map<String, Decimal>
): List<Alerta> = alertas.mapNotNull { alerta ->
    if (!alerta.vigilando && alerta.estado != EstadoAlerta.PAUSADA) return@mapNotNull null
    val nueva = when (alerta.tipo) {
        // Sin precio medio (lo vendiste todo o no se conoce su coste) no hay objetivo: se pausa (C10)
        TipoAlerta.PRECIO_MEDIO -> alerta.moneda?.let(precioMedio)?.let { alerta.copy(umbral = UmbralesAlerta.redondear(it)) }
            ?: pausar(alerta)
        TipoAlerta.STAKING -> {
            val unidades = alerta.stakingId?.let(unidadesStaking)
            val objetivo = alerta.objetivo
            when {
                unidades == null -> pausar(alerta) // Staking retirado
                objetivo == null -> null
                else -> UmbralesAlerta.staking(objetivo, unidades)?.let { alerta.copy(umbral = it) }
            }
        }
        // Cartera vacía: el servidor seguiría con las unidades de antes, así que se pausa (C10)
        TipoAlerta.CARTERA -> if (posicionesCartera.isEmpty()) pausar(alerta) else alerta.copy(posiciones = posicionesCartera)
        else -> null
    } ?: return@mapNotNull null
    val igual = nueva.umbral.compareTo(alerta.umbral) == 0 && nueva.estado == alerta.estado &&
        nueva.posiciones.keys == alerta.posiciones.keys &&
        nueva.posiciones.all { (k, v) -> alerta.posiciones[k]?.compareTo(v) == 0 }
    if (igual) null else nueva
}

/** La alerta en pausa si aún vigila; null si ya estaba parada (no hay nada que guardar). */
private fun pausar(alerta: Alerta): Alerta? = if (alerta.vigilando) alerta.copy(estado = EstadoAlerta.PAUSADA) else null
