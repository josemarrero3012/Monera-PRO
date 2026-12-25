package com.josemanuel.monera.ui.screens

import android.provider.Settings
import android.net.Uri
import android.content.Intent
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.core.app.NotificationManagerCompat
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.josemanuel.monera.ui.components.BotonPrincipal
import com.josemanuel.monera.ui.components.HojaInferior
import com.josemanuel.monera.ui.components.IconosMonera

// AlertasScreen es común (:ui); el permiso de notificaciones es solo de Android y se le pasa desde aquí.

/* ───────────────────────── Permiso de notificaciones ───────────────────────── */

private const val PREFS_AVISOS = "avisos"
private const val CLAVE_PREGUNTADO = "permisoPreguntado"

fun necesitaPermisoAvisos(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

/**
 * Antes del permiso de Android (13 o superior), una hoja explica para qué es. Sale una vez: si dices «Ahora no»,
 * no vuelve a salir sola, y Mis alertas lo recuerda con [EstadoAvisosAndroid].
 */
@Composable
fun PermisoAvisos() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_AVISOS, Context.MODE_PRIVATE) }
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = necesitaPermisoAvisos(context) && !prefs.getBoolean(CLAVE_PREGUNTADO, false)
    }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { visible = false }
    if (!visible) return
    val cerrar = {
        prefs.edit().putBoolean(CLAVE_PREGUNTADO, true).apply()
        visible = false
    }
    HojaInferior(titulo = "Activa los avisos", onCerrar = cerrar) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                IconosMonera.Campana,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 12.dp, top = 2.dp).size(24.dp)
            )
            Text(
                text = "Para avisarte con la app cerrada, Monera necesita permiso para mostrar notificaciones. " +
                    "Solo te escribiremos por las alertas que crees.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotonPrincipal(texto = "Ahora no", icono = null, secundario = true, onClick = cerrar, modifier = Modifier.weight(1f))
            BotonPrincipal(
                texto = "Permitir",
                icono = null,
                onClick = {
                    prefs.edit().putBoolean(CLAVE_PREGUNTADO, true).apply()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else visible = false
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** true si este móvil puede enseñar notificaciones de Monera; se vuelve a mirar al volver de los ajustes del sistema. */
@Composable
private fun avisosEncendidos(): Boolean {
    val context = LocalContext.current
    var encendidos by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    LifecycleResumeEffect(Unit) {
        encendidos = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    return encendidos
}

/** En Mis alertas: si los avisos están apagados se dice siempre, con el botón para encenderlos en los ajustes del móvil. */
@Composable
fun EstadoAvisosAndroid() {
    val context = LocalContext.current
    if (avisosEncendidos()) return
    NotaAvisos("Los avisos están apagados en este móvil: solo los verás al abrir Monera.", "Activar avisos") {
        val ajustes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        runCatching { context.startActivity(ajustes) }
    }
}

/** Lo que se dice en Nueva alerta sobre dónde llega el aviso. */
@Composable
fun dondeLlegaElAviso(): String =
    if (avisosEncendidos()) "Te llegará una notificación, también con Monera cerrada."
    else "Los avisos están apagados en este móvil: solo lo verás al abrir Monera."
