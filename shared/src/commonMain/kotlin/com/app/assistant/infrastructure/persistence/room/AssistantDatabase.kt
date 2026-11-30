package com.app.assistant.infrastructure.persistence.room

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [MessageEntity::class, InternalTaskEntity::class],
    version = 1,
    exportSchema = true
)
@ConstructedBy(AssistantDatabaseConstructor::class)
abstract class AssistantDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun internalTaskDao(): InternalTaskDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AssistantDatabaseConstructor : RoomDatabaseConstructor<AssistantDatabase> {
    override fun initialize(): AssistantDatabase
}

fun buildAssistantDatabase(
    builder: RoomDatabase.Builder<AssistantDatabase>
): AssistantDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
