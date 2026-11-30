package com.app.assistant

import android.app.Application
import com.app.assistant.application.lifecycle.ModelLifecycleCoordinator
import com.app.assistant.di.AndroidModelLifecycleObserver
import com.app.assistant.di.initAssistantKoin
import com.app.assistant.ui.di.uiAssistantModule
import org.koin.android.ext.koin.androidContext

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koinApp = initAssistantKoin(uiModules = listOf(uiAssistantModule)) {
            androidContext(this@MainApplication)
        }
        val coordinator = koinApp.koin.get<ModelLifecycleCoordinator>()
        AndroidModelLifecycleObserver(coordinator).register()
    }
}
