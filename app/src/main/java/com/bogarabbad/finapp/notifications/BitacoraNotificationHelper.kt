package com.bogarabbad.finapp.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bogarabbad.finapp.R
import com.bogarabbad.finapp.ui.bitacora.BitacoraQuickActivity

/**
 * Notificación persistente en el panel del sistema para registrar
 * previas de gasto (bitácora) con mínima fricción.
 */
object BitacoraNotificationHelper {
    const val CHANNEL_ID = "bitacora_rapida"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.bitacora_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.bitacora_notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun showPersistent(context: Context) {
        ensureChannel(context)
        val appContext = context.applicationContext
        if (!NotificationManagerCompat.from(appContext).areNotificationsEnabled()) {
            return
        }

        val quickIntent = BitacoraQuickActivity.intent(appContext)
        val contentPending = PendingIntent.getActivity(
            appContext,
            0,
            quickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val actionPending = PendingIntent.getActivity(
            appContext,
            1,
            quickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(appContext.getString(R.string.bitacora_notification_title))
            .setContentText(appContext.getString(R.string.bitacora_notification_text))
            .setContentIntent(contentPending)
            .addAction(
                0,
                appContext.getString(R.string.bitacora_notification_action),
                actionPending,
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
    }
}
