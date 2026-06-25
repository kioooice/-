package com.openclaw.brain.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [BoxEntity::class, ItemEntity::class], version = 1, exportSchema = false)
abstract class BrainDatabase : RoomDatabase() {
    abstract fun dao(): BrainDao

    companion object {
        @Volatile private var instance: BrainDatabase? = null

        fun get(context: Context): BrainDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrainDatabase::class.java,
                    "brain-android.db",
                ).build().also { instance = it }
            }
        }
    }
}
