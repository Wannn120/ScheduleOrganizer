package com.wannn120.scheduleorganizer.util

import android.content.Context
import android.net.Uri
import com.wannn120.scheduleorganizer.data.AppDatabase
import com.wannn120.scheduleorganizer.data.entity.*
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.io.OutputStreamWriter

data class BackupData(
    val courses: List<Course>,
    val schedules: List<Schedule>,
    val tasks: List<Task>,
    val userProfile: UserProfile?
)

class BackupManager(private val context: Context) {
    private val gson = Gson()
    private val database = AppDatabase.getDatabase(context)
    private val dao = database.appDao()

    suspend fun exportData(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val courses = dao.getAllCourses().first()
            val schedules = dao.getAllSchedules().first()
            val tasks = dao.getAllTasks().first()
            val profile = dao.getUserProfile().first()

            val backupData = BackupData(courses, schedules, tasks, profile)
            val json = gson.toJson(backupData)

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    writer.write(json)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun importData(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                InputStreamReader(inputStream).use { reader ->
                    val backupData = gson.fromJson(reader, BackupData::class.java)
                    
                    dao.resetDatabase()
                    
                    backupData.courses.forEach { dao.insertCourse(it) }
                    backupData.schedules.forEach { dao.insertSchedule(it) }
                    backupData.tasks.forEach { dao.insertTask(it) }
                    backupData.userProfile?.let { dao.insertUserProfile(it) }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
