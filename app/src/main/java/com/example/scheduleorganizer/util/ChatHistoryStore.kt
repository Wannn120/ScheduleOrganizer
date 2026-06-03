package com.example.scheduleorganizer.util

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.edit
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.emptyPreferences

private val Context.chatDataStore by preferencesDataStore(name = "ai_chat_prefs")

object ChatHistoryStore {
    private val KEY_HISTORY = stringPreferencesKey("chat_history")
    private val gson = Gson()

    suspend fun load(context: Context): List<Pair<String, String>> {
        val prefs = context.chatDataStore.data.first()
        val json = prefs[KEY_HISTORY] ?: return emptyList()
        return try {
            val type = object : TypeToken<List<List<String>>>() {}.type
            val list = gson.fromJson<List<List<String>>>(json, type) ?: return emptyList()
            list.mapNotNull { if (it.size >= 2) it[0] to it[1] else null }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun save(context: Context, history: List<Pair<String, String>>) {
        val list = history.map { listOf(it.first, it.second) }
        val json = gson.toJson(list)
        context.chatDataStore.edit { prefs -> prefs[KEY_HISTORY] = json }
    }

    suspend fun clear(context: Context) {
        context.chatDataStore.edit { prefs -> prefs.remove(KEY_HISTORY) }
    }
}


