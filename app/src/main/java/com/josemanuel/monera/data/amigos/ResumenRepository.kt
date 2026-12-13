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

/**
 * Resumen semanal de tu cartera y de lo que comparten tus amigos.
 * Lo redacta Gemini con Firebase AI Logic; si no está disponible (sin conexión o sin activar en la consola),
 * se escribe uno automático con los mismos datos. Se guarda uno por semana en el móvil.
 */
class ResumenRepository(context: Context) {

    private val prefs = context.getSharedPreferences("resumenes_monera", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun guardados(): List<ResumenSemanal> {
        val json = prefs.getString(CLAVE, null) ?: return emptyList()
        return runCatching {
            gson.fromJson<List<ResumenSemanal>>(json, object : TypeToken<List<ResumenSemanal>>() {}.type)
        }.getOrNull().orEmpty().sortedBy { it.semana }
    }

    private fun guardar(resumen: ResumenSemanal) {
        val lista = (guardados().filter { it.semana != resumen.semana } + resumen).sortedBy { it.semana }.takeLast(8)
        prefs.edit().putString(CLAVE, gson.toJson(lista)).apply()
    }

    /** El resumen de esta semana: el guardado si ya existe y lo escribió la IA; si no, se genera. */
    suspend fun deEstaSemana(datos: DatosSemana, ahora: Long = System.currentTimeMillis()): ResumenSemanal {
        val semana = semanaDe(ahora)
        guardados().find { it.semana == semana && it.porIA }?.let { return it }
        val etiqueta = etiquetaSemana(ahora)
        val resumen = runCatching { conIA(semana, etiqueta, datos) }.getOrNull()
            ?: automatico(semana, etiqueta, datos)
        guardar(resumen)
        return resumen
    }

    private suspend fun conIA(semana: Long, etiqueta: String, d: DatosSemana): ResumenSemanal? {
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
        appendLine("De los amigos no hables nunca de dinero: solo de sus hábitos e ideas.")
        appendLine()
        appendLine("DATOS DEL USUARIO")
        d.cambioPorcentaje?.let { appendLine("- Rentabilidad de su cartera esta semana, sin contar el dinero que añadió: ${"%.1f".format(Locale.US, it)} %") }
        d.cambioEuros?.let { appendLine("- Resultado de mercado en euros (ganancia o pérdida, sin aportaciones): ${"%.0f".format(Locale.US, it)} €") }
        d.aportacion?.takeIf { kotlin.math.abs(it) >= 1 }?.let {
            appendLine("- Dinero que añadió (+) o retiró (−) esta semana: ${"%.0f".format(Locale.US, it)} €. NO es ganancia: no lo presentes como tal.")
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

    private companion object {
        const val CLAVE = "resumenes"
        const val MODELO = "gemini-3.5-flash"
    }
}
