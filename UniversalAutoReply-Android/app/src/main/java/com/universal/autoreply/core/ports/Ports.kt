package com.universal.autoreply.core.ports

import com.universal.autoreply.core.model.AIConfig
import com.universal.autoreply.core.model.AIResult
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.ChatTurn
import com.universal.autoreply.core.model.IncomingMessage
import com.universal.autoreply.core.model.LogEntry
import com.universal.autoreply.core.model.LogLevel

/**
 * Puerto de Mensajería (Arquitectura Hexagonal).
 * Implementa esta interfaz para añadir cualquier canal nuevo:
 * Android NotificationListener, Telegram Bot API, WhatsApp Cloud API, Discord, Webhook, etc.
 */
interface MessageChannelAdapter {
    val channelId: String
    suspend fun sendReply(incoming: IncomingMessage, replyText: String): Boolean
}

/**
 * Puerto de IA.
 * Implementa esta interfaz para integrar cualquier LLM REST o local (Ollama, etc.).
 */
interface AIProviderAdapter {
    suspend fun generateReply(
        config: AIConfig,
        history: List<ChatTurn>,
        incoming: IncomingMessage
    ): AIResult

    suspend fun testConnection(config: AIConfig): AIResult
}

/**
 * Puerto de Almacenamiento.
 * Permite persistir configuración y claves en Android Keystore, SQLite, archivo JSON o env vars.
 */
interface StorageAdapter {
    fun loadSettings(): AppSettings
    fun saveSettings(settings: AppSettings)
    fun exportToJson(settings: AppSettings, includeApiKey: Boolean = false): String
    fun importFromJson(json: String): AppSettings
}

/**
 * Puerto de Registro para depuración y auditoría en UI o consola.
 */
interface LoggerPort {
    fun log(level: LogLevel, channel: String, sender: String, summary: String)
    fun getLogs(): List<LogEntry>
    fun clear()
}
