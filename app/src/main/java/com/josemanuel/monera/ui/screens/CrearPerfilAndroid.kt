package com.josemanuel.monera.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.josemanuel.monera.R
import com.josemanuel.monera.data.ImagenPerfil
import com.josemanuel.monera.viewmodel.CrearPerfilViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * El formulario de perfil común (CrearPerfilScreen en :ui) con lo de Android: el botón atrás del sistema
 * vuelve al paso anterior y los botones de cámara y galería para la foto.
 */
@Composable
fun CrearPerfilScreen(
    viewModel: CrearPerfilViewModel,
    onGuardado: () -> Unit,
    onSalir: (() -> Unit)?,
    onCerrarSesion: (() -> Unit)? = null
) {
    val formulario = viewModel.formulario
    val estado by formulario.uiState.collectAsStateWithLifecycle()
    BackHandler(enabled = estado.paso > 1) { formulario.irAPaso(estado.paso - 1) }

    CrearPerfilScreen(
        formulario = formulario,
        onGuardado = onGuardado,
        onSalir = onSalir,
        onCerrarSesion = onCerrarSesion,
        fotos = { BotonesFotoAndroid(onFoto = viewModel::usarFoto) }
    )
}

/** Los mismos botones para cambiar solo la foto, desde Perfil: aquí también se recorta y se comprime. */
@Composable
fun BotonesFotoPerfil(preparando: () -> Unit, lista: (ByteArray?, ImageBitmap?) -> Unit) {
    val app = LocalContext.current.applicationContext
    val alcance = rememberCoroutineScope()
    BotonesFotoAndroid { uri ->
        preparando()
        alcance.launch {
            val jpeg = withContext(Dispatchers.IO) { ImagenPerfil.preparar(app, uri) }
            lista(jpeg, jpeg?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap())
        }
    }
}

@Composable
private fun BotonesFotoAndroid(onFoto: (Uri) -> Unit) {
    val context = LocalContext.current
    var uriCamara by rememberSaveable { mutableStateOf<Uri?>(null) }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onFoto(uri)
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { hecha ->
        val uri = uriCamara
        if (hecha && uri != null) onFoto(uri)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotonFoto(
            texto = "Hacer foto",
            icono = painterResource(R.drawable.ic_camara),
            modifier = Modifier.weight(1f),
            onClick = {
                val uri = crearArchivoFoto(context)
                uriCamara = uri
                camara.launch(uri)
            }
        )
        BotonFoto(
            texto = "Galería",
            icono = painterResource(R.drawable.ic_galeria),
            modifier = Modifier.weight(1f),
            onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )
    }
}

/** Archivo temporal donde la app de cámara deja la foto. */
private fun crearArchivoFoto(context: Context): Uri {
    val carpeta = File(context.cacheDir, "fotos").apply { mkdirs() }
    val archivo = File(carpeta, "avatar_camara.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.archivos", archivo)
}
