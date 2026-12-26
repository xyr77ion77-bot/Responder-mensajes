package com.universal.autoreply.adapters.channel.android

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.ui.MainActivity

object ActiveStatusNotification {
    const val CHANNEL_ID = "autoreply_active_status"
    const val NOTIFICATION_ID = 1001
    const val ACTION_PAUSE = "com.universal.autoreply.ACTION_PAUSE"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Estado activo del autorespondedor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Muestra si Universal AutoReply está activo escuchando mensajes."
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun sync(context: Context, settings: AppSettings) {
        ensureChannel(context)
        val nm = NotificationManagerCompat.from(context)
        if (!settings.masterEnabled) {
            nm.cancel(NOTIFICATION_ID)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(context, StatusActionReceiver::class.java).apply {
            action = ACTION_PAUSE
        }
        val pausePending = PendingIntent.getBroadcast(
            context,
            1,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val aiTag = if (settings.aiConfig.enabled) " • IA activa" else ""
        val subtitle = "Escuchando ${settings.enabledChannels.size} canales • ${settings.audienceMode.label}$aiTag"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("Universal AutoReply está activo")
            .setContentText(subtitle)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_media_pause, "Pausar", pausePending)
            .build()

        runCatching {
            nm.notify(NOTIFICATION_ID, notification)
        }
    }
}
