package com.josemanuel.monera.data.amigos

import com.josemanuel.monera.ui.screens.ahoraMs
import com.josemanuel.monera.ui.screens.formatearFechaPatron
import com.josemanuel.monera.ui.screens.formatearNumero
import com.josemanuel.monera.ui.screens.inicioSemana
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Un hecho de un amigo que el resumen puede comentar. */
data class HechoAmigo(val uid: String, val nombre: String, val hecho: String)

/** Todo lo que se sabe de la semana, calculado en el móvil. La IA solo lo redacta. */
data class DatosSemana(
    val cambioPorcentaje: Double?,
    val cambioEuros: Double?,
    val operaciones: List<String>,
    val composicion: List<PorcentajeCripto>,
    val estilo: EstiloInversor?,
    val rachaSemanas: Int,
    val hechosAmigos: List<HechoAmigo>,
    val experiencia: String?,
    val objetivo: String?,
    /** Dinero que el usuario añadió (o retiró, en negativo) en la semana: no es ganancia. */
    val aportacion: Double? = null
)

/** Precios de cada cripto (por id de CoinGecko) al empezar una semana, guardados en el móvil. */
@Serializable
data class PreciosLunes(val semana: Long, val precios: Map<String, Double>)

@Serializable
data class LineaAmigo(val uid: String? = null, val texto: String)

@Serializable
data class ResumenSemanal(
    val semana: Long,
    val etiqueta: String,
    val cambioPorcentaje: Double? = null,
    val cambioEuros: Double? = null,
    val tuSemana: String,
    val amigos: List<LineaAmigo> = emptyList(),
    val pregunta: String,
    val porIA: Boolean
)

/** Dónde se guardan los resúmenes. En la app, SharedPreferences; en las pruebas, un mapa en memoria. */
interface AlmacenResumenes {
    fun leer(clave: String): String?
    fun escribir(clave: String, valor: String)
    fun borrar(clave: String)
}

/** Escribe el texto del resumen de una semana. Devuelve null si no puede (sin conexión, sin IA activada…). */
fun interface RedactorResumen {
    suspend fun redactar(semana: Long, etiqueta: String, datos: DatosSemana): ResumenSemanal?
}

/**
 * Resumen semanal de tu cartera y de lo que comparten tus amigos.
 * Lo redacta Gemini con Firebase AI Logic; si no está disponible (sin conexión o sin activar en la consola),
 * se escribe uno automático con los mismos datos. Se guardan los de las últimas 8 semanas en el móvil,
 * **por separado para cada cuenta** (clave `resumenes_{uid}`), para que dos cuentas en el mismo móvil
 * no vean los resúmenes de la otra.
 *
 * @param sesionActual uid de la cuenta con la sesión abierta en este momento, o null sin sesión.
 */
