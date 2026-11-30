package com.smaran.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smaran.app.SmaranApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val repository = (appContext as? SmaranApplication)?.repository ?: run {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val scheduler = ReminderScheduler(appContext)
                val futureTasks = repository.getFuturePlannedTasks()
                for (task in futureTasks) {
                    scheduler.schedule(task)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
