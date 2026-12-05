package com.smaran.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val taskText = intent.getStringExtra(EXTRA_TASK_TEXT) ?: "You have a scheduled task"
        val plannedAt = intent.getLongExtra(EXTRA_PLANNED_AT, System.currentTimeMillis())

        val serviceIntent = Intent(context, AlarmSoundService::class.java).apply {
            action = AlarmSoundService.ACTION_START_ALARM
            putExtra(AlarmSoundService.EXTRA_TASK_ID, taskId)
            putExtra(AlarmSoundService.EXTRA_TASK_TEXT, taskText)
            putExtra(AlarmSoundService.EXTRA_PLANNED_AT, plannedAt)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TEXT = "extra_task_text"
        const val EXTRA_PLANNED_AT = "extra_planned_at"
    }
}
