package com.smaran.app.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {

    val todoTasks: Flow<List<TaskEntity>> = taskDao.getTodoTasks()

    val plannedTasks: Flow<List<TaskEntity>> = taskDao.getPlannedTasks()

    val doneTasks: Flow<List<TaskEntity>> = taskDao.getDoneTasks()

    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun insertTask(task: TaskEntity): Long = taskDao.insertTask(task)

    suspend fun updateTask(task: TaskEntity) = taskDao.updateTask(task)

    suspend fun deleteTask(task: TaskEntity) = taskDao.deleteTask(task)

    suspend fun deleteTaskById(id: Long) = taskDao.deleteTaskById(id)
}
