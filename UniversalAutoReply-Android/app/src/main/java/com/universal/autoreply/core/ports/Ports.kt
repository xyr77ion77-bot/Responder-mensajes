package com.universal.autoreply.core.ports

import com.universal.autoreply.core.model.AIConfig
import com.universal.autoreply.core.model.AIResult
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.ChatTurn
import com.universal.autoreply.core.model.ContactInfo
import com.universal.autoreply.core.model.IncomingMessage
import com.universal.autoreply.core.model.LogEntry
import com.universal.autoreply.core.model.LogLevel

interface MessageChannelAdapter {
    val channelId: String
    suspend fun sendReply(incoming: IncomingMessage, replyText: String): Boolean
}

interface AIProviderAdapter {
    suspend fun generateReply(
        config: AIConfig,
        history: List<ChatTurn>,
        incoming: IncomingMessage
    ): AIResult

    suspend fun testConnection(config: AIConfig): AIResult
}

interface ContactsPort {
    fun hasPermission(): Boolean
    fun getAllContacts(): List<ContactInfo>
    fun isSavedContact(senderName: String): Boolean
}

interface StorageAdapter {
    fun loadSettings(): AppSettings
    fun saveSettings(settings: AppSettings)
    fun exportToJson(settings: AppSettings, includeApiKey: Boolean = false): String
    fun importFromJson(json: String): AppSettings
}

interface LoggerPort {
    fun log(level: LogLevel, channel: String, sender: String, summary: String)
    fun getLogs(): List<LogEntry>
    fun clear()
}
