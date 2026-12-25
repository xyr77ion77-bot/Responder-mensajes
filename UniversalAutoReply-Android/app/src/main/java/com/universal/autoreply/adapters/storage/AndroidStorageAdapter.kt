package com.universal.autoreply.adapters.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.universal.autoreply.core.model.AIConfig
import com.universal.autoreply.core.model.AIProviderPreset
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.FilterMode
import com.universal.autoreply.core.model.MatchType
import com.universal.autoreply.core.model.ReplyRule
import com.universal.autoreply.core.model.ScheduleConfig
import com.universal.autoreply.core.ports.StorageAdapter
import org.json.JSONArray
import org.json.JSONObject

class AndroidStorageAdapter(context: Context) : StorageAdapter {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("autoreply_settings", Context.MODE_PRIVATE)

    private val securePrefs: SharedPreferences = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "autoreply_secrets",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        context.getSharedPreferences("autoreply_secrets_fallback", Context.MODE_PRIVATE)
    }

    override fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS_JSON, null) ?: return AppSettings()
        val settings = runCatching { parseSettings(raw) }.getOrElse { AppSettings() }
        val apiKey = securePrefs.getString(KEY_API_KEY, "").orEmpty()
        return settings.copy(aiConfig = settings.aiConfig.copy(apiKey = apiKey))
    }

    override fun saveSettings(settings: AppSettings) {
        val json = serializeSettings(settings, includeApiKey = false)
        prefs.edit().putString(KEY_SETTINGS_JSON, json).apply()
        securePrefs.edit().putString(KEY_API_KEY, settings.aiConfig.apiKey).apply()
    }

    override fun exportToJson(settings: AppSettings, includeApiKey: Boolean): String {
        return serializeSettings(settings, includeApiKey = includeApiKey)
    }

    override fun importFromJson(json: String): AppSettings {
        val imported = parseSettings(json)
        val currentKey = securePrefs.getString(KEY_API_KEY, "").orEmpty()
        val finalSettings = if (imported.aiConfig.apiKey.isBlank()) {
            imported.copy(aiConfig = imported.aiConfig.copy(apiKey = currentKey))
        } else {
            imported
        }
        saveSettings(finalSettings)
        return finalSettings
    }

    private fun serializeSettings(settings: AppSettings, includeApiKey: Boolean): String {
        val root = JSONObject().apply {
            put("masterEnabled", settings.masterEnabled)
            put("enabledChannels", JSONArray(settings.enabledChannels.toList()))
            put("ignoreGroups", settings.ignoreGroups)
            put("cooldownSeconds", settings.cooldownSeconds)
            put("filterMode", settings.filterMode.name)
            put("contactFilterList", JSONArray(settings.contactFilterList.toList()))

            put(
                "schedule",
                JSONObject().apply {
                    put("enabled", settings.schedule.enabled)
                    put("startHour", settings.schedule.startHour)
                    put("endHour", settings.schedule.endHour)
                    put("activeDays", JSONArray(settings.schedule.activeDays.toList()))
                }
            )

            put(
                "rules",
                JSONArray().apply {
                    settings.rules.forEach { rule ->
                        put(
                            JSONObject().apply {
                                put("id", rule.id)
                                put("name", rule.name)
                                put("matchType", rule.matchType.name)
                                put("pattern", rule.pattern)
                                put("replyText", rule.replyText)
                                put("useAI", rule.useAI)
                                put("enabled", rule.enabled)
                            }
                        )
                    }
                }
            )

            put(
                "aiConfig",
                JSONObject().apply {
                    put("enabled", settings.aiConfig.enabled)
                    put("provider", settings.aiConfig.provider.name)
                    put("baseUrl", settings.aiConfig.baseUrl)
                    put("apiKey", if (includeApiKey) settings.aiConfig.apiKey else "")
                    put("model", settings.aiConfig.model)
                    put("systemPrompt", settings.aiConfig.systemPrompt)
                    put("temperature", settings.aiConfig.temperature)
                    put("maxTokens", settings.aiConfig.maxTokens)
                    put("timeoutSeconds", settings.aiConfig.timeoutSeconds)
                    put("historySize", settings.aiConfig.historySize)
                    put("fallbackReply", settings.aiConfig.fallbackReply)
                    put("replyWithFallbackOnError", settings.aiConfig.replyWithFallbackOnError)
                }
            )
        }
        return root.toString(2)
    }

    private fun parseSettings(raw: String): AppSettings {
        val root = JSONObject(raw)
        val channels = root.optJSONArray("enabledChannels")?.toStringSet()
            ?: AppSettings().enabledChannels
        val contacts = root.optJSONArray("contactFilterList")?.toStringSet() ?: emptySet()

        val schedObj = root.optJSONObject("schedule")
        val schedule = if (schedObj != null) {
            ScheduleConfig(
                enabled = schedObj.optBoolean("enabled", false),
                startHour = schedObj.optInt("startHour", 9),
                endHour = schedObj.optInt("endHour", 20),
                activeDays = schedObj.optJSONArray("activeDays")?.toIntSet() ?: setOf(2, 3, 4, 5, 6)
            )
        } else {
            ScheduleConfig()
        }

        val rulesArr = root.optJSONArray("rules")
        val rules = if (rulesArr != null) {
            (0 until rulesArr.length()).map { i ->
                val obj = rulesArr.getJSONObject(i)
                ReplyRule(
                    id = obj.optString("id"),
                    name = obj.optString("name", "Regla"),
                    matchType = runCatching {
                        MatchType.valueOf(obj.optString("matchType", MatchType.KEYWORD.name))
                    }.getOrDefault(MatchType.KEYWORD),
                    pattern = obj.optString("pattern", ""),
                    replyText = obj.optString("replyText", ""),
                    useAI = obj.optBoolean("useAI", false),
                    enabled = obj.optBoolean("enabled", true)
                )
            }
        } else {
            AppSettings.defaultRules()
        }

        val aiObj = root.optJSONObject("aiConfig")
        val aiConfig = if (aiObj != null) {
            AIConfig(
                enabled = aiObj.optBoolean("enabled", false),
                provider = runCatching {
                    AIProviderPreset.valueOf(aiObj.optString("provider", AIProviderPreset.GEMINI.name))
                }.getOrDefault(AIProviderPreset.GEMINI),
                baseUrl = aiObj.optString("baseUrl", AIProviderPreset.GEMINI.defaultBaseUrl),
                apiKey = aiObj.optString("apiKey", ""),
                model = aiObj.optString("model", AIProviderPreset.GEMINI.defaultModel),
                systemPrompt = aiObj.optString("systemPrompt", AIConfig().systemPrompt),
                temperature = aiObj.optDouble("temperature", 0.6),
                maxTokens = aiObj.optInt("maxTokens", 160),
                timeoutSeconds = aiObj.optInt("timeoutSeconds", 8),
                historySize = aiObj.optInt("historySize", 4),
                fallbackReply = aiObj.optString("fallbackReply", AIConfig().fallbackReply),
                replyWithFallbackOnError = aiObj.optBoolean("replyWithFallbackOnError", true)
            )
        } else {
            AIConfig()
        }

        return AppSettings(
            masterEnabled = root.optBoolean("masterEnabled", false),
            enabledChannels = channels,
            ignoreGroups = root.optBoolean("ignoreGroups", true),
            cooldownSeconds = root.optInt("cooldownSeconds", 60),
            filterMode = runCatching {
                FilterMode.valueOf(root.optString("filterMode", FilterMode.ALL.name))
            }.getOrDefault(FilterMode.ALL),
            contactFilterList = contacts,
            schedule = schedule,
            rules = rules,
            aiConfig = aiConfig
        )
    }

    private fun JSONArray.toStringSet(): Set<String> =
        (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }.toSet()

    private fun JSONArray.toIntSet(): Set<Int> =
        (0 until length()).map { optInt(it) }.toSet()

    companion object {
        private const val KEY_SETTINGS_JSON = "settings_json"
        private const val KEY_API_KEY = "ai_api_key"
    }
}
