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
        val aviso = mensaje.notification ?: return
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ALERTA, mensaje.data[EXTRA_ALERTA].orEmpty())
        }
        val abrir = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(this, CANAL_ALERTAS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(aviso.title)
            .setContentText(aviso.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.body))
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
