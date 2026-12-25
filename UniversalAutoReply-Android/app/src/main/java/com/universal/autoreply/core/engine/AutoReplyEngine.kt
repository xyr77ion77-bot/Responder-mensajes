package com.universal.autoreply.core.engine

import com.universal.autoreply.core.model.AIResult
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.ChatTurn
import com.universal.autoreply.core.model.FilterMode
import com.universal.autoreply.core.model.IncomingMessage
import com.universal.autoreply.core.model.LogLevel
import com.universal.autoreply.core.model.MatchType
import com.universal.autoreply.core.model.OutgoingReply
import com.universal.autoreply.core.model.ReplyRule
import com.universal.autoreply.core.model.ScheduleConfig
import com.universal.autoreply.core.ports.AIProviderAdapter
import com.universal.autoreply.core.ports.LoggerPort
import com.universal.autoreply.core.ports.MessageChannelAdapter
import com.universal.autoreply.core.ports.StorageAdapter
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/**
 * Núcleo universal del autorespondedor.
 * No depende de Android ni de ninguna librería externa específica de plataforma.
 */
class AutoReplyEngine(
    private val storage: StorageAdapter,
    private val logger: LoggerPort,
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

        if (!settings.masterEnabled) return null

        if (message.text.isBlank()) {
            return null
        }

        if (settings.enabledChannels.isNotEmpty() && message.channelId !in settings.enabledChannels) {
            return null
        }

        if (settings.ignoreGroups && message.isGroup) {
            logger.log(LogLevel.SKIPPED, message.channelId, message.senderName, "Grupo ignorado")
            return null
        }

        if (!passesContactFilter(message.senderName, settings.filterMode, settings.contactFilterList)) {
            logger.log(LogLevel.SKIPPED, message.channelId, message.senderName, "Filtrado por lista de contactos")
            return null
        }

        if (!isWithinSchedule(settings.schedule, message.timestampMillis)) {
            logger.log(LogLevel.SKIPPED, message.channelId, message.senderName, "Fuera de horario activo")
            return null
        }

        val conversationKey = "${message.channelId}::${message.conversationId}"

        // Protección contra bucles: ignora si coincide exactamente con nuestra última respuesta
        val previousOwnText = lastSentTexts[conversationKey]
        if (previousOwnText != null && previousOwnText.equals(message.text.trim(), ignoreCase = true)) {
            return null
        }

        // Control de enfriamiento (cooldown)
        val cooldownMillis = settings.cooldownSeconds * 1000L
        val lastReplyAt = lastReplyTimestamps[conversationKey] ?: 0L
        if (cooldownMillis > 0 && (message.timestampMillis - lastReplyAt) < cooldownMillis) {
            logger.log(
                LogLevel.SKIPPED,
                message.channelId,
                message.senderName,
                "En cooldown (${settings.cooldownSeconds}s)"
            )
            return null
        }

        val matchedRule = findMatchingRule(message.text, settings.rules)
            ?: return null

        val replyContent = resolveReplyText(matchedRule, settings, conversationKey, message)
            ?: return null

        val sent = channelAdapter.sendReply(message, replyContent.first)
        if (sent) {
            lastReplyTimestamps[conversationKey] = System.currentTimeMillis()
            lastSentTexts[conversationKey] = replyContent.first.trim()
            appendHistory(
                key = conversationKey,
                userText = message.text,
                assistantText = replyContent.first,
                maxTurns = settings.aiConfig.historySize
            )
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
                summary = "No se pudo enviar la respuesta a través del canal"
            )
            return null
        }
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
            val history = getHistory(conversationKey)
            return when (val result = adapter.generateReply(aiConfig, history, message)) {
                is AIResult.Success -> result.text.trim() to true
                is AIResult.Error -> {
                    logger.log(LogLevel.ERROR, message.channelId, message.senderName, "Error IA: ${result.message}")
                    if (aiConfig.replyWithFallbackOnError) {
                        val fallback = rule.replyText.ifBlank { aiConfig.fallbackReply }
                        if (fallback.isNotBlank()) fallback to false else null
                    } else {
                        null
                    }
                }
            }
        }

        val staticText = rule.replyText.ifBlank { aiConfig.fallbackReply }
        return if (staticText.isNotBlank()) staticText to false else null
    }

    internal fun findMatchingRule(text: String, rules: List<ReplyRule>): ReplyRule? {
        val normalized = text.trim().lowercase()
        val activeRules = rules.filter { it.enabled }

        for (rule in activeRules) {
            if (rule.matchType == MatchType.DEFAULT) continue
            val matched = when (rule.matchType) {
                MatchType.EXACT -> normalized == rule.pattern.trim().lowercase()
                MatchType.KEYWORD -> rule.pattern
                    .split(",")
                    .map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() }
                    .any { normalized.contains(it) }
                MatchType.REGEX -> runCatching {
                    Regex(rule.pattern, RegexOption.IGNORE_CASE).containsMatchIn(text)
                }.getOrDefault(false)
                MatchType.DEFAULT -> false
            }
            if (matched) return rule
        }

        return activeRules.firstOrNull { it.matchType == MatchType.DEFAULT }
    }

    internal fun passesContactFilter(
        senderName: String,
        filterMode: FilterMode,
        filterList: Set<String>
    ): Boolean {
        if (filterMode == FilterMode.ALL) return true
        val normalizedSender = senderName.trim().lowercase()
        val inList = filterList.any { it.trim().lowercase() == normalizedSender }
        return when (filterMode) {
            FilterMode.WHITELIST -> inList
            FilterMode.BLACKLIST -> !inList
            FilterMode.ALL -> true
        }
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
        synchronized(deque) {
            return deque.toList()
        }
    }

    private fun appendHistory(key: String, userText: String, assistantText: String, maxTurns: Int) {
        if (maxTurns <= 0) return
        val deque = conversationHistory.getOrPut(key) { ArrayDeque() }
        synchronized(deque) {
            deque.addLast(ChatTurn(role = "user", content = userText))
            deque.addLast(ChatTurn(role = "assistant", content = assistantText))
            while (deque.size > maxTurns) {
                deque.removeFirst()
            }
        }
    }

    fun clearRuntimeCaches() {
        lastReplyTimestamps.clear()
        lastSentTexts.clear()
        conversationHistory.clear()
    }
}
