package com.app.assistant.di

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.room.RoomDatabase
import com.app.assistant.application.lifecycle.ModelLifecycleCoordinator
import com.app.assistant.infrastructure.litert.AndroidLiteRtEngine
import com.app.assistant.infrastructure.litert.LiteRtRuntimePort
import com.app.assistant.infrastructure.litert.ModelStoragePort
import com.app.assistant.infrastructure.persistence.AndroidModelStorage
import com.app.assistant.infrastructure.persistence.room.AssistantDatabase
import com.app.assistant.infrastructure.persistence.room.getAndroidDatabaseBuilder
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAssistantModule: Module = module {
    single<RoomDatabase.Builder<AssistantDatabase>> {
        getAndroidDatabaseBuilder(context = androidContext())
    }
    single<ModelStoragePort> { AndroidModelStorage(context = androidContext()) }
    single<LiteRtRuntimePort> { AndroidLiteRtEngine() }
}

class AndroidModelLifecycleObserver(
    private val coordinator: ModelLifecycleCoordinator
) : DefaultLifecycleObserver {

    fun register() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        coordinator.onAppForeground()
    }

    override fun onStop(owner: LifecycleOwner) {
        coordinator.onAppBackground()
    }
}
