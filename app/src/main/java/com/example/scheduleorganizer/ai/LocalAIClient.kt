package com.example.scheduleorganizer.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local fallback AI client using simple heuristics — fast, offline, and privacy-friendly.
 */
class LocalAIClient : AIClient {
    private val assistant = com.example.scheduleorganizer.ui.screen.ChatAssistant

    override suspend fun chat(prompt: String): String = withContext(Dispatchers.Default) {
        assistant.getResponse(prompt)
    }
}


