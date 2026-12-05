package com.smaran.app.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.smaran.app.R
import com.smaran.app.SmaranApplication
import com.smaran.app.data.TaskEntity
import com.smaran.app.data.TaskStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class AlarmSoundService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var activeVibrator: Vibrator? = null
    private var currentTaskId: Long = -1L
    private var currentTaskText: String = DEFAULT_TASK_TEXT
    private var currentPlannedAt: Long = -1L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISMISS -> {
                stopAlarmAndService()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, currentTaskId)
                val taskText = intent.getStringExtra(EXTRA_TASK_TEXT) ?: currentTaskText
                (application as? SmaranApplication)?.let { app ->
                    snoozeTask(app, taskId, taskText)
                }
                stopAlarmAndService()
                return START_NOT_STICKY
            }
            else -> {
                currentTaskId = intent?.getLongExtra(EXTRA_TASK_ID, -1L) ?: -1L
                currentTaskText = intent?.getStringExtra(EXTRA_TASK_TEXT) ?: DEFAULT_TASK_TEXT
                currentPlannedAt = intent?.getLongExtra(EXTRA_PLANNED_AT, System.currentTimeMillis())
                    ?: System.currentTimeMillis()

                createAlarmNotificationChannel()
                val notification = buildAlarmNotification(
                    taskId = currentTaskId,
                    taskText = currentTaskText,
                    plannedAt = currentPlannedAt,
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                startAlarmSound()
                startVibration()
                return START_NOT_STICKY
            }
        }
    }

    private fun createAlarmNotificationChannel() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Smaran Alarms",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Full-screen ringing alarms for scheduled tasks"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildAlarmNotification(
        taskId: Long,
        taskText: String,
        plannedAt: Long,
    ): Notification {
        val fullScreenIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TEXT, taskText)
            putExtra(EXTRA_PLANNED_AT, plannedAt)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            taskId.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(this, AlarmSoundService::class.java).apply {
            action = ACTION_DISMISS
        }
        val dismissPendingIntent = PendingIntent.getService(
            this,
            REQUEST_CODE_DISMISS,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(this, AlarmSoundService::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TEXT, taskText)
        }
        val snoozePendingIntent = PendingIntent.getService(
            this,
            REQUEST_CODE_SNOOZE,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Smaran Alarm")
            .setContentText(taskText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(taskText))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, "Dismiss", dismissPendingIntent)
            .addAction(0, "Snooze 10m", snoozePendingIntent)
            .build()
    }

    private fun startAlarmSound() {
        stopAlarmSound()
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val notificationUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val candidateUris = listOfNotNull(alarmUri, notificationUri).distinct()

        for (uri in candidateUris) {
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                player.setDataSource(applicationContext, uri)
                player.isLooping = true
                player.prepare()
                player.start()
                mediaPlayer = player
                return
            } catch (e: Exception) {
                Log.w(TAG, "Unable to play alarm audio from $uri", e)
                runCatching { player.release() }
            }
        }
    }

    private fun stopAlarmSound() {
        val player = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            if (player.isPlaying) {
                player.stop()
            }
        }
        runCatching { player.release() }
    }

    private fun startVibration() {
        stopVibration()
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            activeVibrator = vibrator
            val pattern = longArrayOf(0L, 600L, 400L, 600L, 1000L)
            val effect = VibrationEffect.createWaveform(pattern, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to start alarm vibration", e)
        }
    }

    private fun stopVibration() {
        runCatching { activeVibrator?.cancel() }
        activeVibrator = null
    }

    private fun stopAlarmAndService() {
        stopAlarmSound()
        stopVibration()
        _dismissEvents.tryEmit(Unit)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAlarmSound()
        stopVibration()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmSoundService"
        const val CHANNEL_ID = "smaran_alarms"
        const val NOTIFICATION_ID = 7001
        const val ACTION_START_ALARM = "com.smaran.app.action.START_ALARM"
        const val ACTION_DISMISS = "com.smaran.app.action.DISMISS_ALARM"
        const val ACTION_SNOOZE = "com.smaran.app.action.SNOOZE_ALARM"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TEXT = "extra_task_text"
        const val EXTRA_PLANNED_AT = "extra_planned_at"
        const val SNOOZE_DURATION_MILLIS = 10 * 60 * 1000L
        private const val REQUEST_CODE_DISMISS = 7002
        private const val REQUEST_CODE_SNOOZE = 7003
        private const val DEFAULT_TASK_TEXT = "Scheduled task"

        private val _dismissEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val dismissEvents: SharedFlow<Unit> = _dismissEvents.asSharedFlow()

        fun snoozeTask(application: SmaranApplication, taskId: Long, taskText: String) {
            if (taskId == -1L) return
            val snoozeAt = System.currentTimeMillis() + SNOOZE_DURATION_MILLIS
            application.applicationScope.launch {
                val existing = application.repository.getTaskById(taskId)
                val base = existing ?: TaskEntity(
                    id = taskId,
                    text = taskText,
                    status = TaskStatus.PLANNED,
                    createdAt = System.currentTimeMillis(),
                )
                val updated = base.copy(
                    status = TaskStatus.PLANNED,
                    plannedAt = snoozeAt,
                    postponeCount = base.postponeCount + 1,
                )
                if (existing != null) {
                    application.repository.updateTask(updated)
                } else {
                    application.repository.insertTask(updated)
                }
                application.reminderScheduler.schedule(updated)
            }
        }

        fun markTaskDone(application: SmaranApplication, taskId: Long) {
            if (taskId == -1L) return
            application.applicationScope.launch {
                val existing = application.repository.getTaskById(taskId)
                if (existing != null) {
                    application.repository.updateTask(
                        existing.copy(
                            status = TaskStatus.DONE,
                            completedAt = System.currentTimeMillis(),
                        ),
                    )
                }
                application.reminderScheduler.cancel(taskId)
            }
        }
    }
}
