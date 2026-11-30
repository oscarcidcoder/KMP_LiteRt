package com.app.assistant.domain.repository

data class InternalTask(
    val id: String,
    val title: String,
    val status: String,
    val assignee: String
)

interface InternalTaskRepository {
    suspend fun findTasksByStatus(status: String): List<InternalTask>
    suspend fun createTask(title: String, assignee: String): InternalTask
}
