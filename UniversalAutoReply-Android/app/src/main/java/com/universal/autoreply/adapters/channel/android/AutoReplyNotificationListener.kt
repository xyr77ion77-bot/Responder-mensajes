package com.universal.autoreply.adapters.channel.android

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.universal.autoreply.AutoReplyApplication
import com.universal.autoreply.core.model.IncomingMessage
import com.universal.autoreply.core.ports.MessageChannelAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Adaptador de canal para Android basado en NotificationListenerService + RemoteInput.
 * Funciona con WhatsApp, WhatsApp Business, Telegram, Instagram, Messenger, Signal, etc.
 */
class AutoReplyNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return

        // Ignorar propias notificaciones y resúmenes de grupo
        if (pkg == packageName) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val replyAction = findReplyAction(notification) ?: return
        val extras = notification.extras ?: return

        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (sender.isBlank() || text.isBlank()) return

        val isGroup = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false) ||
            extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) != null

        val conversationId = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: sender

        val incoming = IncomingMessage(
            id = sbn.key,
            channelId = pkg,
            conversationId = conversationId,
            senderName = sender,
            text = text,
            isGroup = isGroup,
            timestampMillis = sbn.postTime
        )

        val channelAdapter = object : MessageChannelAdapter {
            override val channelId: String = pkg

            override suspend fun sendReply(incoming: IncomingMessage, replyText: String): Boolean {
                return sendRemoteInputReply(replyAction, replyText)
            }
        }

        val engine = (application as? AutoReplyApplication)?.container?.engine ?: return
        scope.launch {
            engine.processIncoming(incoming, channelAdapter)
        }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val actions = notification.actions ?: return null
        return actions.firstOrNull { action ->
            val remoteInputs = action.remoteInputs
            remoteInputs != null && remoteInputs.isNotEmpty()
        }
    }

    private fun sendRemoteInputReply(action: Notification.Action, replyText: String): Boolean {
        val remoteInputs = action.remoteInputs ?: return false
        val intent = Intent()
        val bundle = Bundle()
        remoteInputs.forEach { remoteInput ->
            bundle.putCharSequence(remoteInput.resultKey, replyText)
        }
        RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
        return runCatching {
            action.actionIntent.send(this, 0, intent)
            true
        }.getOrDefault(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
