package com.smaran.app.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.smaran.app.data.TaskEntity
import com.smaran.app.data.TaskStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class FirestoreSyncManager {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private val firestore: FirebaseFirestore by lazy {
        Firebase.firestore.apply {
            try {
                firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(persistentCacheSettings {})
                }
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Firestore settings already configured", e)
            }
        }
    }

    fun currentUid(): String? = auth.currentUser?.uid

    private fun tasksCollection(uid: String) =
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .collection(COLLECTION_TASKS)

    suspend fun upsertTask(task: TaskEntity) {
        val uid = currentUid() ?: return
        try {
            val data = hashMapOf<String, Any?>(
                FIELD_ID to task.id,
                FIELD_TEXT to task.text,
                FIELD_STATUS to task.status.name,
                FIELD_CREATED_AT to task.createdAt,
                FIELD_PLANNED_AT to task.plannedAt,
                FIELD_COMPLETED_AT to task.completedAt,
                FIELD_POSTPONE_COUNT to task.postponeCount,
            )
            tasksCollection(uid)
                .document(task.id.toString())
                .set(data)
                .await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Failed to upsert task ${task.id} to Firestore", e)
        }
    }

    suspend fun deleteTask(taskId: Long) {
        val uid = currentUid() ?: return
        try {
            tasksCollection(uid)
                .document(taskId.toString())
                .delete()
                .await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete task $taskId from Firestore", e)
        }
    }

    suspend fun pullAllTasks(): List<TaskEntity> = fetchRemoteTasksOrNull() ?: emptyList()

    suspend fun fetchRemoteTasksOrNull(uid: String? = currentUid()): List<TaskEntity>? {
        val targetUid = uid ?: return null
        return try {
            val snapshot = tasksCollection(targetUid)
                .get()
                .await()
            snapshot.documents.mapNotNull { docToTaskEntity(it) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch tasks from Firestore", e)
            null
        }
    }

    fun listenToTasks(
        uid: String,
        onRemoteSnapshot: (
            remoteTasks: List<TaskEntity>,
            removedIds: List<Long>,
            isFromCache: Boolean,
            hasPendingWrites: Boolean,
        ) -> Unit,
    ): ListenerRegistration {
        return tasksCollection(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Firestore snapshot listener error", error)
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener

            val isFromCache = snapshot.metadata.isFromCache
            val hasPendingWrites = snapshot.metadata.hasPendingWrites()
            val remoteTasks = snapshot.documents.mapNotNull { docToTaskEntity(it) }
            val removedIds = snapshot.documentChanges
                .filter {
                    it.type == DocumentChange.Type.REMOVED && !it.document.metadata.hasPendingWrites()
                }
                .mapNotNull { change ->
                    change.document.getLong(FIELD_ID) ?: change.document.id.toLongOrNull()
                }

            onRemoteSnapshot(remoteTasks, removedIds, isFromCache, hasPendingWrites)
        }
    }

    private fun docToTaskEntity(doc: DocumentSnapshot): TaskEntity? {
        val id = doc.getLong(FIELD_ID) ?: doc.id.toLongOrNull() ?: return null
        val text = doc.getString(FIELD_TEXT) ?: return null
        val statusName = doc.getString(FIELD_STATUS) ?: TaskStatus.TODO.name
        val status = runCatching { TaskStatus.valueOf(statusName) }.getOrDefault(TaskStatus.TODO)
        val createdAt = doc.getLong(FIELD_CREATED_AT) ?: return null
        val plannedAt = doc.getLong(FIELD_PLANNED_AT)
        val completedAt = doc.getLong(FIELD_COMPLETED_AT)
        val postponeCount = (doc.getLong(FIELD_POSTPONE_COUNT) ?: 0L).toInt().coerceAtLeast(0)

        return TaskEntity(
            id = id,
            text = text,
            status = status,
            createdAt = createdAt,
            plannedAt = plannedAt,
            completedAt = completedAt,
            postponeCount = postponeCount,
        )
    }

    companion object {
        private const val TAG = "FirestoreSyncManager"
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_TASKS = "tasks"
        private const val FIELD_ID = "id"
        private const val FIELD_TEXT = "text"
        private const val FIELD_STATUS = "status"
        private const val FIELD_CREATED_AT = "createdAt"
        private const val FIELD_PLANNED_AT = "plannedAt"
        private const val FIELD_COMPLETED_AT = "completedAt"
        private const val FIELD_POSTPONE_COUNT = "postponeCount"
    }
}
