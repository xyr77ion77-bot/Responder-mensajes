package com.universal.autoreply.adapters.storage

import com.universal.autoreply.core.model.LogEntry
import com.universal.autoreply.core.model.LogLevel
import com.universal.autoreply.core.ports.LoggerPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class InMemoryLogger(private val maxEntries: Int = 120) : LoggerPort {

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logsFlow: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    override fun log(level: LogLevel, channel: String, sender: String, summary: String) {
        val entry = LogEntry(
            level = level,
            channel = channel,
            sender = sender,
            summary = summary
        )
        synchronized(this) {
            _logs.value = (listOf(entry) + _logs.value).take(maxEntries)
        }
    }

    override fun getLogs(): List<LogEntry> = _logs.value

    override fun clear() {
        synchronized(this) {
            _logs.value = emptyList()
        }
    }
}
