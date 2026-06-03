package com.example.scheduleorganizer.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.example.scheduleorganizer.data.AppDatabase

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val database = AppDatabase.getDatabase(context)
                    val dao = database.appDao()
                    val schedules = dao.getAllSchedules().first()
                    val tasks = dao.getAllTasks().first()

                    schedules.filter { it.isActive }.forEach {
                        AlarmScheduler.scheduleScheduleReminders(context, it)
                    }

                    val now = System.currentTimeMillis()
                    tasks.filter { !it.isCompleted && it.dueDate > now }.forEach {
                        AlarmScheduler.scheduleTaskReminder(context, it)
                    }
                } catch (t: Throwable) {
                    t.printStackTrace()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}


