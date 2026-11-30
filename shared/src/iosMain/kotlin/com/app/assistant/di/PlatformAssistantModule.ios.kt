package com.app.assistant.di

import androidx.room.RoomDatabase
import com.app.assistant.application.lifecycle.ModelLifecycleCoordinator
import com.app.assistant.infrastructure.litert.IosLiteRtEngine
import com.app.assistant.infrastructure.litert.IosLiteRtNativeBridge
import com.app.assistant.infrastructure.litert.LiteRtRuntimePort
import com.app.assistant.infrastructure.litert.ModelStoragePort
import com.app.assistant.infrastructure.persistence.IosModelStorage
import com.app.assistant.infrastructure.persistence.room.AssistantDatabase
import com.app.assistant.infrastructure.persistence.room.getIosDatabaseBuilder
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue

private var swiftBridgeInstance: IosLiteRtNativeBridge? = null

actual val platformAssistantModule: Module = module {
    single<RoomDatabase.Builder<AssistantDatabase>> {
        getIosDatabaseBuilder()
    }
    single<ModelStoragePort> { IosModelStorage() }
    single<LiteRtRuntimePort> {
        val bridge = requireNotNull(swiftBridgeInstance) {
            "Debes llamar a IosKoinHelper.start(bridge) desde Swift antes de usar el asistente."
        }
        IosLiteRtEngine(swiftBridge = bridge)
    }
}

object IosKoinHelper : KoinComponent {
    fun start(swiftBridge: IosLiteRtNativeBridge, uiModules: List<Module> = emptyList()) {
        swiftBridgeInstance = swiftBridge
        initAssistantKoin(uiModules = uiModules)
        registerLifecycleObservers()
    }

    private fun registerLifecycleObservers() {
        val coordinator: ModelLifecycleCoordinator = get()
        val center = NSNotificationCenter.defaultCenter

        center.addObserverForName(
            name = platform.UIKit.UIApplicationDidBecomeActiveNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            coordinator.onAppForeground()
        }

        center.addObserverForName(
            name = platform.UIKit.UIApplicationDidEnterBackgroundNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            coordinator.onAppBackground()
        }
    }
}
