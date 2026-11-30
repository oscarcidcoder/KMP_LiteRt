package com.app.assistant.infrastructure.litert

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface IosLiteRtNativeBridge {
    fun initialize(modelPath: String, useGpu: Boolean, onComplete: (String?) -> Unit)
    fun generateStream(
        prompt: String,
        onToken: (String) -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    )
    fun cancel()
    fun release()
}

class IosLiteRtEngine(
    private val swiftBridge: IosLiteRtNativeBridge
) : LiteRtRuntimePort {

    override suspend fun initialize(modelPath: String, useGpu: Boolean) {
        suspendCancellableCoroutine { cont ->
            swiftBridge.initialize(modelPath, useGpu) { errorMsg ->
                if (errorMsg == null) cont.resume(Unit)
                else cont.resumeWithException(RuntimeException(errorMsg))
            }
        }
    }

    override fun generateStream(prompt: String): Flow<String> = callbackFlow {
        swiftBridge.generateStream(
            prompt = prompt,
            onToken = { token -> trySend(token) },
            onDone = { close() },
            onError = { errorMsg -> close(RuntimeException(errorMsg)) }
        )
        awaitClose { swiftBridge.cancel() }
    }

    override suspend fun cancelGeneration() = swiftBridge.cancel()
    override suspend fun release() = swiftBridge.release()
}
