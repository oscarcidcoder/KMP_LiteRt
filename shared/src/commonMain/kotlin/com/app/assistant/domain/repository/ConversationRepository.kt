package com.app.assistant.domain.repository

import com.app.assistant.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    fun observeMessages(conversationId: String): Flow<List<Message>>
    suspend fun saveMessage(conversationId: String, message: Message)
    suspend fun clearConversation(conversationId: String)
}
