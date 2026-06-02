package com.wannn120.scheduleorganizer.data

import com.wannn120.scheduleorganizer.data.dao.AppDao
import com.wannn120.scheduleorganizer.data.entity.*
import kotlinx.coroutines.flow.Flow

class AppRepository(private val appDao: AppDao) {
    val allCourses: Flow<List<Course>> = appDao.getAllCourses()
    val allSchedules: Flow<List<Schedule>> = appDao.getAllSchedules()
    val allTasks: Flow<List<Task>> = appDao.getAllTasks()
    val userProfile: Flow<UserProfile?> = appDao.getUserProfile()

    suspend fun insertCourse(course: Course) = appDao.insertCourse(course)
    suspend fun deleteCourse(course: Course) = appDao.deleteCourse(course)

    suspend fun insertSchedule(schedule: Schedule): Long = appDao.insertSchedule(schedule)
    suspend fun updateSchedule(schedule: Schedule) = appDao.updateSchedule(schedule)
    suspend fun deleteSchedule(schedule: Schedule) = appDao.deleteSchedule(schedule)

    suspend fun insertTask(task: Task): Long = appDao.insertTask(task)
    suspend fun updateTask(task: Task) = appDao.updateTask(task)
    suspend fun deleteTask(task: Task) = appDao.deleteTask(task)

    suspend fun insertUserProfile(profile: UserProfile) = appDao.insertUserProfile(profile)

    suspend fun resetDatabase() = appDao.resetDatabase()
}
