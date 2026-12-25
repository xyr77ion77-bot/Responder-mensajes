package com.universal.autoreply.core.model

import java.util.UUID

data class IncomingMessage(
    val id: String = UUID.randomUUID().toString(),
    val channelId: String,
    val conversationId: String,
    val senderName: String,
    val text: String,
    val isGroup: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
    val metadata: Map<String, String> = emptyMap()
)

data class OutgoingReply(
    val conversationId: String,
    val channelId: String,
    val text: String,
    val usedAI: Boolean = false,
    val matchedRuleId: String? = null
)

data class ChatTurn(
    val role: String, // "user" o "assistant"
    val content: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class MatchType(val label: String) {
    EXACT("Exacta"),
    KEYWORD("Palabra clave"),
    REGEX("Regex"),
    DEFAULT("Por defecto")
}

data class ReplyRule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val matchType: MatchType = MatchType.KEYWORD,
    val pattern: String = "",
    val replyText: String = "",
    val useAI: Boolean = false,
    val enabled: Boolean = true
)

enum class AIProviderPreset(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String
) {
    OPENAI(
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini"
    ),
    GEMINI(
        displayName = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.0-flash"
    ),
    ANTHROPIC(
        displayName = "Anthropic",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-3-5-haiku-latest"
    ),
    CUSTOM(
        displayName = "Personalizado (OpenAI-compat)",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.1-8b-instant"
    )
}

data class AIConfig(
    val enabled: Boolean = false,
    val provider: AIProviderPreset = AIProviderPreset.GEMINI,
    val baseUrl: String = AIProviderPreset.GEMINI.defaultBaseUrl,
    val apiKey: String = "",
    val model: String = AIProviderPreset.GEMINI.defaultModel,
    val systemPrompt: String = "Eres un asistente breve, educado y natural. Responde en el mismo idioma del usuario en máximo 2 frases.",
    val temperature: Double = 0.6,
    val maxTokens: Int = 160,
    val timeoutSeconds: Int = 8,
    val historySize: Int = 4,
    val fallbackReply: String = "Gracias por tu mensaje. Te responderé en cuanto esté disponible.",
    val replyWithFallbackOnError: Boolean = true
)

enum class FilterMode(val label: String) {
    ALL("Todos"),
    WHITELIST("Solo lista blanca"),
    BLACKLIST("Excepto lista negra")
}

data class ScheduleConfig(
    val enabled: Boolean = false,
    val startHour: Int = 9,
    val endHour: Int = 20,
    /** Días permitidos en formato java.util.Calendar (1=Dom .. 7=Sáb) */
    val activeDays: Set<Int> = setOf(2, 3, 4, 5, 6)
)

data class AppSettings(
    val masterEnabled: Boolean = false,
    val enabledChannels: Set<String> = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.instagram.android"
    ),
    val ignoreGroups: Boolean = true,
    val cooldownSeconds: Int = 60,
    val filterMode: FilterMode = FilterMode.ALL,
    val contactFilterList: Set<String> = emptySet(),
    val schedule: ScheduleConfig = ScheduleConfig(),
    val rules: List<ReplyRule> = defaultRules(),
    val aiConfig: AIConfig = AIConfig()
) {
    companion object {
        fun defaultRules(): List<ReplyRule> = listOf(
            ReplyRule(
                name = "Saludo rápido",
                matchType = MatchType.KEYWORD,
                pattern = "hola,buenas",
                replyText = "¡Hola! Gracias por escribir. En breve te atiendo.",
                useAI = false,
                enabled = true
            ),
            ReplyRule(
                name = "Respuesta por defecto",
                matchType = MatchType.DEFAULT,
                pattern = "",
                replyText = "Recibí tu mensaje. Te respondo lo antes posible.",
                useAI = true,
                enabled = true
            )
        )
    }
}

enum class LogLevel { INFO, SENT, SKIPPED, ERROR }

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val channel: String,
    val sender: String,
    val summary: String
)

sealed class AIResult {
    data class Success(val text: String) : AIResult()
    data class Error(val message: String) : AIResult()
}
