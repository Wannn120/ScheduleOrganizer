package com.example.scheduleorganizer.util

import android.content.Context
import android.content.SharedPreferences
import android.media.RingtoneManager
import android.net.Uri

object AlarmPreferences {
    private const val PREFS_NAME = "alarm_preferences"
    private const val KEY_ALARM_SOUND_URI = "alarm_sound_uri"
    private const val KEY_EARLY_REMINDER_MINUTES = "early_reminder_minutes"

    fun getAlarmSoundUri(context: Context): Uri {
        val uriString = getPreferences(context).getString(KEY_ALARM_SOUND_URI, null)
        return if (!uriString.isNullOrEmpty()) {
            Uri.parse(uriString)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        }
    }

    fun setAlarmSoundUri(context: Context, uri: Uri?) {
        getPreferences(context).edit().putString(KEY_ALARM_SOUND_URI, uri?.toString()).apply()
    }

    fun getEarlyReminderMinutes(context: Context): Int {
        return getPreferences(context).getInt(KEY_EARLY_REMINDER_MINUTES, 5)
    }

    fun setEarlyReminderMinutes(context: Context, minutes: Int) {
        getPreferences(context).edit().putInt(KEY_EARLY_REMINDER_MINUTES, minutes).apply()
    }

    fun getAlarmSoundTitle(context: Context): String {
        val uri = getAlarmSoundUri(context)
        return try {
            val ringtone = RingtoneManager.getRingtone(context, uri)
            ringtone?.getTitle(context) ?: "Default Alarm"
        } catch (e: Exception) {
            "Default Alarm"
        }
    }

    private fun getPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
}


