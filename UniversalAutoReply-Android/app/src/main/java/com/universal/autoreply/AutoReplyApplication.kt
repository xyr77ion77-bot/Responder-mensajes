package com.universal.autoreply

import android.app.Application
import com.universal.autoreply.adapters.channel.android.ActiveStatusNotification
import com.universal.autoreply.ui.AppContainer

class AutoReplyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ActiveStatusNotification.sync(this, container.storage.loadSettings())
    }
}
