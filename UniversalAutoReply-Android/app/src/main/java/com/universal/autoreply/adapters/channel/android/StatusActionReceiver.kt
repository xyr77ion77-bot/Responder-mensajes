package com.universal.autoreply.adapters.channel.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.universal.autoreply.AutoReplyApplication
import com.universal.autoreply.core.model.LogLevel

class StatusActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ActiveStatusNotification.ACTION_PAUSE) return
        val app = context.applicationContext as? AutoReplyApplication ?: return
        val updated = app.container.storage.loadSettings().copy(masterEnabled = false)
        app.container.storage.saveSettings(updated)
        app.container.settingsChangedFlow.tryEmit(updated)
        app.container.logger.log(LogLevel.INFO, "sistema", "Usuario", "Autorespondedor pausado desde la notificación")
        ActiveStatusNotification.sync(context, updated)
    }
}
