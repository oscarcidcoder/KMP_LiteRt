package com.app.assistant.domain.model

data class Message(
    val id: String,
    val content: String,
    val role: Role,
    val timestamp: Long
) {
    enum class Role { USER, ASSISTANT, SYSTEM }
}
