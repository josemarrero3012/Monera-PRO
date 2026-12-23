package com.josemanuel.monera.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.josemanuel.monera.data.ImagenPerfil
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.PerfilRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * El formulario de perfil (común, FormularioPerfil en :ui) dentro de un ViewModel de Android, para que
 * sobreviva a los giros de pantalla. Aquí solo queda lo de Android: preparar la foto desde una Uri.
 */
class CrearPerfilViewModel(
    private val app: Application,
    repositorio: PerfilRepository,
    perfilInicial: Perfil?,
    fotoInicial: Bitmap?
) : ViewModel() {

    val formulario = FormularioPerfil(viewModelScope, repositorio, perfilInicial, fotoInicial?.asImageBitmap())

    /** Recorta y comprime la foto elegida en la galería o hecha con la cámara. */
    fun usarFoto(uri: Uri) {
        formulario.preparandoFoto()
        viewModelScope.launch {
            val jpeg = withContext(Dispatchers.IO) { ImagenPerfil.preparar(app, uri) }
            val imagen = jpeg?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()
            formulario.usarFoto(jpeg, imagen)
        }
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
