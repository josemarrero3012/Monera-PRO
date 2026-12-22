package com.josemanuel.monera.avisos

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.josemanuel.monera.MainActivity
import com.josemanuel.monera.MoneraApplication
import com.josemanuel.monera.R

/** Canal de las notificaciones de alertas: el mismo id que usa el backend al enviarlas. */
const val CANAL_ALERTAS = "alertas"

/** Extra del intent con el id de la alerta que avisó; al tocar la notificación se abre «Mis alertas». */
const val EXTRA_ALERTA = "alerta"

/** Extra del intent con el uid de la cuenta a la que va el aviso. */
const val EXTRA_UID = "uid"

/**
 * Qué enseñar de un aviso, o null si no hay que enseñarlo.
 * - Solo se muestra si es de la cuenta con la sesión abierta. Los avisos antiguos no dicen de quién son:
 *   se muestran si hay sesión.
 * - Con «ocultar importes» activado, el texto es genérico aunque la alerta sea de precio.
 */
fun textoAviso(titulo: String, cuerpo: String, destino: String?, sesion: String?, ocultos: Boolean): Pair<String, String>? {
    if (sesion == null) return null
    if (!destino.isNullOrEmpty() && destino != sesion) return null
    return if (ocultos) "Se ha cumplido una de tus alertas" to "Abre Monera para ver el detalle." else titulo to cuerpo
}

fun crearCanalAlertas(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val canal = NotificationChannel(CANAL_ALERTAS, "Alertas de precio", NotificationManager.IMPORTANCE_HIGH).apply {
        description = "Avisos de las alertas que creas en Monera"
    }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
}

/**
 * Recibe los avisos del backend. Con la app cerrada o en segundo plano Android los muestra solo;
 * con la app abierta llegan aquí y se muestran igual. Un token nuevo se guarda en la cuenta.
 */
class MoneraMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        (application as MoneraApplication).dispositivos.registrar(token)
    }

    override fun onMessageReceived(mensaje: RemoteMessage) {
        // El backend manda el aviso solo en «data» para que llegue aquí también con la app cerrada; los avisos
        // anteriores traían «notification»
        val app = application as MoneraApplication
        val titulo = mensaje.data["titulo"] ?: mensaje.notification?.title ?: return
        val cuerpo = mensaje.data["cuerpo"] ?: mensaje.notification?.body.orEmpty()
        val destino = mensaje.data[EXTRA_UID]
        val (tituloVisible, cuerpoVisible) = textoAviso(
            titulo, cuerpo, destino, app.cuentas.uidActual(), app.preferencias.importesOcultos.value
        ) ?: return
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ALERTA, mensaje.data[EXTRA_ALERTA].orEmpty())
            putExtra(EXTRA_UID, destino.orEmpty())
        }
        // Un código por alerta: con uno solo, tocar un aviso antiguo abría la alerta del último (C17)
        val abrir = PendingIntent.getActivity(
            this, mensaje.data[EXTRA_ALERTA].orEmpty().hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(this, CANAL_ALERTAS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(tituloVisible)
            .setContentText(cuerpoVisible)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpoVisible))
            // En la pantalla de bloqueo, solo «Monera» hasta desbloquear
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        val gestor = NotificationManagerCompat.from(this)
        if (gestor.areNotificationsEnabled()) {
            try {
                gestor.notify(mensaje.messageId?.hashCode() ?: System.currentTimeMillis().toInt(), notificacion)
            } catch (_: SecurityException) {
                // Sin permiso de notificaciones: no se puede mostrar
            }
        }
    }
}
