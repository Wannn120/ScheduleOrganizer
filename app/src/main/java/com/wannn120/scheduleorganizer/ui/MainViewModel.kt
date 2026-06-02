package com.wannn120.scheduleorganizer.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wannn120.scheduleorganizer.data.AppRepository
import com.wannn120.scheduleorganizer.data.entity.*
import com.wannn120.scheduleorganizer.util.AlarmScheduler
import com.wannn120.scheduleorganizer.util.BackupManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.wannn120.scheduleorganizer.util.AISettings
import com.wannn120.scheduleorganizer.ai.LocalAIClient
import com.wannn120.scheduleorganizer.ai.OpenAIClient
import com.wannn120.scheduleorganizer.util.ChatHistoryStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.*

class MainViewModel(private val repository: AppRepository, private val backupManager: BackupManager) : ViewModel() {

    // Real-time filtering
    var selectedCourseId = mutableStateOf<Long?>(null)
    
    // Theme Mode: 0: System, 1: Light, 2: Dark
    var themeMode = mutableStateOf(0)

    // Focus Session
    var focusDuration = mutableStateOf(25)
    var focusTimeRemaining = mutableStateOf(25 * 60)
    var isFocusRunning = mutableStateOf(false)
    private var focusJob: Job? = null

    // App context for background tasks
    var appContext: Context? = null
    
    // UI Events for snackbars
    private val _uiEvents = kotlinx.coroutines.flow.MutableSharedFlow<String>()
    val uiEvents = _uiEvents.asSharedFlow()

    // Chat related
    private val _messages = mutableStateListOf<com.wannn120.scheduleorganizer.ui.model.ChatMessage>()
    val messages get() = _messages
    var isChatLoading = mutableStateOf(false)

