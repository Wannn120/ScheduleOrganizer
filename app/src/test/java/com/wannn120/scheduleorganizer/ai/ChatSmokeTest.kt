package com.wannn120.scheduleorganizer.ai

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wannn120.scheduleorganizer.data.AppDatabase
import com.wannn120.scheduleorganizer.data.AppRepository
import com.wannn120.scheduleorganizer.ui.MainViewModel
import com.wannn120.scheduleorganizer.util.ChatHistoryStore
import com.wannn120.scheduleorganizer.util.BackupManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ChatSmokeTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: AppRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = AppRepository(db.appDao())
        backupManager = BackupManager(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun exportImportAndClearChatHistory() = runBlocking {
        // prepare history
        val hist = listOf("user" to "Hi", "assistant" to "Hello")
        ChatHistoryStore.save(context, hist)

        val vm = MainViewModel(repo, backupManager)
        vm.appContext = context

        // export to temp file via blocking helper
        val tmpFile = File.createTempFile("chat_hist", ".json")
        val uri = Uri.fromFile(tmpFile)
        vm.exportChatHistoryBlocking(context, uri)
        val content = tmpFile.readText()
        assertTrue(content.contains("Hi"))

        // clear history
        vm.clearConversationHistory()
        val loadedAfterClear = ChatHistoryStore.load(context)
        assertTrue(loadedAfterClear.isEmpty())

        // import back
        vm.importChatHistoryBlocking(context, uri)
        val loaded2 = ChatHistoryStore.load(context)
        assertEquals(2, loaded2.size)
        assertEquals("Hi", loaded2[0].second)
    }
}
