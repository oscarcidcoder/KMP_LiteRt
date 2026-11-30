package com.app.assistant.application.usecase

import com.app.assistant.domain.model.Message
import com.app.assistant.domain.repository.ConversationRepository
import com.app.assistant.domain.service.AssistantEnginePort
import com.app.assistant.infrastructure.litert.ModelStoragePort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class SendMessageUseCase(
    private val assistantEngine: AssistantEnginePort,
    private val modelStorage: ModelStoragePort,
    private val conversationRepository: ConversationRepository
) {
    @OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
    operator fun invoke(conversationId: String, userText: String): Flow<String> = flow {
        require(modelStorage.isModelReady()) { "El modelo Gemma 4B no está descargado." }

        val userMessage = Message(
            id = Uuid.random().toString(),
            content = userText,
            role = Message.Role.USER,
            timestamp = Clock.System.now().toEpochMilliseconds()
        )
        conversationRepository.saveMessage(conversationId, userMessage)

        val responseBuffer = StringBuilder()
        assistantEngine.askStream(conversationId, userText).collect { token ->
            responseBuffer.append(token)
            emit(token)
        }

        val assistantMessage = Message(
            id = Uuid.random().toString(),
            content = responseBuffer.toString(),
            role = Message.Role.ASSISTANT,
            timestamp = Clock.System.now().toEpochMilliseconds()
        )
        conversationRepository.saveMessage(conversationId, assistantMessage)
    }
}
