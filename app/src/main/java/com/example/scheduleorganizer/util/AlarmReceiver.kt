package com.example.scheduleorganizer.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Jadwal"
        val message = intent.getStringExtra("message") ?: "Waktunya aktivitas!"

        val notificationHelper = NotificationHelper(context)
        notificationHelper.showNotification(title, message)

        when (intent.getStringExtra("type")) {
            "schedule" -> {
                val scheduleId = intent.getLongExtra("scheduleId", -1L)
                val dayIndex = intent.getIntExtra("dayIndex", -1)
                val time = intent.getStringExtra("time") ?: return
                val scheduleTitle = intent.getStringExtra("title") ?: title
                val category = intent.getStringExtra("category") ?: ""
                if (scheduleId != -1L && dayIndex != -1) {
                    AlarmScheduler.scheduleNextScheduleReminder(context, scheduleId, dayIndex, time, scheduleTitle, category)
                }
            }
        }
    }
}


