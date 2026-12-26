package com.universal.autoreply.ui

import android.content.Context
import com.universal.autoreply.adapters.ai.AIProviderFactory
import com.universal.autoreply.adapters.contacts.PhoneContactsAdapter
import com.universal.autoreply.adapters.storage.AndroidStorageAdapter
import com.universal.autoreply.adapters.storage.SqliteLoggerAdapter
import com.universal.autoreply.core.engine.AutoReplyEngine
import com.universal.autoreply.core.model.AppSettings
import kotlinx.coroutines.flow.MutableSharedFlow

class AppContainer(val appContext: Context) {
    val storage = AndroidStorageAdapter(appContext)
    val logger = SqliteLoggerAdapter(appContext, maxEntries = 300)
    val contacts = PhoneContactsAdapter(appContext)
    val settingsChangedFlow = MutableSharedFlow<AppSettings>(extraBufferCapacity = 4)
    val engine = AutoReplyEngine(
        storage = storage,
        logger = logger,
        contactsPort = contacts,
        aiProviderResolver = { settings -> AIProviderFactory.get(settings.aiConfig.provider) }
    )
}
