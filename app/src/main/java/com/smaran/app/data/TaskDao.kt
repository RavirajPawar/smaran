package com.smaran.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks WHERE status = 'TODO' ORDER BY createdAt DESC")
    fun getTodoTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' ORDER BY plannedAt ASC")
    fun getPlannedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status = 'DONE' ORDER BY completedAt DESC")
    fun getDoneTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("UPDATE tasks SET text = :newText WHERE id = :id")
    suspend fun updateTaskText(id: Long, newText: String)

    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' AND plannedAt > :now ORDER BY plannedAt ASC")
    suspend fun getFuturePlannedTasks(now: Long = System.currentTimeMillis()): List<TaskEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' ORDER BY plannedAt ASC")
    suspend fun getPlannedTasksList(): List<TaskEntity>

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)
}
