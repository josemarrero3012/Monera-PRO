package com.josemanuel.monera.data.amigos

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import com.google.gson.Gson
import org.json.JSONObject
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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

data class LineaAmigo(val uid: String?, val texto: String)

data class ResumenSemanal(
    val semana: Long,
    val etiqueta: String,
    val cambioPorcentaje: Double?,
    val cambioEuros: Double?,
    val tuSemana: String,
    val amigos: List<LineaAmigo>,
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
    private val redactor: RedactorResumen = RedactorGemini()
) {

    constructor(context: Context, sesionActual: () -> String?) :
        this(AlmacenPreferencias(context), sesionActual)

    private val gson = Gson()

    init {
        // Antes había una sola lista para todo el móvil, sin saber de qué cuenta era cada resumen.
        // No se puede asignar a nadie con seguridad, así que se borra: el de esta semana se vuelve a escribir.
        almacen.borrar(CLAVE_ANTIGUA)
    }

    /** Resúmenes guardados de una cuenta, del más antiguo al más reciente. */
    fun guardados(uid: String): List<ResumenSemanal> {
        val json = almacen.leer(clave(uid)) ?: return emptyList()
        return runCatching {
            gson.fromJson<List<ResumenSemanal>>(json, object : TypeToken<List<ResumenSemanal>>() {}.type)
        }.getOrNull().orEmpty().sortedBy { it.semana }
    }

    private fun guardar(uid: String, resumen: ResumenSemanal) {
        val lista = (guardados(uid).filter { it.semana != resumen.semana } + resumen).sortedBy { it.semana }.takeLast(8)
        almacen.escribir(clave(uid), gson.toJson(lista))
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
    suspend fun deEstaSemana(uid: String, datos: DatosSemana, ahora: Long = System.currentTimeMillis()): ResumenSemanal? {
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
        val es = Locale.forLanguageTag("es-ES")
        val tuSemana = buildString {
            when {
                d.cambioPorcentaje == null -> append("Aún no hay datos suficientes para ver cómo ha ido tu cartera esta semana.")
                d.cambioPorcentaje >= 0 -> append("Sin contar lo que aportaste, tu cartera ha subido un ${"%.1f".format(es, d.cambioPorcentaje)} % esta semana.")
                else -> append("Sin contar lo que aportaste, tu cartera ha bajado un ${"%.1f".format(es, -d.cambioPorcentaje)} % esta semana.")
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
            else -> "¿Qué te gustaría que hubiera cambiado en tu cartera dentro de un mes?"
        }
        val amigos = d.hechosAmigos.take(3).map { LineaAmigo(it.uid, "${it.nombre} ${it.hecho}.") }
        return ResumenSemanal(semana, etiqueta, d.cambioPorcentaje, d.cambioEuros, tuSemana, amigos, pregunta, porIA = false)
    }

    private fun etiquetaSemana(ahora: Long): String {
        val zona = TimeZone.getDefault()
        val lunes = (semanaDe(ahora) * 7 - 3) * 24L * 60 * 60 * 1000 - zona.getOffset(ahora)
        val domingo = lunes + 6 * 24L * 60 * 60 * 1000
        val es = Locale.forLanguageTag("es-ES")
        val dia = SimpleDateFormat("d", es)
        val diaMes = SimpleDateFormat("d MMM", es)
        val mismoMes = SimpleDateFormat("MM", es).let { it.format(Date(lunes)) == it.format(Date(domingo)) }
        return (if (mismoMes) dia.format(Date(lunes)) else diaMes.format(Date(lunes))) + " – " + diaMes.format(Date(domingo))
    }

    private fun clave(uid: String) = "${PREFIJO_CLAVE}$uid"
    private fun claveIA(uid: String) = "ia_$uid"

    private companion object {
        const val CLAVE_ANTIGUA = "resumenes"
        const val PREFIJO_CLAVE = "resumenes_"
    }
}

/** Resúmenes en SharedPreferences. El archivo se excluye de las copias de seguridad (ver res/xml). */
private class AlmacenPreferencias(context: Context) : AlmacenResumenes {
    private val prefs = context.getSharedPreferences("resumenes_monera", Context.MODE_PRIVATE)
    override fun leer(clave: String): String? = prefs.getString(clave, null)
    override fun escribir(clave: String, valor: String) = prefs.edit().putString(clave, valor).apply()
    override fun borrar(clave: String) = prefs.edit().remove(clave).apply()
}

/** Redacta el resumen con Gemini (Firebase AI Logic). */
class RedactorGemini : RedactorResumen {

    override suspend fun redactar(semana: Long, etiqueta: String, datos: DatosSemana): ResumenSemanal? {
        val d = datos
        val modelo = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODELO,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                temperature = 0.6f
            }
        )
        val texto = modelo.generateContent(prompt(d)).text ?: return null
        val json = JSONObject(texto.trim().removePrefix("```json").removeSuffix("```").trim())
        val tuSemana = json.optString("tuSemana").trim()
        val pregunta = json.optString("pregunta").trim()
        if (tuSemana.isBlank() || pregunta.isBlank()) return null
        val validos = d.hechosAmigos.map { it.uid }.toSet()
        val lista = json.optJSONArray("amigos")
        val amigos = (0 until (lista?.length() ?: 0)).mapNotNull { i ->
            val o = lista?.optJSONObject(i) ?: return@mapNotNull null
            val t = o.optString("texto").trim()
            if (t.isBlank()) null else LineaAmigo(o.optString("uid").takeIf { it in validos }, t)
        }.take(4)
        return ResumenSemanal(semana, etiqueta, d.cambioPorcentaje, d.cambioEuros, tuSemana, amigos, pregunta, porIA = true)
    }

    private fun prompt(d: DatosSemana): String = buildString {
        appendLine("Eres el asistente de Monera, una app española para llevar un diario de criptomonedas.")
        appendLine("Escribe el resumen semanal del usuario en español de España, tuteando, cercano y breve.")
        appendLine("Reglas: usa solo los datos de abajo, no inventes cifras ni noticias, no des consejos de inversión")
        appendLine("ni recomiendes comprar o vender. Nada de rankings ni de comparar quién gana más con sus amigos.")
        appendLine("De los amigos no hables nunca de dinero: solo de sus hábitos e ideas. Nómbralos tal cual aparecen (Amigo 1, Amigo 2…).")
        appendLine("No escribas importes en euros.")
        appendLine()
        appendLine("DATOS DEL USUARIO")
        d.cambioPorcentaje?.let { appendLine("- Rentabilidad de su cartera esta semana, sin contar el dinero que añadió: ${"%.1f".format(Locale.US, it)} %") }
        // Sin importes: solo se indica si añadió o retiró dinero (DatosParaIA ya ha quitado las cantidades)
        d.aportacion?.let {
            appendLine("- Esta semana ${if (it > 0) "añadió" else "retiró"} dinero de su cartera. NO es ganancia ni pérdida: no lo presentes como tal.")
        }
        appendLine("- Operaciones de esta semana: ${d.operaciones.ifEmpty { listOf("ninguna") }.joinToString("; ")}")
        appendLine("- Composición: ${d.composicion.joinToString(", ") { "${it.criptomoneda?.nombre ?: it.cripto} ${it.porcentaje} %" }.ifEmpty { "sin criptos" }}")
        d.estilo?.let { appendLine("- Estilo inversor: ${it.etiqueta}") }
        appendLine("- Racha de semanas seguidas comprando: ${d.rachaSemanas}")
        d.experiencia?.let { appendLine("- Experiencia en cripto: $it") }
        d.objetivo?.let { appendLine("- Objetivo: $it") }
        appendLine()
        appendLine("HECHOS DE SUS AMIGOS (uid: hecho)")
        if (d.hechosAmigos.isEmpty()) appendLine("- (ninguno esta semana)")
        d.hechosAmigos.forEach { appendLine("- ${it.uid}: ${it.nombre} — ${it.hecho}") }
        appendLine()
        appendLine("Responde SOLO con un JSON con esta forma:")
        appendLine("{\"tuSemana\": \"2 o 3 frases sobre su semana\", \"amigos\": [{\"uid\": \"uid del amigo\", \"texto\": \"una frase\"}], \"pregunta\": \"una pregunta para que reflexione sobre su cartera o sus hábitos\"}")
        appendLine("En \"amigos\" pon como mucho 3 frases, solo sobre los hechos de arriba; si no hay hechos, una lista vacía.")
    }

    private companion object {
        const val MODELO = "gemini-3.5-flash"
    }
}
