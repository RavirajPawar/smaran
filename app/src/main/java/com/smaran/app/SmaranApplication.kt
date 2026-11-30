package com.smaran.app

import android.app.Application
import com.smaran.app.data.AppDatabase
import com.smaran.app.data.TaskRepository
import com.smaran.app.reminder.ReminderScheduler

class SmaranApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val repository: TaskRepository by lazy { TaskRepository(database.taskDao()) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(this) }
}
