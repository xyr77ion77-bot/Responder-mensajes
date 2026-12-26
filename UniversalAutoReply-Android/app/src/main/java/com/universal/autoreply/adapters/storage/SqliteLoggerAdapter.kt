package com.universal.autoreply.adapters.storage

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.universal.autoreply.core.model.LogEntry
import com.universal.autoreply.core.model.LogLevel
import com.universal.autoreply.core.ports.LoggerPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SqliteLoggerAdapter(
    context: Context,
    private val maxEntries: Int = 300
) : SQLiteOpenHelper(context, "nexobot_logs.db", null, 1), LoggerPort {

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logsFlow: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    init {
        _logs.value = readAll()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS logs (" +
                "id TEXT PRIMARY KEY," +
                "ts INTEGER NOT NULL," +
                "level TEXT NOT NULL," +
                "channel TEXT NOT NULL," +
                "sender TEXT NOT NULL," +
                "summary TEXT NOT NULL" +
                ")"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    override fun log(level: LogLevel, channel: String, sender: String, summary: String) {
        val entry = LogEntry(level = level, channel = channel, sender = sender, summary = summary)
        synchronized(this) {
            runCatching {
                val values = ContentValues().apply {
                    put("id", entry.id)
                    put("ts", entry.timestampMillis)
                    put("level", entry.level.name)
                    put("channel", entry.channel)
                    put("sender", entry.sender)
                    put("summary", entry.summary)
                }
                writableDatabase.insert("logs", null, values)
                writableDatabase.execSQL(
                    "DELETE FROM logs WHERE id NOT IN (SELECT id FROM logs ORDER BY ts DESC LIMIT $maxEntries)"
                )
            }
            _logs.value = (listOf(entry) + _logs.value).take(maxEntries)
        }
    }

    private fun readAll(): List<LogEntry> {
        val list = mutableListOf<LogEntry>()
        runCatching {
            readableDatabase.rawQuery(
                "SELECT id, ts, level, channel, sender, summary FROM logs ORDER BY ts DESC LIMIT $maxEntries",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(
                        LogEntry(
                            id = cursor.getString(0),
                            timestampMillis = cursor.getLong(1),
                            level = runCatching { LogLevel.valueOf(cursor.getString(2)) }.getOrDefault(LogLevel.INFO),
                            channel = cursor.getString(3),
                            sender = cursor.getString(4),
                            summary = cursor.getString(5)
                        )
                    )
                }
            }
        }
        return list
    }

    override fun getLogs(): List<LogEntry> = _logs.value

    override fun clear() {
        synchronized(this) {
            runCatching { writableDatabase.delete("logs", null, null) }
            _logs.value = emptyList()
        }
    }
}
