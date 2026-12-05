package com.smaran.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smaran.app.data.TaskEntity
import com.smaran.app.data.TaskRepository
import com.smaran.app.data.TaskStatus
import com.smaran.app.reminder.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(
    private val repository: TaskRepository,
    private val reminderScheduler: ReminderScheduler? = null,
) : ViewModel() {

    val todoTasks: StateFlow<List<TaskEntity>> = repository.todoTasks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val plannedTasks: StateFlow<List<TaskEntity>> = repository.plannedTasks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val doneTasks: StateFlow<List<TaskEntity>> = repository.doneTasks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun addTask(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.insertTask(
                TaskEntity(
                    text = trimmed,
                    status = TaskStatus.TODO,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun insertTask(task: TaskEntity) {
        viewModelScope.launch {
            val id = repository.insertTask(task)
            if ((task.status == TaskStatus.PLANNED) && (task.plannedAt != null)) {
                reminderScheduler?.schedule(task.copy(id = id))
            }
        }
    }

    fun planTask(task: TaskEntity, plannedAt: Long) {
        viewModelScope.launch {
            val isReschedule = (task.status == TaskStatus.PLANNED) && (task.plannedAt != plannedAt)
            val updated = task.copy(
                status = TaskStatus.PLANNED,
                plannedAt = plannedAt,
                postponeCount = if (isReschedule) task.postponeCount + 1 else task.postponeCount,
            )
            repository.updateTask(updated)
            reminderScheduler?.schedule(updated)
        }
    }

    fun completeTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.updateTask(
                task.copy(
                    status = TaskStatus.DONE,
                    completedAt = System.currentTimeMillis(),
                ),
            )
            reminderScheduler?.cancel(task.id)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            reminderScheduler?.cancel(task.id)
        }
    }

    fun updateTaskText(task: TaskEntity, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateTaskText(task, trimmed)
        }
    }
}

class TaskViewModelFactory(
    private val repository: TaskRepository,
    private val reminderScheduler: ReminderScheduler? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            return TaskViewModel(repository, reminderScheduler) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
