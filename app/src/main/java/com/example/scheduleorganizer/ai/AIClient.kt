package com.example.scheduleorganizer.ai

interface AIClient {
    suspend fun chat(prompt: String): String
}