    fun loadChatHistory(context: Context) {
        viewModelScope.launch {
            try {
                val history = ChatHistoryStore.load(context)
                _messages.clear()
                history.forEach { (user, ai) ->
                    _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage(user, true))
                    _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage(ai, false))
                }
            } catch (_: Exception) {
                // ignore load failures
            }
        }
    }

    fun clearConversationHistory(context: Context) {
        _messages.clear()
        viewModelScope.launch {
            try {
                ChatHistoryStore.clear(context)
            } catch (_: Exception) {
                // ignore
            }
        }
    }

    fun clearConversationHistory() {
        appContext?.let { clearConversationHistory(it) }
    }

    fun sendMessage(context: Context, text: String) {
        val prompt = text.trim()
        if (prompt.isBlank()) return
        _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage(prompt, true))
        // perform AI chat async
        viewModelScope.launch {
            isChatLoading.value = true
            try {
                val provider = AISettings.getProvider(context)
                val response = withContext(Dispatchers.IO) {
                    try {
                        when (provider) {
                            AISettings.Provider.OPENAI -> {
                                val key = AISettings.getApiKey(context)
                                val model = AISettings.getModel(context)
                                if (key.isBlank()) throw IllegalStateException("OpenAI key not set")
                                OpenAIClient(key, model).chat(prompt)
                            }
                            else -> {
                                LocalAIClient().chat(prompt)
                            }
                        }
                    } catch (e: Exception) {
                        // fallback to local client on error
                        try { LocalAIClient().chat(prompt) } catch (_: Exception) { "Maaf, terjadi kesalahan saat memproses permintaan." }
                    }
                }

                _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage(response, false))

                // persist history as (user, ai) pairs
                try {
                    val pairs = _messages.chunked(2).mapNotNull { chunk ->
                        if (chunk.size >= 2) chunk[0].text to chunk[1].text else null
                    }
                    ChatHistoryStore.save(context, pairs)
                } catch (_: Exception) {}

            } catch (e: Exception) {
                _uiEvents.tryEmit("Gagal menghubungkan ke AI: ${e.message}")
                _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage("Maaf, tidak dapat memproses sekarang.", false))
            } finally {
                isChatLoading.value = false
            }
        }
    }

    fun exportChatHistory(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val history = ChatHistoryStore.load(context)
                val json = Gson().toJson(history.map { listOf(it.first, it.second) })
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    OutputStreamWriter(output, Charsets.UTF_8).use { writer ->
                        writer.write(json)
                    }
                }
            } catch (e: Exception) {
                _uiEvents.tryEmit("Gagal ekspor riwayat chat: ${e.message}")
            }
        }
    }

    fun importChatHistory(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val json = context.contentResolver.openInputStream(uri)?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
                } ?: return@launch

                val type = object : TypeToken<List<List<String>>>() {}.type
                val rawList: List<List<String>> = Gson().fromJson(json, type)
                val pairs = rawList.mapNotNull { if (it.size >= 2) it[0] to it[1] else null }
                _messages.clear()
                pairs.forEach { (user, ai) ->
                    _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage(user, true))
                    _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage(ai, false))
                }
                ChatHistoryStore.save(context, pairs)
            } catch (e: Exception) {
                _uiEvents.tryEmit("Gagal impor riwayat chat: ${e.message}")
            }
        }
    }

    suspend fun exportChatHistoryBlocking(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        try {
            val history = ChatHistoryStore.load(context)
            val json = Gson().toJson(history.map { listOf(it.first, it.second) })
            context.contentResolver.openOutputStream(uri)?.use { output ->
                OutputStreamWriter(output, Charsets.UTF_8).use { writer ->
                    writer.write(json)
                }
            }
        } catch (e: Exception) {
            _uiEvents.emit("Gagal ekspor riwayat chat: ${e.message}")
        }
    }

    suspend fun importChatHistoryBlocking(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        try {
            val json = context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            } ?: return@withContext

            val type = object : TypeToken<List<List<String>>>() {}.type
            val rawList: List<List<String>> = Gson().fromJson(json, type)
            val pairs = rawList.mapNotNull { if (it.size >= 2) it[0] to it[1] else null }
            withContext(Dispatchers.Main) {
                _messages.clear()
                pairs.forEach { (user, ai) ->
                    _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage(user, true))
                    _messages.add(com.wannn120.scheduleorganizer.ui.model.ChatMessage(ai, false))
                }
            }
            ChatHistoryStore.save(context, pairs)
        } catch (e: Exception) {
            _uiEvents.emit("Gagal impor riwayat chat: ${e.message}")
        }
    }

    fun setFocusDuration(minutes: Int) {
        focusDuration.value = minutes.coerceIn(1, 120)
        if (!isFocusRunning.value) {
            focusTimeRemaining.value = focusDuration.value * 60
        }
    }

    fun startFocusSession() {
        if (isFocusRunning.value) {
            focusJob?.cancel()
            isFocusRunning.value = false
        } else {
            isFocusRunning.value = true
            focusJob = viewModelScope.launch {
                while (focusTimeRemaining.value > 0) {
                    delay(1000)
                    focusTimeRemaining.value -= 1
                }
                isFocusRunning.value = false
            }
        }
    }

    fun resetFocusSession() {
        focusJob?.cancel()
        isFocusRunning.value = false
        focusTimeRemaining.value = focusDuration.value * 60
    }

    // Data
    val allCourses: StateFlow<List<Course>> = repository.allCourses.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allSchedules: StateFlow<List<Schedule>> = repository.allSchedules.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allTasks: StateFlow<List<Task>> = repository.allTasks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val userProfile: StateFlow<UserProfile?> = repository.userProfile.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    // CRUD
    fun insertCourse(name: String, color: Int) {
        viewModelScope.launch {
            repository.insertCourse(Course(name = name, color = color))
        }
    }

    fun deleteCourse(course: Course) {
        viewModelScope.launch {
            repository.deleteCourse(course)
        }
    }

    suspend fun insertSchedule(title: String, category: String, time: String, days: String): Long {
        return repository.insertSchedule(Schedule(title = title, category = category, time = time, days = days))
    }

    fun updateSchedule(schedule: Schedule) {
        viewModelScope.launch {
            repository.updateSchedule(schedule)
        }
    }

    fun deleteSchedule(schedule: Schedule) {
        viewModelScope.launch {
            repository.deleteSchedule(schedule)
        }
    }

    suspend fun insertTask(title: String, courseId: Long?, dueDate: Long, priority: Int): Long {
        return repository.insertTask(Task(title = title, courseId = courseId, dueDate = dueDate, priority = priority))
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun insertUserProfile(name: String) {
        viewModelScope.launch {
            val current = repository.userProfile.first() ?: UserProfile(name = name)
            repository.insertUserProfile(current.copy(name = name))
        }
    }

    // Consistency/Streak Logic
    fun checkConsistency() {
        viewModelScope.launch {
            val profile = repository.userProfile.first() ?: UserProfile(name = "User")
            val now = Calendar.getInstance()
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val lastLogin = profile.lastLoginDate
            val oneDayMs = 24 * 60 * 60 * 1000L

            if (lastLogin == 0L) {
                repository.insertUserProfile(profile.copy(lastLoginDate = today, consistencyCount = 1, bestStreak = 1))
            } else if (today > lastLogin) {
                if (today <= lastLogin + oneDayMs) {
                    val newCount = profile.consistencyCount + 1
                    val newBest = if (newCount > profile.bestStreak) newCount else profile.bestStreak
                    repository.insertUserProfile(profile.copy(lastLoginDate = today, consistencyCount = newCount, bestStreak = newBest))
                } else {
                    repository.insertUserProfile(profile.copy(lastLoginDate = today, consistencyCount = 1))
                }
            }
        }
    }

    // Backup
    fun exportData(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportData(uri)
        }
    }

    fun importData(uri: Uri) {
        viewModelScope.launch {
            backupManager.importData(uri)
        }
    }

    fun resetData() {
        viewModelScope.launch {
            repository.resetDatabase()
        }
    }
}

class MainViewModelFactory(private val repository: AppRepository, private val backupManager: BackupManager) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository, backupManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
