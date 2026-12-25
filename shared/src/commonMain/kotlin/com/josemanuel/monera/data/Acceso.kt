package com.josemanuel.monera.data

/** Longitud de una contraseña nueva. La política de contraseñas de Firebase lleva las mismas cifras. */
const val LONGITUD_MINIMA_CONTRASENA = 6
const val LONGITUD_MAXIMA_CONTRASENA = 24

/** «de 6 a 24 caracteres», para los textos que la piden. */
const val LONGITUD_CONTRASENA = "de $LONGITUD_MINIMA_CONTRASENA a $LONGITUD_MAXIMA_CONTRASENA caracteres"

/** La misma expresión que android.util.Patterns.EMAIL_ADDRESS. */
private val CORREO = Regex(
    "[a-zA-Z0-9+._%\\-]{1,256}@[a-zA-Z0-9][a-zA-Z0-9\\-]{0,64}(\\.[a-zA-Z0-9][a-zA-Z0-9\\-]{0,25})+"
)

fun errorCorreo(correo: String): String? = if (CORREO.matches(correo.trim())) null else "El correo no es válido"

/** Lo que se comprueba antes de crear la cuenta; null si todo está bien. */
fun errorRegistro(correo: String, contrasena: String, repetir: String): String? =
    errorCorreo(correo) ?: when {
        contrasena.length !in LONGITUD_MINIMA_CONTRASENA..LONGITUD_MAXIMA_CONTRASENA ->
            "La contraseña debe ser $LONGITUD_CONTRASENA"
        contrasena.all { it == contrasena.first() } -> "Esa contraseña es demasiado fácil de adivinar"
        contrasena.trim().equals(correo.trim(), ignoreCase = true) -> "La contraseña no puede ser tu correo"
        contrasena != repetir -> "Las contraseñas no coinciden"
        else -> null
    }

/** Lo que se comprueba antes de pedir el cambio de correo; [contrasena] es null si se confirma con Google. */
fun errorCambioCorreo(actual: String, nuevo: String, contrasena: String?): String? =
    errorCorreo(nuevo) ?: when {
        nuevo.trim().equals(actual.trim(), ignoreCase = true) -> "Ese ya es tu correo"
        contrasena != null && contrasena.isEmpty() -> "Escribe tu contraseña actual"
        else -> null
    }

/** Cómo entra en su cuenta quien tiene la sesión abierta. */
data class DatosAcceso(
    val correo: String,
    val verificado: Boolean,
    val conContrasena: Boolean,
    val conGoogle: Boolean
)

/**
 * Lo que se puede hacer con la cuenta, que cada app resuelve con su SDK de Firebase.
 * Una función devuelve null cuando la persona cancela (por ejemplo, cierra la ventana de Google).
 */
interface AccionesCuenta {
    suspend fun entrarConGoogle(): ResultadoCuenta?

    /** Manda el correo para elegir una contraseña nueva. No dice si el correo tiene cuenta. */
    suspend fun enviarCambioContrasena(correo: String): ResultadoCuenta

    /** Manda (o repite) el correo con el enlace que confirma la dirección. */
    suspend fun enviarVerificacion(): ResultadoCuenta

    /** Vuelve a leer la cuenta del servidor, por si ya se ha abierto un enlace; null si no se ha podido. */
    suspend fun actualizar(): DatosAcceso?

    /**
     * Confirma la identidad (con [contrasena], o con Google si es null) y manda un enlace a [nuevo].
     * El correo de la cuenta no cambia hasta que se abre ese enlace.
     */
    suspend fun cambiarCorreo(nuevo: String, contrasena: String?): ResultadoCuenta?

    /**
     * Confirma la identidad (con [contrasena], o con Google si es null), borra todos los datos y después la cuenta.
     * No se puede deshacer. Al acabar bien, la sesión queda cerrada.
     */
    suspend fun eliminarCuenta(contrasena: String?): ResultadoCuenta?
}
