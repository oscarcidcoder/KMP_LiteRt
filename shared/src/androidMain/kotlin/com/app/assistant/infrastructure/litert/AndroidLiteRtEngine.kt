package com.app.assistant.infrastructure.litert

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.MessageCallback
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

class AndroidLiteRtEngine : LiteRtRuntimePort {

    private val singleThreadDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    override suspend fun initialize(modelPath: String, useGpu: Boolean) = withContext(singleThreadDispatcher) {
        releaseInternal()
        val backend = if (useGpu) Backend.GPU() else Backend.CPU()
        val config = EngineConfig(
            modelPath = modelPath,
            backend = backend,
            maxNumTokens = 2048
        )
        engine = Engine(config).apply { initialize() }
        conversation = engine?.createConversation(
            ConversationConfig(
                samplerConfig = SamplerConfig(topK = 40, topP = 0.9, temperature = 0.7)
            )
        )
    }

    override fun generateStream(prompt: String): Flow<String> = callbackFlow {
        val activeConv = conversation ?: throw IllegalStateException("Motor LiteRT-LM no inicializado")

        activeConv.sendMessageAsync(
            prompt,
            object : MessageCallback {
                override fun onMessage(message: com.google.ai.edge.litertlm.Message) {
                    trySend(message.toString())
                }

                override fun onDone() {
                    close()
                }

                override fun onError(throwable: Throwable) {
                    close(throwable)
                }
            }
        )

        awaitClose {
            activeConv.cancelProcess()
        }
    }.flowOn(singleThreadDispatcher)

    override suspend fun cancelGeneration() = withContext(singleThreadDispatcher) {
        conversation?.cancelProcess()
    }

    override suspend fun release() = withContext(singleThreadDispatcher) {
        releaseInternal()
    }

    private fun releaseInternal() {
        conversation?.close()
        conversation = null
        engine?.close()
        engine = null
    }
}
