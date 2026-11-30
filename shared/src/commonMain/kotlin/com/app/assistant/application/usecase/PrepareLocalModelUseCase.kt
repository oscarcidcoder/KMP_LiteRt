package com.app.assistant.application.usecase

import com.app.assistant.application.lifecycle.ModelLifecycleCoordinator
import com.app.assistant.infrastructure.litert.ModelStoragePort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion

class PrepareLocalModelUseCase(
    private val modelStorage: ModelStoragePort,
    private val lifecycleCoordinator: ModelLifecycleCoordinator
) {
    operator fun invoke(downloadUrl: String, expectedSha256: String): Flow<Float> = flow {
        if (modelStorage.isModelReady()) {
            lifecycleCoordinator.onAppForeground()
            emit(1.0f)
            return@flow
        }

        modelStorage.downloadModel(downloadUrl, expectedSha256)
            .onCompletion { error ->
                if (error == null) {
                    lifecycleCoordinator.onAppForeground()
                }
            }
            .collect { progress ->
                emit(progress)
            }
    }
}
