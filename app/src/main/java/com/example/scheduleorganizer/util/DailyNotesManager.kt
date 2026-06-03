package com.example.scheduleorganizer.util

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DailyNotesManager {
    private const val PREFS_NAME = "daily_notes_prefs"
    private const val KEY_NOTE = "daily_note"
    private const val KEY_UPDATED = "daily_note_updated"

    fun getDailyNote(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_NOTE, "") ?: ""
    }

    fun saveDailyNote(context: Context, note: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NOTE, note)
            .putLong(KEY_UPDATED, System.currentTimeMillis())
            .apply()
    }

    fun getLastSavedDate(context: Context): String {
        val timestamp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_UPDATED, 0L)
        if (timestamp <= 0L) return "Belum pernah disimpan"
        val formatter = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id"))
        return "Terakhir disimpan: ${formatter.format(Date(timestamp))}"
    }
}


