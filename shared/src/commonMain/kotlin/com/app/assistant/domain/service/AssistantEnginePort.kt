package com.app.assistant.domain.service

import kotlinx.coroutines.flow.Flow

interface AssistantEnginePort {
    fun askStream(conversationId: String, prompt: String): Flow<String>
    suspend fun resetSession(conversationId: String)
}
