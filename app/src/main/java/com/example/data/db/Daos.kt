package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskRecordDao {
    @Query("SELECT * FROM task_records ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<TaskRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskRecordEntity): Long

    @Update
    suspend fun update(task: TaskRecordEntity)

    @Query("DELETE FROM task_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM task_records")
    suspend fun clearAll()
}

@Dao
interface ExecutionLogDao {
    @Query("SELECT * FROM execution_logs ORDER BY timestamp DESC LIMIT 120")
    fun observeRecent(): Flow<List<ExecutionLogEntity>>

    @Query("SELECT * FROM execution_logs WHERE taskId = :taskId ORDER BY timestamp ASC")
    fun observeForTask(taskId: Long): Flow<List<ExecutionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ExecutionLogEntity): Long

    @Query("DELETE FROM execution_logs")
    suspend fun clearAll()
}

@Dao
interface MemoryEntryDao {
    @Query("SELECT * FROM memory_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MemoryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MemoryEntryEntity): Long

    @Delete
    suspend fun delete(entry: MemoryEntryEntity)
}

@Dao
interface AutomationTemplateDao {
    @Query("SELECT * FROM automation_templates ORDER BY isBuiltIn DESC, code ASC")
    fun observeAll(): Flow<List<AutomationTemplateEntity>>

    @Query("SELECT COUNT(*) FROM automation_templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: AutomationTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<AutomationTemplateEntity>)

    @Delete
    suspend fun delete(template: AutomationTemplateEntity)
}
