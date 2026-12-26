package com.universal.autoreply.core.engine

import com.universal.autoreply.core.model.AIResult
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.AudienceMode
import com.universal.autoreply.core.model.ChatScope
import com.universal.autoreply.core.model.ChatTurn
import com.universal.autoreply.core.model.CooldownMode
import com.universal.autoreply.core.model.IncomingMessage
import com.universal.autoreply.core.model.LogLevel
import com.universal.autoreply.core.model.MatchType
import com.universal.autoreply.core.model.OutgoingReply
import com.universal.autoreply.core.model.ReplyRule
import com.universal.autoreply.core.model.ScheduleConfig
import com.universal.autoreply.core.ports.AIProviderAdapter
import com.universal.autoreply.core.ports.ContactsPort
import com.universal.autoreply.core.ports.LoggerPort
import com.universal.autoreply.core.ports.MessageChannelAdapter
import com.universal.autoreply.core.ports.StorageAdapter
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Núcleo universal (Arquitectura Hexagonal) sin dependencias de Android.
 */
class AutoReplyEngine(
    private val storage: StorageAdapter,
    private val logger: LoggerPort,
    private val contactsPort: ContactsPort,
    private val aiProviderResolver: (AppSettings) -> AIProviderAdapter
) {
    private val lastReplyTimestamps = ConcurrentHashMap<String, Long>()
    private val lastSentTexts = ConcurrentHashMap<String, String>()
    private val conversationHistory = ConcurrentHashMap<String, ArrayDeque<ChatTurn>>()

    suspend fun processIncoming(
        message: IncomingMessage,
        channelAdapter: MessageChannelAdapter
    ): OutgoingReply? {
        val settings = storage.loadSettings()

        if (!settings.masterEnabled || message.text.isBlank()) return null

        if (settings.enabledChannels.isNotEmpty() && message.channelId !in settings.enabledChannels) {
            return null
        }

        if (settings.ignoreGroups && message.isGroup) {
            logger.log(LogLevel.SKIPPED, message.channelId, message.senderName, "Grupo ignorado")
            return null
        }

        val isSavedContact = contactsPort.isSavedContact(message.senderName)
        if (!passesAudience(message.senderName, isSavedContact, settings.audienceMode, settings.excludedContacts)) {
            logger.log(
                LogLevel.SKIPPED,
                message.channelId,
                message.senderName,
                "Excluido por regla de audiencia (${settings.audienceMode.label})"
            )
            return null
        }

        if (!isWithinSchedule(settings.schedule, message.timestampMillis)) {
            logger.log(LogLevel.SKIPPED, message.channelId, message.senderName, "Fuera de horario activo")
            return null
        }

        val conversationKey = "${message.channelId}::${message.conversationId}"

        // Protección contra bucles infinitos
        val previousOwnText = lastSentTexts[conversationKey]
        if (previousOwnText != null && previousOwnText.equals(message.text.trim(), ignoreCase = true)) {
            return null
        }

        val matchedRule = findMatchingRule(message, settings.rules) ?: return null

        // Evaluación de cooldown (global, por audiencia o personalizado por contacto)
        val cooldownSec = resolveCooldownSeconds(
            senderName = message.senderName,
            isSavedContact = isSavedContact,
            settings = settings,
            matchedRule = matchedRule
        )
        val cooldownMillis = cooldownSec * 1000L
        val lastReplyAt = lastReplyTimestamps[conversationKey] ?: 0L
        if (cooldownMillis > 0 && (message.timestampMillis - lastReplyAt) < cooldownMillis) {
            logger.log(
                LogLevel.SKIPPED,
                message.channelId,
                message.senderName,
                "En cooldown (${cooldownSec}s)"
            )
            return null
        }

        val replyContent = resolveReplyText(matchedRule, settings, conversationKey, message)
            ?: return null

        if (matchedRule.delaySeconds > 0) {
            delay(matchedRule.delaySeconds.coerceIn(1, 30) * 1000L)
        }

        val sent = channelAdapter.sendReply(message, replyContent.first)
        if (sent) {
            lastReplyTimestamps[conversationKey] = System.currentTimeMillis()
            lastSentTexts[conversationKey] = replyContent.first.trim()
            if (settings.aiConfig.enableConversationContext) {
                appendHistory(
                    key = conversationKey,
                    userText = message.text,
                    assistantText = replyContent.first,
                    maxTurns = settings.aiConfig.historySize
                )
            }
            logger.log(
                level = LogLevel.SENT,
                channel = message.channelId,
                sender = message.senderName,
                summary = if (replyContent.second) "[IA] ${replyContent.first}" else replyContent.first
            )
            return OutgoingReply(
                conversationId = message.conversationId,
                channelId = message.channelId,
                text = replyContent.first,
                usedAI = replyContent.second,
                matchedRuleId = matchedRule.id
            )
        } else {
            logger.log(
                level = LogLevel.ERROR,
                channel = message.channelId,
                sender = message.senderName,
                summary = "No se pudo enviar la respuesta en el canal"
            )
            return null
        }
    }

    internal fun passesAudience(
        senderName: String,
        isSavedContact: Boolean,
        audienceMode: AudienceMode,
        excludedContacts: Set<String>
    ): Boolean {
        val norm = senderName.trim().lowercase()
        val isExcluded = excludedContacts.any { it.trim().lowercase() == norm }
        return when (audienceMode) {
            AudienceMode.EVERYONE -> true
            AudienceMode.MY_CONTACTS -> isSavedContact
            AudienceMode.MY_CONTACTS_EXCEPT -> isSavedContact && !isExcluded
            AudienceMode.NOBODY -> false
        }
    }

    internal fun resolveCooldownSeconds(
        senderName: String,
        isSavedContact: Boolean,
        settings: AppSettings,
        matchedRule: ReplyRule
    ): Int {
        // 1) Cooldown específico de la regla si existe
        matchedRule.overrideCooldownSeconds?.let { return it.coerceAtLeast(0) }

        // 2) Cooldown personalizado por contacto
        val norm = senderName.trim().lowercase()
        settings.perContactCooldownSeconds.entries
            .firstOrNull { it.key.trim().lowercase() == norm }
            ?.let { return it.value.coerceAtLeast(0) }

        // 3) Audiencia de cooldown estilo WhatsApp
        val inList = settings.cooldownContacts.any { it.trim().lowercase() == norm }
        val applies = when (settings.cooldownMode) {
            CooldownMode.EVERYONE -> true
            CooldownMode.MY_CONTACTS -> isSavedContact
            CooldownMode.MY_CONTACTS_EXCEPT -> isSavedContact && !inList
            CooldownMode.SELECTED_ONLY -> inList
            CooldownMode.NOBODY -> false
        }
        return if (applies) settings.cooldownSeconds.coerceAtLeast(0) else 0
    }

    private suspend fun resolveReplyText(
        rule: ReplyRule,
        settings: AppSettings,
        conversationKey: String,
        message: IncomingMessage
    ): Pair<String, Boolean>? {
        val aiConfig = settings.aiConfig
        if (rule.useAI && aiConfig.enabled && aiConfig.apiKey.isNotBlank()) {
            val adapter = aiProviderResolver(settings)
            val history = if (aiConfig.enableConversationContext) getHistory(conversationKey) else emptyList()
            return when (val result = adapter.generateReply(aiConfig, history, message)) {
                is AIResult.Success -> applyTemplateVars(result.text.trim(), message) to true
                is AIResult.Error -> {
                    logger.log(LogLevel.ERROR, message.channelId, message.senderName, "Error IA: ${result.message}")
                    if (aiConfig.replyWithFallbackOnError) {
                        val fallback = rule.replyText.ifBlank { aiConfig.fallbackReply }
                        if (fallback.isNotBlank()) applyTemplateVars(fallback, message) to false else null
                    } else {
                        null
                    }
                }
            }
        }

        val staticText = rule.replyText.ifBlank { aiConfig.fallbackReply }
        return if (staticText.isNotBlank()) applyTemplateVars(staticText, message) to false else null
    }

    private fun applyTemplateVars(template: String, message: IncomingMessage): String {
        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMillis))
        return template
            .replace("{nombre}", message.senderName)
            .replace("{hora}", timeText)
            .replace("{mensaje}", message.text)
    }

    internal fun findMatchingRule(message: IncomingMessage, rules: List<ReplyRule>): ReplyRule? {
        val text = message.text.trim()
        val activeRules = rules.filter { rule ->
            rule.enabled &&
                (rule.targetChannel.isNullOrBlank() || rule.targetChannel == message.channelId) &&
                when (rule.chatScope) {
                    ChatScope.ALL -> true
                    ChatScope.DIRECT_ONLY -> !message.isGroup
                    ChatScope.GROUPS_ONLY -> message.isGroup
                }
        }

        for (rule in activeRules) {
            if (rule.matchType == MatchType.DEFAULT) continue
            val haystack = if (rule.caseSensitive) text else text.lowercase()
            val matched = when (rule.matchType) {
                MatchType.EXACT -> {
                    val needle = if (rule.caseSensitive) rule.pattern.trim() else rule.pattern.trim().lowercase()
                    haystack == needle
                }
                MatchType.KEYWORD -> rule.pattern
                    .split(",")
                    .map { if (rule.caseSensitive) it.trim() else it.trim().lowercase() }
                    .filter { it.isNotEmpty() }
                    .any { haystack.contains(it) }
                MatchType.STARTS_WITH -> {
                    val needle = if (rule.caseSensitive) rule.pattern.trim() else rule.pattern.trim().lowercase()
                    needle.isNotEmpty() && haystack.startsWith(needle)
                }
                MatchType.CONTAINS_ALL -> {
                    val tokens = rule.pattern
                        .split(",")
                        .map { if (rule.caseSensitive) it.trim() else it.trim().lowercase() }
                        .filter { it.isNotEmpty() }
                    tokens.isNotEmpty() && tokens.all { haystack.contains(it) }
                }
                MatchType.REGEX -> runCatching {
                    val opts = if (rule.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
                    Regex(rule.pattern, opts).containsMatchIn(text)
                }.getOrDefault(false)
                MatchType.DEFAULT -> false
            }
            if (matched) return rule
        }

        return activeRules.firstOrNull { it.matchType == MatchType.DEFAULT }
    }

    internal fun isWithinSchedule(schedule: ScheduleConfig, timestampMillis: Long): Boolean {
        if (!schedule.enabled) return true
        val calendar = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val day = calendar.get(Calendar.DAY_OF_WEEK)
        if (day !in schedule.activeDays) return false

        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        return if (schedule.startHour <= schedule.endHour) {
            hour in schedule.startHour until schedule.endHour
        } else {
            hour >= schedule.startHour || hour < schedule.endHour
        }
    }

    private fun getHistory(key: String): List<ChatTurn> {
        val deque = conversationHistory[key] ?: return emptyList()
        synchronized(deque) { return deque.toList() }
    }

    private fun appendHistory(key: String, userText: String, assistantText: String, maxTurns: Int) {
        if (maxTurns <= 0) return
        val deque = conversationHistory.getOrPut(key) { ArrayDeque() }
        synchronized(deque) {
            deque.addLast(ChatTurn(role = "user", content = userText))
            deque.addLast(ChatTurn(role = "assistant", content = assistantText))
            while (deque.size > maxTurns) deque.removeFirst()
        }
    }
}
