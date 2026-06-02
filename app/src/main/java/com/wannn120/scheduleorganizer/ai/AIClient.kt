package com.wannn120.scheduleorganizer.ai

interface AIClient {
    suspend fun chat(prompt: String): String
}
