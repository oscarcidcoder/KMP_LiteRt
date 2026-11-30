package com.app.assistant.infrastructure.persistence

import com.app.assistant.domain.model.Message
import com.app.assistant.domain.repository.ConversationRepository
import com.app.assistant.domain.repository.InternalTask
import com.app.assistant.domain.repository.InternalTaskRepository
import com.app.assistant.infrastructure.persistence.room.InternalTaskDao
import com.app.assistant.infrastructure.persistence.room.InternalTaskEntity
import com.app.assistant.infrastructure.persistence.room.MessageDao
import com.app.assistant.infrastructure.persistence.room.MessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class RoomConversationRepository(
    private val messageDao: MessageDao
) : ConversationRepository {

    override fun observeMessages(conversationId: String): Flow<List<Message>> {
        return messageDao.observeMessages(conversationId).map { entities ->
            entities.map { entity ->
                Message(
                    id = entity.id,
                    content = entity.content,
                    role = Message.Role.valueOf(entity.role),
                    timestamp = entity.timestamp
                )
            }
        }
    }

    override suspend fun saveMessage(conversationId: String, message: Message) {
        messageDao.insertMessage(
            MessageEntity(
                id = message.id,
                conversationId = conversationId,
                content = message.content,
                role = message.role.name,
                timestamp = message.timestamp
            )
        )
    }

    override suspend fun clearConversation(conversationId: String) {
        messageDao.clearConversation(conversationId)
    }
}

class RoomInternalTaskRepository(
    private val taskDao: InternalTaskDao
) : InternalTaskRepository {

    override suspend fun findTasksByStatus(status: String): List<InternalTask> {
        return taskDao.findByStatus(status).map { entity ->
            InternalTask(
                id = entity.id,
                title = entity.title,
                status = entity.status,
                assignee = entity.assignee
            )
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun createTask(title: String, assignee: String): InternalTask {
        val newTask = InternalTask(
            id = Uuid.random().toString().take(8).uppercase(),
            title = title,
            status = "PENDIENTE",
            assignee = assignee
        )
        taskDao.insertTask(
            InternalTaskEntity(
                id = newTask.id,
                title = newTask.title,
                status = newTask.status,
                assignee = newTask.assignee
            )
        )
        return newTask
    }
}
