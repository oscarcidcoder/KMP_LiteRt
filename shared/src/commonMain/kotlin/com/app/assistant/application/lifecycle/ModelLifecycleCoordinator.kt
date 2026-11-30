package com.app.assistant.application.lifecycle

import com.app.assistant.infrastructure.litert.LiteRtRuntimePort
import com.app.assistant.infrastructure.litert.ModelStoragePort
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ModelLifecycleCoordinator(
    private val runtime: LiteRtRuntimePort,
    private val modelStorage: ModelStoragePort
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    private var isLoaded = false

    fun onAppForeground() {
        scope.launch {
            mutex.withLock {
                if (isLoaded) return@withLock
                val path = modelStorage.getLocalModelPath() ?: return@withLock
                if (modelStorage.isModelReady()) {
                    runtime.initialize(modelPath = path, useGpu = true)
                    isLoaded = true
                }
            }
        }
    }

    fun onAppBackground() {
        scope.launch {
            mutex.withLock {
                if (!isLoaded) return@withLock
                runtime.release()
                isLoaded = false
            }
        }
    }
}
