package com.josemanuel.monera.data.amigos

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import org.json.JSONObject
import java.util.Locale

// ResumenRepository y sus modelos son comunes (:ui, Resumenes.kt); aquí lo que solo tiene Android:
// guardarlos en SharedPreferences y redactarlos con Gemini (Firebase AI Logic).

/** El repositorio de resúmenes de Android: en SharedPreferences y, si la cuenta lo activa, redactados con Gemini. */
fun resumenesAndroid(context: Context, sesionActual: () -> String?): ResumenRepository =
    ResumenRepository(AlmacenPreferencias(context), sesionActual, RedactorGemini())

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
