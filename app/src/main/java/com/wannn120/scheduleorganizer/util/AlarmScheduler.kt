package com.wannn120.scheduleorganizer.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.wannn120.scheduleorganizer.data.entity.Schedule
import com.wannn120.scheduleorganizer.data.entity.Task
import java.util.*

object AlarmScheduler {
    // Request Code Constants
    private const val RC_SCHEDULE_PREFIX = 1000

    /** Wraps setExactAndAllowWhileIdle; silently skips if SCHEDULE_EXACT_ALARM is not granted. */
    private fun trySetExactAlarm(alarmManager: AlarmManager, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } catch (e: SecurityException) {
            // SCHEDULE_EXACT_ALARM permission not granted — alarm skipped gracefully
        }
    }
    private const val RC_TASK_PREFIX = 20000
    private const val OFFSET_EARLY = 0
    private const val OFFSET_EXACT = 10000

    private val dayMapping = mapOf(
        1 to Calendar.MONDAY,
        2 to Calendar.TUESDAY,
        3 to Calendar.WEDNESDAY,
        4 to Calendar.THURSDAY,
        5 to Calendar.FRIDAY,
        6 to Calendar.SATURDAY,
        7 to Calendar.SUNDAY
    )

    fun scheduleScheduleReminders(context: Context, schedule: Schedule) {
        val earlyMinutes = AlarmPreferences.getEarlyReminderMinutes(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val timeParts = schedule.time.split(":")
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()

        val baseCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val activeDays = schedule.days.split(",").mapNotNull { it.toIntOrNull() }
        
        activeDays.forEach { day ->
            val exactTime = Calendar.getInstance().apply {
                timeInMillis = baseCalendar.timeInMillis
                set(Calendar.DAY_OF_WEEK, dayMapping[day] ?: Calendar.MONDAY)
                if (before(Calendar.getInstance())) {
                    add(Calendar.WEEK_OF_YEAR, 1)
                }
            }

            // 1. Schedule Exact Alarm
            val exactIntent = createScheduleIntent(context, schedule, day, false, 0)
            val exactPendingIntent = PendingIntent.getBroadcast(
                context,
                getScheduleRequestCode(schedule.id, day, false),
                exactIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            trySetExactAlarm(alarmManager, exactTime.timeInMillis, exactPendingIntent)

            // 2. Schedule Early Alarm (if applicable)
            if (earlyMinutes > 0) {
                val earlyTime = (exactTime.clone() as Calendar).apply {
                    add(Calendar.MINUTE, -earlyMinutes)
                }
                
                // Only schedule if early time is still in the future relative to NOW
                if (earlyTime.after(Calendar.getInstance())) {
                    val earlyIntent = createScheduleIntent(context, schedule, day, true, earlyMinutes)
                    val earlyPendingIntent = PendingIntent.getBroadcast(
                        context,
                        getScheduleRequestCode(schedule.id, day, true),
                        earlyIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    trySetExactAlarm(alarmManager, earlyTime.timeInMillis, earlyPendingIntent)
                }
            }
        }
    }

    private fun createScheduleIntent(context: Context, schedule: Schedule, day: Int, isEarly: Boolean, earlyMinutes: Int): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            putExtra("type", "schedule")
            putExtra("scheduleId", schedule.id)
            putExtra("dayIndex", day)
            putExtra("time", schedule.time)
            putExtra("title", "Jadwal: ${schedule.title}")
            putExtra("category", schedule.category)
            val msg = if (isEarly) "$earlyMinutes menit lagi: ${schedule.category}!" else "Waktunya ${schedule.category}!"
            putExtra("message", msg)
        }
    }

    private fun getScheduleRequestCode(scheduleId: Long, day: Int, isEarly: Boolean): Int {
        val base = RC_SCHEDULE_PREFIX + (scheduleId.toInt() * 10) + day
        return if (isEarly) base + OFFSET_EARLY else base + OFFSET_EXACT
    }

    fun cancelScheduleReminders(context: Context, scheduleId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (day in 1..7) {
            // Cancel both exact and early
            val intents = listOf(
                PendingIntent.getBroadcast(context, getScheduleRequestCode(scheduleId, day, false), Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                PendingIntent.getBroadcast(context, getScheduleRequestCode(scheduleId, day, true), Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            intents.forEach { alarmManager.cancel(it) }
        }
    }

    fun scheduleTaskReminder(context: Context, task: Task) {
        val earlyMinutes = AlarmPreferences.getEarlyReminderMinutes(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // 1. Exact Alarm
        if (task.dueDate > System.currentTimeMillis()) {
            val exactIntent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("title", "Tugas: ${task.title}")
                putExtra("message", "Batas waktu tugas hari ini!")
            }
            val exactPendingIntent = PendingIntent.getBroadcast(
                context,
                task.id.toInt() + RC_TASK_PREFIX + OFFSET_EXACT,
                exactIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            trySetExactAlarm(alarmManager, task.dueDate, exactPendingIntent)
        }

        // 2. Early Alarm
        if (earlyMinutes > 0) {
            val earlyTime = task.dueDate - (earlyMinutes * 60 * 1000)
            if (earlyTime > System.currentTimeMillis()) {
                val earlyIntent = Intent(context, AlarmReceiver::class.java).apply {
                    putExtra("title", "Tugas: ${task.title}")
                    putExtra("message", "$earlyMinutes menit lagi: Batas waktu tugas!")
                }
                val earlyPendingIntent = PendingIntent.getBroadcast(
                    context,
                    task.id.toInt() + RC_TASK_PREFIX + OFFSET_EARLY,
                    earlyIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                trySetExactAlarm(alarmManager, earlyTime, earlyPendingIntent)
            }
        }
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactPendingIntent = PendingIntent.getBroadcast(context, taskId.toInt() + RC_TASK_PREFIX + OFFSET_EXACT, Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val earlyPendingIntent = PendingIntent.getBroadcast(context, taskId.toInt() + RC_TASK_PREFIX + OFFSET_EARLY, Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(exactPendingIntent)
        alarmManager.cancel(earlyPendingIntent)
    }

    fun scheduleNextScheduleReminder(context: Context, scheduleId: Long, dayIndex: Int, time: String, title: String, category: String) {
        // When one alarm triggers, we re-schedule the NEXT occurrence (next week).
        // Since we have two alarms (early and exact), they will both handle their own rescheduling logic
        // for the same day next week.
        
        val earlyMinutes = AlarmPreferences.getEarlyReminderMinutes(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val timeParts = time.split(":")
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()

        val nextExact = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, dayMapping[dayIndex] ?: Calendar.MONDAY)
            add(Calendar.WEEK_OF_YEAR, 1)
            
            // Just in case, ensure it's in the future
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }

        // Schedule next exact
        val exactIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("type", "schedule")
            putExtra("scheduleId", scheduleId)
            putExtra("dayIndex", dayIndex)
            putExtra("time", time)
            putExtra("title", "Jadwal: $title")
            putExtra("category", category)
            putExtra("message", "Waktunya $category!")
        }
        val exactPendingIntent = PendingIntent.getBroadcast(
            context,
            getScheduleRequestCode(scheduleId, dayIndex, false),
            exactIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        trySetExactAlarm(alarmManager, nextExact.timeInMillis, exactPendingIntent)

        // Schedule next early
        if (earlyMinutes > 0) {
            val nextEarly = (nextExact.clone() as Calendar).apply {
                add(Calendar.MINUTE, -earlyMinutes)
            }
            val earlyIntent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("type", "schedule")
                putExtra("scheduleId", scheduleId)
                putExtra("dayIndex", dayIndex)
                putExtra("time", time)
                putExtra("title", "Jadwal: $title")
                putExtra("category", category)
                putExtra("message", "$earlyMinutes menit lagi: $category!")
            }
            val earlyPendingIntent = PendingIntent.getBroadcast(
                context,
                getScheduleRequestCode(scheduleId, dayIndex, true),
                earlyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            trySetExactAlarm(alarmManager, nextEarly.timeInMillis, earlyPendingIntent)
        }
    }
}
