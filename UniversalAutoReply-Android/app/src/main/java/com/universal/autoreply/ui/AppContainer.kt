package com.universal.autoreply.ui

import android.content.Context
import com.universal.autoreply.adapters.ai.AIProviderFactory
import com.universal.autoreply.adapters.storage.AndroidStorageAdapter
import com.universal.autoreply.adapters.storage.InMemoryLogger
import com.universal.autoreply.core.engine.AutoReplyEngine

class AppContainer(context: Context) {
    val storage = AndroidStorageAdapter(context)
    val logger = InMemoryLogger(maxEntries = 100)
    val engine = AutoReplyEngine(
        storage = storage,
        logger = logger,
        aiProviderResolver = { settings -> AIProviderFactory.get(settings.aiConfig.provider) }
    )
}
