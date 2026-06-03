package com.example.scheduleorganizer.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val courseId: Long?,
    val dueDate: Long, // timestamp
    val isCompleted: Boolean = false,
    val priority: Int = 0 // 0: Low, 1: Medium, 2: High
)