class ResumenRepository(
    private val almacen: AlmacenResumenes,
    private val sesionActual: () -> String?,
    /** Quien redacta con IA. En el iPhone no hay: siempre se escribe el resumen automático. */
    private val redactor: RedactorResumen = RedactorResumen { _, _, _ -> null }
) {

    // Lee también lo que guardaba Android con Gson (sin nulos y con los mismos nombres de campo)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    init {
        // Antes había una sola lista para todo el móvil, sin saber de qué cuenta era cada resumen.
        // No se puede asignar a nadie con seguridad, así que se borra: el de esta semana se vuelve a escribir.
        almacen.borrar(CLAVE_ANTIGUA)
    }

    /** Resúmenes guardados de una cuenta, del más antiguo al más reciente. */
    fun guardados(uid: String): List<ResumenSemanal> {
        val json = almacen.leer(clave(uid)) ?: return emptyList()
        return runCatching { this.json.decodeFromString<List<ResumenSemanal>>(json) }
            .getOrNull().orEmpty().sortedBy { it.semana }
    }

    private fun guardar(uid: String, resumen: ResumenSemanal) {
        val lista = (guardados(uid).filter { it.semana != resumen.semana } + resumen).sortedBy { it.semana }.takeLast(8)
        almacen.escribir(clave(uid), json.encodeToString(lista))
    }

    /** Precios guardados de cada cripto al empezar la semana [semana] de la cuenta [uid] (solo los de la última). */
    fun preciosLunes(uid: String, semana: Long): Map<String, Double> {
        val guardado = almacen.leer(clavePrecios(uid)) ?: return emptyMap()
        return runCatching { json.decodeFromString<PreciosLunes>(guardado) }.getOrNull()
            ?.takeIf { it.semana == semana }?.precios.orEmpty()
    }

    /**
     * Fija los precios del inicio de la semana: los ya guardados no se cambian, para que «al empezar» quede
     * igual toda la semana aunque otra fuente dé otra cifra. Una semana nueva sustituye a la anterior.
     */
    fun guardarPreciosLunes(uid: String, semana: Long, nuevos: Map<String, Double>) {
        if (sesionActual() != uid || nuevos.isEmpty()) return
        val validos = nuevos.filterValues { it.isFinite() && it > 0 }
        val actuales = preciosLunes(uid, semana)
        val juntos = validos + actuales
        if (juntos == actuales) return
        almacen.escribir(clavePrecios(uid), json.encodeToString(PreciosLunes(semana, juntos)))
    }

    /** Si la cuenta [uid] ha elegido que la IA redacte su resumen. Desactivado mientras no lo active. */
    fun usaIA(uid: String): Boolean = almacen.leer(claveIA(uid)) == "1"

    fun cambiarUsoIA(uid: String, activar: Boolean) {
        if (sesionActual() != uid) return
        almacen.escribir(claveIA(uid), if (activar) "1" else "0")
    }

    /**
     * El resumen de esta semana de la cuenta [uid]: el guardado si ya existe y lo escribió la IA; si no, se genera.
     * Sin la IA activada se escribe en el móvil y no sale ningún dato. Con ella, solo sale lo de [DatosParaIA].
     * Devuelve null si [uid] no es la cuenta con la sesión abierta, también cuando la sesión cambia mientras
     * se escribe: en ese caso el resultado se descarta y no se guarda en ninguna cuenta.
     */
    suspend fun deEstaSemana(uid: String, datos: DatosSemana, ahora: Long = ahoraMs()): ResumenSemanal? {
        if (sesionActual() != uid) return null
        val semana = semanaDe(ahora)
        guardados(uid).find { it.semana == semana && it.porIA }?.let { return it }
        val etiqueta = etiquetaSemana(ahora)
        val conIA = if (usaIA(uid)) {
            val preparados = DatosParaIA.preparar(datos)
            runCatching { redactor.redactar(semana, etiqueta, preparados.datos) }.getOrNull()
                ?.let { DatosParaIA.restaurar(it, preparados, datos) }
        } else null
        val resumen = conIA ?: automatico(semana, etiqueta, datos)
        if (sesionActual() != uid) return null
        guardar(uid, resumen)
        return resumen
    }

    private fun automatico(semana: Long, etiqueta: String, d: DatosSemana): ResumenSemanal {
        val tuSemana = buildString {
            when {
                d.cambioPorcentaje == null -> append("Aún no hay datos suficientes para ver cómo ha ido tu cartera esta semana.")
                d.cambioPorcentaje >= 0 -> append("Sin contar lo que aportaste, tu cartera ha subido un ${dosDecimales(d.cambioPorcentaje)} % esta semana.")
                else -> append("Sin contar lo que aportaste, tu cartera ha bajado un ${dosDecimales(-d.cambioPorcentaje)} % esta semana.")
            }
            append(" ")
            append(if (d.operaciones.isEmpty()) "No has hecho ninguna operación." else "Has hecho ${d.operaciones.size} ${if (d.operaciones.size == 1) "operación" else "operaciones"}.")
            d.estilo?.let { append(" Tu estilo sigue siendo ${it.etiqueta}.") }
        }
        val principal = d.composicion.firstOrNull()
        val pregunta = when {
            principal != null && principal.porcentaje >= 60 ->
                "El ${principal.porcentaje} % de tu cartera está en ${principal.criptomoneda?.nombre ?: principal.cripto}. ¿Es el reparto que quieres o ha crecido solo?"
            d.rachaSemanas >= 2 -> "Llevas ${d.rachaSemanas} semanas seguidas comprando. ¿Sigues el plan que te marcaste?"
            else -> "¿Qué quieres cambiar en tu cartera este mes?"
        }
        val amigos = d.hechosAmigos.take(3).map { LineaAmigo(it.uid, "${it.nombre} ${it.hecho}.") }
        return ResumenSemanal(semana, etiqueta, d.cambioPorcentaje, d.cambioEuros, tuSemana, amigos, pregunta, porIA = false)
    }

    /** Al eliminar la cuenta no queda nada suyo en este dispositivo. */
    fun olvidar(uid: String) = listOf(clave(uid), claveIA(uid), clavePrecios(uid)).forEach(almacen::borrar)

    private fun etiquetaSemana(ahora: Long): String {
        val lunes = inicioSemana(semanaDe(ahora))
        val domingo = lunes + 6 * 24L * 60 * 60 * 1000
        val mismoMes = formatearFechaPatron(lunes, "MM") == formatearFechaPatron(domingo, "MM")
        return formatearFechaPatron(lunes, if (mismoMes) "d" else "d MMM") + " – " + formatearFechaPatron(domingo, "d MMM")
    }

    /** Dos decimales con coma, como en la cifra de la semana que lo acompaña: 4,55. */
    private fun dosDecimales(valor: Double): String = formatearNumero(valor, 2, miles = false)

    private fun clave(uid: String) = "${PREFIJO_CLAVE}$uid"
    private fun claveIA(uid: String) = "ia_$uid"
    private fun clavePrecios(uid: String) = "precios_lunes_$uid"

    private companion object {
        const val CLAVE_ANTIGUA = "resumenes"
        const val PREFIJO_CLAVE = "resumenes_"
    }
}

