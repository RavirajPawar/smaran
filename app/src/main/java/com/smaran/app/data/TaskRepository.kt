package com.smaran.app.data

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.google.firebase.firestore.ListenerRegistration
import com.smaran.app.data.remote.FirestoreSyncManager
import com.smaran.app.reminder.ReminderScheduler
import com.smaran.app.widget.PlannedTasksWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TaskRepository(
    private val taskDao: TaskDao,
    private val firestoreSyncManager: FirestoreSyncManager? = null,
    private val reminderScheduler: ReminderScheduler? = null,
    context: Context? = null,
) {

    private val appContext: Context? = context?.applicationContext
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private var snapshotListener: ListenerRegistration? = null
    private var activeSyncUid: String? = null
    private var reconciledUid: String? = null

    val todoTasks: Flow<List<TaskEntity>> = taskDao.getTodoTasks()

    val plannedTasks: Flow<List<TaskEntity>> = taskDao.getPlannedTasks()

    val doneTasks: Flow<List<TaskEntity>> = taskDao.getDoneTasks()

    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun insertTask(task: TaskEntity): Long {
        val insertedId = taskDao.insertTask(task)
        val savedTask = if (task.id == 0L) task.copy(id = insertedId) else task
        refreshWidget()
        syncScope.launch {
            firestoreSyncManager?.upsertTask(savedTask)
        }
        return insertedId
    }

    suspend fun updateTask(task: TaskEntity) {
        taskDao.updateTask(task)
        refreshWidget()
        syncScope.launch {
            firestoreSyncManager?.upsertTask(task)
        }
    }

    suspend fun updateTaskText(task: TaskEntity, newText: String) {
        taskDao.updateTaskText(task.id, newText)
        val updatedTask = taskDao.getTaskById(task.id) ?: task.copy(text = newText)
        refreshWidget()
        syncScope.launch {
            firestoreSyncManager?.upsertTask(updatedTask)
        }
    }

    suspend fun getFuturePlannedTasks(now: Long = System.currentTimeMillis()): List<TaskEntity> =
        taskDao.getFuturePlannedTasks(now)

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTask(task)
        refreshWidget()
        syncScope.launch {
            firestoreSyncManager?.deleteTask(task.id)
        }
    }

    suspend fun deleteTaskById(id: Long) {
        taskDao.deleteTaskById(id)
        refreshWidget()
        syncScope.launch {
            firestoreSyncManager?.deleteTask(id)
        }
    }

    fun startSyncForUser(uid: String) {
        val manager = firestoreSyncManager ?: return
        syncScope.launch {
            syncMutex.withLock {
                if (activeSyncUid == uid && snapshotListener != null) {
                    return@withLock
                }
                snapshotListener?.remove()
                snapshotListener = null
                activeSyncUid = uid
                reconciledUid = null

                val remoteTasks = manager.fetchRemoteTasksOrNull(uid)
                if (remoteTasks != null) {
                    reconcileLocked(remoteTasks)
                    reconciledUid = uid
                }

                if (activeSyncUid != uid) return@withLock

                snapshotListener = manager.listenToTasks(uid) { remoteSnapshot, removedIds, isFromCache, hasPendingWrites ->
                    syncScope.launch {
                        syncMutex.withLock {
                            if (activeSyncUid != uid) return@withLock
                            if (isFromCache || hasPendingWrites) return@withLock

                            if (reconciledUid != uid) {
                                reconcileLocked(remoteSnapshot)
                                reconciledUid = uid
                            } else {
                                applyRemoteSnapshotLocked(remoteSnapshot, removedIds)
                            }
                        }
                    }
                }
            }
        }
    }

    fun stopSync() {
        snapshotListener?.remove()
        snapshotListener = null
        activeSyncUid = null
        reconciledUid = null
    }

    private suspend fun reconcileLocked(remoteTasks: List<TaskEntity>) {
        val localTasks = taskDao.getAllTasks()
        val remoteById = remoteTasks.associateBy { it.id }
        val localById = localTasks.associateBy { it.id }
        var localModified = false

        // 1. Upload any existing local tasks missing in Firestore
        for (local in localTasks) {
            if (local.id !in remoteById) {
                syncScope.launch {
                    firestoreSyncManager?.upsertTask(local)
                }
            }
        }

        // 2. Merge remote tasks into Room
        for (remote in remoteTasks) {
            val local = localById[remote.id]
            if (local == null) {
                taskDao.insertTask(remote)
                alignReminder(remote)
                localModified = true
            } else if (local != remote) {
                if (shouldMergeRemote(local, remote)) {
                    taskDao.updateTask(remote)
                    alignReminder(remote)
                    localModified = true
                } else {
                    syncScope.launch {
                        firestoreSyncManager?.upsertTask(local)
                    }
                }
            }
        }

        if (localModified) {
            refreshWidget()
        }
    }

    private suspend fun applyRemoteSnapshotLocked(
        remoteTasks: List<TaskEntity>,
        removedIds: List<Long>,
    ) {
        var localModified = false

        for (remote in remoteTasks) {
            val local = taskDao.getTaskById(remote.id)
            if (local == null) {
                taskDao.insertTask(remote)
                alignReminder(remote)
                localModified = true
            } else if (local != remote) {
                taskDao.updateTask(remote)
                alignReminder(remote)
                localModified = true
            }
        }

        for (removedId in removedIds) {
            if (taskDao.getTaskById(removedId) != null) {
                taskDao.deleteTaskById(removedId)
                reminderScheduler?.cancel(removedId)
                localModified = true
            }
        }

        if (localModified) {
            refreshWidget()
        }
    }

    private fun alignReminder(task: TaskEntity) {
        val scheduler = reminderScheduler ?: return
        val plannedAt = task.plannedAt
        if (task.status == TaskStatus.PLANNED && plannedAt != null && plannedAt > System.currentTimeMillis()) {
            scheduler.schedule(task)
        } else {
            scheduler.cancel(task.id)
        }
    }

    private fun shouldMergeRemote(local: TaskEntity, remote: TaskEntity): Boolean {
        if (local == remote) return false
        if (remote.status.ordinal > local.status.ordinal) return true
        if (remote.status == local.status) {
            if (remote.postponeCount > local.postponeCount) return true
            val remoteTimestamp = remote.completedAt ?: remote.plannedAt ?: remote.createdAt
            val localTimestamp = local.completedAt ?: local.plannedAt ?: local.createdAt
            if (remoteTimestamp > localTimestamp) return true
        }
        return false
    }

    private fun refreshWidget() {
        val ctx = appContext ?: return
        syncScope.launch {
            try {
                PlannedTasksWidget().updateAll(ctx)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to refresh PlannedTasksWidget", e)
            }
        }
    }

    companion object {
        private const val TAG = "TaskRepository"
    }
}
