package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskRecordEntity::class,
        ExecutionLogEntity::class,
        MemoryEntryEntity::class,
        AutomationTemplateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OperatorDatabase : RoomDatabase() {
    abstract fun taskRecordDao(): TaskRecordDao
    abstract fun executionLogDao(): ExecutionLogDao
    abstract fun memoryEntryDao(): MemoryEntryDao
    abstract fun automationTemplateDao(): AutomationTemplateDao

    companion object {
        @Volatile
        private var INSTANCE: OperatorDatabase? = null

        fun getInstance(context: Context): OperatorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OperatorDatabase::class.java,
                    "nova_operator.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
