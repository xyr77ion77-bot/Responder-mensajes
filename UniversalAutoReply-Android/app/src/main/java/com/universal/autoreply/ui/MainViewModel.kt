package com.universal.autoreply.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.universal.autoreply.adapters.ai.AIProviderFactory
import com.universal.autoreply.core.model.AIConfig
import com.universal.autoreply.core.model.AIResult
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.LogEntry
import com.universal.autoreply.core.model.ReplyRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val _settings = MutableStateFlow(container.storage.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val logs: StateFlow<List<LogEntry>> = container.logger.logsFlow

    private val _testStatus = MutableStateFlow<String?>(null)
    val testStatus: StateFlow<String?> = _testStatus.asStateFlow()

    private val _isTestingAI = MutableStateFlow(false)
    val isTestingAI: StateFlow<Boolean> = _isTestingAI.asStateFlow()

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        container.storage.saveSettings(updated)
    }

    fun toggleChannel(packageName: String) {
        updateSettings { current ->
            val next = current.enabledChannels.toMutableSet()
            if (!next.add(packageName)) next.remove(packageName)
            current.copy(enabledChannels = next)
        }
    }

    fun addOrUpdateRule(rule: ReplyRule) {
        updateSettings { current ->
            val index = current.rules.indexOfFirst { it.id == rule.id }
            val next = current.rules.toMutableList()
            if (index >= 0) next[index] = rule else next.add(0, rule)
            current.copy(rules = next)
        }
    }

    fun deleteRule(ruleId: String) {
        updateSettings { current ->
            current.copy(rules = current.rules.filterNot { it.id == ruleId })
        }
    }

    fun updateAIConfig(transform: (AIConfig) -> AIConfig) {
        updateSettings { current ->
            current.copy(aiConfig = transform(current.aiConfig))
        }
    }

    fun testAIConnection() {
        val config = _settings.value.aiConfig
        if (config.apiKey.isBlank()) {
            _testStatus.value = "Introduce una API Key antes de probar."
            return
        }
        viewModelScope.launch {
            _isTestingAI.value = true
            _testStatus.value = "Probando conexión..."
            val adapter = AIProviderFactory.get(config.provider)
            _testStatus.value = when (val res = adapter.testConnection(config)) {
                is AIResult.Success -> "OK: ${res.text}"
                is AIResult.Error -> "Error: ${res.message}"
            }
            _isTestingAI.value = false
        }
    }

    fun clearLogs() = container.logger.clear()

    fun exportConfigJson(includeApiKey: Boolean = false): String {
        return container.storage.exportToJson(_settings.value, includeApiKey)
    }

    fun importConfigJson(json: String): Boolean {
        return runCatching {
            val imported = container.storage.importFromJson(json)
            _settings.value = imported
            true
        }.getOrDefault(false)
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(container) as T
                }
            }
    }
}
