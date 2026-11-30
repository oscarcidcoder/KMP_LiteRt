package com.app.assistant.infrastructure.litert

import kotlinx.coroutines.flow.Flow

interface ModelStoragePort {
    suspend fun getLocalModelPath(): String?
    suspend fun isModelReady(): Boolean
    fun downloadModel(url: String, expectedSha256: String): Flow<Float>
}

interface LiteRtRuntimePort {
    suspend fun initialize(modelPath: String, useGpu: Boolean = true)
    fun generateStream(prompt: String): Flow<String>
    suspend fun cancelGeneration()
    suspend fun release()
}
