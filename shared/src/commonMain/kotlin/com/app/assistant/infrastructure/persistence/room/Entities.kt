package com.app.assistant.infrastructure.persistence.room

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [Index(value = ["conversationId", "timestamp"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val content: String,
    val role: String,
    val timestamp: Long
)

@Entity(tableName = "internal_tasks")
data class InternalTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val status: String,
    val assignee: String
)
