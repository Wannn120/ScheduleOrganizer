package com.example.scheduleorganizer.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val title: String = "Tempo User",
    val consistencyCount: Int = 0,
    val bestStreak: Int = 0,
    val lastLoginDate: Long = 0
)


