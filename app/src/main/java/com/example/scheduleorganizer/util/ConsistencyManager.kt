package com.example.scheduleorganizer.util

import android.content.Context
import java.time.LocalDate

object ConsistencyManager {
    private const val PREFS_NAME = "consistency_prefs"
    private const val KEY_LAST_DAY = "last_day"
    private const val KEY_CURRENT_STREAK = "current_streak"
    private const val KEY_BEST_STREAK = "best_streak"

    // Called when app is opened or user performs a tracked activity (e.g., marks schedule as followed)
    fun onAppOpened(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        updateForToday(prefs)
    }

    fun markActivity(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        updateForToday(prefs)
    }

    private fun updateForToday(prefs: android.content.SharedPreferences) {
        val today = LocalDate.now().toString()
        val last = prefs.getString(KEY_LAST_DAY, null)
        val currentStreak = prefs.getInt(KEY_CURRENT_STREAK, 0)
        val bestStreak = prefs.getInt(KEY_BEST_STREAK, 0)

        val newStreak = when {
            last == today -> currentStreak
            last == LocalDate.now().minusDays(1).toString() -> currentStreak + 1
            else -> 1
        }

        val updatedBest = maxOf(bestStreak, newStreak)
        prefs.edit()
            .putString(KEY_LAST_DAY, today)
            .putInt(KEY_CURRENT_STREAK, newStreak)
            .putInt(KEY_BEST_STREAK, updatedBest)
            .apply()
    }

    fun getCurrentStreak(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_CURRENT_STREAK, 0)
    }

    fun getBestStreak(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_BEST_STREAK, 0)
    }
}


