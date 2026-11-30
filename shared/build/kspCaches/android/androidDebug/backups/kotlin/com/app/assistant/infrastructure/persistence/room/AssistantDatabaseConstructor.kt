package com.app.assistant.infrastructure.persistence.room

import androidx.room.RoomDatabaseConstructor

public actual object AssistantDatabaseConstructor : RoomDatabaseConstructor<AssistantDatabase> {
  actual override fun initialize(): AssistantDatabase =
      com.app.assistant.infrastructure.persistence.room.AssistantDatabase_Impl()
}
