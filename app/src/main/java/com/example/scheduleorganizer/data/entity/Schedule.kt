package com.example.scheduleorganizer.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "schedules")
data class Schedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // e.g., "Kuliah", "Personal", "Belajar", "Olahraga", "Istirahat"
    val time: String, // HH:mm
    val days: String, // Comma separated day indices (1=Senin, ..., 7=Minggu)
    val isActive: Boolean = true
)


