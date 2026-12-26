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
    val role: String,
    val content: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ContactInfo(
    val id: String,
    val displayName: String,
    val phoneNumber: String = ""
)

enum class ThemeMode(val label: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    SYSTEM("Sistema")
}

enum class AccentTheme(val label: String, val hex: Long) {
    CYAN("Cian Nexo", 0xFF00E5D1),
    BLURPLE("Blurple", 0xFF5865F2),
    EMERALD("Verde", 0xFF23A55A),
    FUCHSIA("Rosa", 0xFFEB459E),
    AMBER("Ámbar", 0xFFFEE75C)
}

enum class AudienceMode(val label: String, val description: String) {
    EVERYONE("Todos", "Aplica a cualquier persona"),
    MY_CONTACTS("Mis contactos", "Solo contactos guardados en el teléfono"),
    MY_CONTACTS_EXCEPT("Mis contactos excepto...", "Guardados, excluyendo los que elijas"),
    NOBODY("Nadie", "No aplica a nadie")
}

enum class CooldownMode(val label: String, val description: String) {
    EVERYONE("Todos", "Aplica cooldown a todos los chats"),
    MY_CONTACTS("Mis contactos", "Solo a contactos guardados"),
    MY_CONTACTS_EXCEPT("Mis contactos excepto...", "Guardados, excluyendo excepciones"),
    SELECTED_ONLY("Solo seleccionados", "Aplica únicamente a los contactos elegidos"),
    NOBODY("Nadie", "Sin tiempo de espera entre respuestas")
}

enum class MatchType(val label: String) {
    EXACT("Exacta"),
    KEYWORD("Palabra clave"),
    STARTS_WITH("Empieza con"),
    CONTAINS_ALL("Contiene todas"),
    REGEX("Regex"),
    DEFAULT("Por defecto")
}

enum class ChatScope(val label: String) {
    ALL("Todos"),
    DIRECT_ONLY("Solo directos"),
    GROUPS_ONLY("Solo grupos")
}

data class ReplyRule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val matchType: MatchType = MatchType.KEYWORD,
    val pattern: String = "",
    val replyText: String = "",
    val useAI: Boolean = false,
    val enabled: Boolean = true,
    val caseSensitive: Boolean = false,
    val chatScope: ChatScope = ChatScope.ALL,
    val targetChannel: String? = null,
    val delaySeconds: Int = 0,
    val overrideCooldownSeconds: Int? = null
)

enum class AIResponseStyle(
    val title: String,
    val subtitle: String,
    val directive: String
) {
    DEFAULT(
        title = "Por defecto",
        subtitle = "Equilibrio profesional y amabilidad.",
        directive = "Mantén un equilibrio natural entre profesionalismo y amabilidad."
    ),
    CONCISE(
        title = "Conciso",
        subtitle = "Corto, directo y al grano.",
        directive = "Responde de forma corta, directa y al grano (idealmente 1 a 2 frases)."
    ),
    SOCRATIC(
        title = "Socrático",
        subtitle = "Guía con preguntas de sondeo.",
        directive = "Responde guiando brevemente con una pregunta clara de sondeo cuando falte contexto."
    ),
    FORMAL(
        title = "Formal",
        subtitle = "Utiliza un tono académico/profesional.",
        directive = "Utiliza un tono formal, respetuoso y profesional en todo momento."
    )
}

enum class AIProviderPreset(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String
) {
    GEMINI(
        displayName = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-3.5-flash-lite"
    ),
    OPENAI(
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini"
    ),
    ANTHROPIC(
        displayName = "Anthropic",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-3-5-haiku-latest"
    ),
    CUSTOM(
        displayName = "Personalizado",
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
    val userContext: String = "",
    val responseStyle: AIResponseStyle = AIResponseStyle.DEFAULT,
    val customInstructions: String = "",
    val enableConversationContext: Boolean = true,
    val temperature: Double = 0.6,
    val maxTokens: Int = 180,
    val timeoutSeconds: Int = 8,
    val historySize: Int = 4,
    val fallbackReply: String = "Gracias por tu mensaje. Te responderé en cuanto esté disponible.",
    val replyWithFallbackOnError: Boolean = true
) {
    fun buildEffectiveSystemPrompt(): String {
        val parts = mutableListOf<String>()
        if (userContext.isNotBlank()) {
            parts.add("Contexto sobre el usuario que representas:\n" + userContext.trim())
        }
        parts.add("Estilo de respuesta (${responseStyle.title}): ${responseStyle.directive}")
        if (customInstructions.isNotBlank()) {
            parts.add("Instrucciones personalizadas y voz:\n" + customInstructions.trim())
        }
        parts.add("Responde siempre en el mismo idioma del mensaje recibido y sin inventar datos que no se hayan indicado.")
        return parts.joinToString("\n\n")
    }
}

data class ScheduleConfig(
    val enabled: Boolean = false,
    val startHour: Int = 9,
    val endHour: Int = 20,
    val activeDays: Set<Int> = setOf(2, 3, 4, 5, 6)
)

data class AppSettings(
    val masterEnabled: Boolean = false,
    val hasSeenWelcome: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentTheme: AccentTheme = AccentTheme.BLURPLE,
    val enabledChannels: Set<String> = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.instagram.android"
    ),
    val ignoreGroups: Boolean = true,
    val audienceMode: AudienceMode = AudienceMode.EVERYONE,
    val excludedContacts: Set<String> = emptySet(),
    val cooldownSeconds: Int = 60,
    val cooldownMode: CooldownMode = CooldownMode.EVERYONE,
    val cooldownContacts: Set<String> = emptySet(),
    val perContactCooldownSeconds: Map<String, Int> = emptyMap(),
    val schedule: ScheduleConfig = ScheduleConfig(),
    val rules: List<ReplyRule> = defaultRules(),
    val aiConfig: AIConfig = AIConfig()
) {
    companion object {
        fun defaultRules(): List<ReplyRule> = listOf(
            ReplyRule(
                name = "Saludo rápido",
                matchType = MatchType.KEYWORD,
                pattern = "hola,buenas,hey",
                replyText = "¡Hola {nombre}! Gracias por escribir. En breve te atiendo.",
                useAI = false,
                enabled = true
            ),
            ReplyRule(
                name = "Respuesta por defecto (IA)",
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
