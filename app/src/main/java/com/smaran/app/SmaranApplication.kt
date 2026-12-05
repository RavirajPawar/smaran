package com.smaran.app

import android.app.Application
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.smaran.app.data.AppDatabase
import com.smaran.app.data.TaskRepository
import com.smaran.app.data.remote.FirestoreSyncManager
import com.smaran.app.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SmaranApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val firestoreSyncManager: FirestoreSyncManager by lazy { FirestoreSyncManager() }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(this) }
    val repository: TaskRepository by lazy {
        TaskRepository(
            taskDao = database.taskDao(),
            firestoreSyncManager = firestoreSyncManager,
            reminderScheduler = reminderScheduler,
            context = this,
        )
    }

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val _currentUser = MutableStateFlow<FirebaseUser?>(null)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _currentUser.value = user
        if (user != null) {
            repository.startSyncForUser(user.uid)
        } else {
            repository.stopSync()
        }
    }

    override fun onCreate() {
        super.onCreate()
        _currentUser.value = auth.currentUser
        auth.addAuthStateListener(authStateListener)

        applicationScope.launch {
            val futureTasks = repository.getFuturePlannedTasks()
            for (task in futureTasks) {
                reminderScheduler.schedule(task)
            }
        }
    }
}
