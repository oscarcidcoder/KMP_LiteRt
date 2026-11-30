package com.app.assistant.application.usecase

import com.app.assistant.domain.model.Message
import com.app.assistant.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow

class ObserveConversationUseCase(
    private val conversationRepository: ConversationRepository
) {
    operator fun invoke(conversationId: String): Flow<List<Message>> {
        return conversationRepository.observeMessages(conversationId)
    }
}
