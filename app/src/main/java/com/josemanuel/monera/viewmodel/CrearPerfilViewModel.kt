package com.josemanuel.monera.viewmodel

import androidx.compose.ui.graphics.asImageBitmap
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.josemanuel.monera.data.CambioFoto
import com.josemanuel.monera.data.ImagenPerfil
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.PerfilRepository
import com.josemanuel.monera.data.ResultadoCuenta
import com.josemanuel.monera.ui.components.Avatar
import com.josemanuel.monera.ui.components.ColorAvatar
import com.josemanuel.monera.ui.components.DibujoAvatar
import com.josemanuel.monera.ui.components.FondoAvatar
import com.josemanuel.monera.ui.components.aAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer

/** Opciones del paso 3. El id es lo que se guarda en Firestore. */
enum class Moneda(val id: String, val etiqueta: String) { EUR("EUR", "€ Euro"), USD("USD", "$ Dólar") }

enum class Experiencia(val id: String, val etiqueta: String) {
    PRINCIPIANTE("principiante", "Principiante"),
    INTERMEDIO("intermedio", "Intermedio"),
    AVANZADO("avanzado", "Avanzado");

    companion object {
        fun desdeId(id: String?) = entries.find { it.id == id }
    }
}

enum class Objetivo(val id: String, val etiqueta: String) {
    AHORRO("ahorro", "Ahorro a largo plazo"),
    TRADING("trading", "Trading"),
    SEGUIMIENTO("seguimiento", "Solo seguimiento")
}

/** Comprobación del nombre de usuario mientras se escribe. */
sealed interface EstadoUsuario {
    data object Vacio : EstadoUsuario
    data class Invalido(val mensaje: String) : EstadoUsuario
    data object Comprobando : EstadoUsuario
    data object Disponible : EstadoUsuario
    data class Cogido(val sugerencias: List<String>) : EstadoUsuario
    data object SinConexion : EstadoUsuario
}

data class CrearPerfilUiState(
    val esEdicion: Boolean = false,
    val paso: Int = 1,
    val nombre: String = "",
    val apellidos: String = "",
    val usuario: String = "",
    val estadoUsuario: EstadoUsuario = EstadoUsuario.Vacio,
    val avatar: Avatar = Avatar.Dibujo(DibujoAvatar.ZORRO),
    /** Dibujo, color y fondo marcados en el selector; se recuerdan aunque se elija una foto. */
    val dibujo: DibujoAvatar = DibujoAvatar.ZORRO,
    val colorAvatar: ColorAvatar = ColorAvatar.PREDETERMINADO,
    val fondoAvatar: FondoAvatar = FondoAvatar.PREDETERMINADO,
    val procesandoFoto: Boolean = false,
    val moneda: Moneda? = null,
    val experiencia: Experiencia? = null,
    val objetivo: Objetivo? = null,
    val guardando: Boolean = false,
    val error: String? = null
) {
    val iniciales: String
        get() = listOf(nombre, apellidos).mapNotNull { it.trim().firstOrNull()?.uppercaseChar() }.joinToString("")

    val pasoUnoCompleto: Boolean
        get() = nombre.isNotBlank() && apellidos.isNotBlank() && estadoUsuario == EstadoUsuario.Disponible
}

/**
 * Formulario de perfil en tres pasos: quién eres, avatar y preferencias (opcional).
 * Sirve para crearlo tras el registro y para editarlo después desde Perfil.
 */
