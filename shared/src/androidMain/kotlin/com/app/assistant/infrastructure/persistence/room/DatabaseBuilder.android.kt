package com.app.assistant.infrastructure.persistence.room

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

fun getAndroidDatabaseBuilder(context: Context): RoomDatabase.Builder<AssistantDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("assistant_local.db")
    return Room.databaseBuilder<AssistantDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    )
}
