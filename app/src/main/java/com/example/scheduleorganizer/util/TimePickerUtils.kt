package com.example.scheduleorganizer.util

import android.app.TimePickerDialog
import android.content.Context
import java.util.*

object TimePickerUtils {
    fun showTimePicker(context: Context, initialTime: String, onTimeSelected: (String) -> Unit) {
        val parts = initialTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        TimePickerDialog(
            context,
            { _, h, m ->
                onTimeSelected(String.format(Locale.getDefault(), "%02d:%02d", h, m))
            },
            hour,
            minute,
            true
        ).show()
    }
}