class CrearPerfilViewModel(
    private val app: Application,
    private val repositorio: PerfilRepository,
    private val perfilInicial: Perfil?,
    fotoInicial: Bitmap?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        perfilInicial?.let { perfil ->
            val avatar = perfil.aAvatar(fotoInicial)
            val dibujo = avatar as? Avatar.Dibujo
            CrearPerfilUiState(
                esEdicion = true,
                nombre = perfil.nombre,
                apellidos = perfil.apellidos,
                usuario = perfil.usuario,
                estadoUsuario = EstadoUsuario.Disponible,
                avatar = avatar,
                dibujo = dibujo?.dibujo ?: DibujoAvatar.ZORRO,
                colorAvatar = dibujo?.color ?: ColorAvatar.PREDETERMINADO,
                fondoAvatar = dibujo?.fondo ?: FondoAvatar.PREDETERMINADO,
                moneda = Moneda.entries.find { it.id == perfil.moneda },
                experiencia = Experiencia.desdeId(perfil.experiencia),
                objetivo = Objetivo.entries.find { it.id == perfil.objetivo }
            )
        } ?: CrearPerfilUiState()
    )
    val uiState: StateFlow<CrearPerfilUiState> = _uiState.asStateFlow()

    /** Foto nueva ya preparada, pendiente de subir al guardar. */
    private var fotoNueva: ByteArray? = null
    private var comprobacion: Job? = null

    fun cambiarNombre(valor: String) = _uiState.update { it.copy(nombre = valor, error = null) }

    fun cambiarApellidos(valor: String) = _uiState.update { it.copy(apellidos = valor, error = null) }

    fun cambiarUsuario(valor: String) {
        val usuario = normalizar(valor).take(LONGITUD_MAXIMA)
        _uiState.update { it.copy(usuario = usuario, error = null) }
        comprobarUsuario(usuario)
    }

    private fun comprobarUsuario(usuario: String) {
        comprobacion?.cancel()
        val invalido = when {
            usuario.isEmpty() -> EstadoUsuario.Vacio
            usuario.length < LONGITUD_MINIMA ->
                EstadoUsuario.Invalido("Mínimo $LONGITUD_MINIMA caracteres")
            else -> null
        }
        if (invalido != null) {
            _uiState.update { it.copy(estadoUsuario = invalido) }
            return
        }
        if (perfilInicial?.usuario == usuario) {
            _uiState.update { it.copy(estadoUsuario = EstadoUsuario.Disponible) }
            return
        }
        _uiState.update { it.copy(estadoUsuario = EstadoUsuario.Comprobando) }
        comprobacion = viewModelScope.launch {
            delay(400) // Espera a que deje de escribir para no consultar en cada letra
            val estado = try {
                if (repositorio.usuarioDisponible(usuario)) EstadoUsuario.Disponible
                else EstadoUsuario.Cogido(sugerencias(usuario))
            } catch (e: Exception) {
                EstadoUsuario.SinConexion
            }
            _uiState.update { if (it.usuario == usuario) it.copy(estadoUsuario = estado) else it }
        }
    }

    /** Hasta tres nombres libres parecidos, a partir del nombre y los apellidos. */
    private suspend fun sugerencias(cogido: String): List<String> {
        val estado = _uiState.value
        val nombre = normalizar(estado.nombre.substringBefore(' '))
        val nombreJunto = normalizar(estado.nombre).replace("_", "")
        val apellido = normalizar(estado.apellidos.substringBefore(' '))
        val conApellido = nombre.isNotEmpty() && apellido.isNotEmpty()
        val candidatos = listOfNotNull(
            nombreJunto.takeIf { it.isNotEmpty() },
            if (conApellido) nombre.take(1) + apellido else null,
            if (conApellido) "${nombre}_${apellido.take(1)}" else null,
            if (conApellido) nombreJunto + apellido.take(1) else null,
            "${cogido}_${(10..99).random()}",
            "$cogido${(100..999).random()}"
        ).map { it.take(LONGITUD_MAXIMA) }
            .filter { it.length >= LONGITUD_MINIMA && it != cogido }
            .distinct()

        val libres = mutableListOf<String>()
        for (candidato in candidatos) {
            if (libres.size == 3) break
            if (runCatching { repositorio.usuarioDisponible(candidato) }.getOrDefault(false)) libres += candidato
        }
        return libres
    }

    fun irAPaso(paso: Int) {
        val estado = _uiState.value
        if (paso > 1 && !estado.pasoUnoCompleto) {
            val error = when {
                estado.nombre.isBlank() -> "Escribe tu nombre"
                estado.apellidos.isBlank() -> "Escribe tus apellidos"
                estado.estadoUsuario == EstadoUsuario.Comprobando -> "Espera, estamos comprobando tu usuario"
                estado.estadoUsuario == EstadoUsuario.SinConexion -> "No se ha podido comprobar tu usuario"
                else -> "Elige un nombre de usuario disponible"
            }
            _uiState.update { it.copy(error = error) }
            return
        }
        _uiState.update { it.copy(paso = paso.coerceIn(1, 3), error = null) }
    }

    fun elegirDibujo(dibujo: DibujoAvatar) = usarDibujo { it.copy(dibujo = dibujo) }

    fun elegirColorAvatar(color: ColorAvatar) = usarDibujo { it.copy(colorAvatar = color) }

    fun elegirFondoAvatar(fondo: FondoAvatar) = usarDibujo { it.copy(fondoAvatar = fondo) }

    /** Cambia el dibujo, el color o el fondo y pasa a usar el dibujo (aunque antes hubiera una foto). */
    private fun usarDibujo(cambio: (CrearPerfilUiState) -> CrearPerfilUiState) {
        fotoNueva = null
        _uiState.update { estado ->
            cambio(estado).let { it.copy(avatar = Avatar.Dibujo(it.dibujo, it.colorAvatar, it.fondoAvatar)) }
        }
    }

    /** Recorta y comprime la foto elegida en la galería o hecha con la cámara. */
    fun usarFoto(uri: Uri) {
        _uiState.update { it.copy(procesandoFoto = true, error = null) }
        viewModelScope.launch {
            val jpeg = withContext(Dispatchers.IO) { ImagenPerfil.preparar(app, uri) }
            val bitmap = jpeg?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            if (jpeg == null || bitmap == null) {
                _uiState.update { it.copy(procesandoFoto = false, error = "No se ha podido leer la foto") }
            } else {
                fotoNueva = jpeg
                _uiState.update { it.copy(procesandoFoto = false, avatar = Avatar.Foto(bitmap.asImageBitmap())) }
            }
        }
    }

    fun elegirMoneda(moneda: Moneda) = _uiState.update { it.copy(moneda = moneda) }
    fun elegirExperiencia(experiencia: Experiencia) = _uiState.update { it.copy(experiencia = experiencia) }
    fun elegirObjetivo(objetivo: Objetivo) = _uiState.update { it.copy(objetivo = objetivo) }

    /** Guarda el perfil. Con [omitirPreferencias] no se guardan moneda, experiencia ni objetivo. */
    fun guardar(omitirPreferencias: Boolean = false, onGuardado: () -> Unit) {
        val estado = _uiState.value
        if (estado.guardando) return
        if (!estado.pasoUnoCompleto) {
            irAPaso(2) // Muestra el error y vuelve al paso que falta
            _uiState.update { it.copy(paso = 1) }
            return
        }
        val perfil = Perfil(
            nombre = estado.nombre.trim(),
            apellidos = estado.apellidos.trim(),
            usuario = estado.usuario,
            avatar = when (val avatar = estado.avatar) {
                Avatar.Iniciales -> null
                is Avatar.Predefinido -> avatar.avatar.id
                is Avatar.Dibujo -> avatar.dibujo.id
                is Avatar.Foto -> Perfil.AVATAR_FOTO
            },
            avatarColor = (estado.avatar as? Avatar.Dibujo)?.color?.id,
            avatarFondo = (estado.avatar as? Avatar.Dibujo)?.fondo?.id,
            moneda = estado.moneda?.id.takeUnless { omitirPreferencias },
            experiencia = estado.experiencia?.id.takeUnless { omitirPreferencias },
            objetivo = estado.objetivo?.id.takeUnless { omitirPreferencias }
        )
        val foto = fotoNueva
        val cambioFoto = when {
            estado.avatar is Avatar.Foto && foto != null -> CambioFoto.Nueva(foto)
            estado.avatar !is Avatar.Foto && perfilInicial?.avatar == Perfil.AVATAR_FOTO -> CambioFoto.Borrar
            else -> CambioFoto.SinCambios
        }
        _uiState.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            when (val resultado = repositorio.guardar(perfil, cambioFoto)) {
                ResultadoCuenta.Correcto -> {
                    _uiState.update { it.copy(guardando = false) }
                    onGuardado()
                }
                is ResultadoCuenta.Error -> _uiState.update { it.copy(guardando = false, error = resultado.mensaje) }
            }
        }
    }

    private companion object {
        const val LONGITUD_MINIMA = 3
        const val LONGITUD_MAXIMA = 20

        /** Minúsculas, sin tildes ni espacios: solo letras, números y guion bajo. */
        fun normalizar(texto: String): String =
            Normalizer.normalize(texto.lowercase().trim(), Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
                .replace(' ', '_')
                .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
    }
}

class CrearPerfilViewModelFactory(
    private val app: Application,
    private val repositorio: PerfilRepository,
    private val perfilInicial: Perfil?,
    private val fotoInicial: Bitmap?
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CrearPerfilViewModel::class.java)) {
            return CrearPerfilViewModel(app, repositorio, perfilInicial, fotoInicial) as T
        }
        throw IllegalArgumentException("Clase ViewModel no reconocida por la fábrica.")
    }
}
