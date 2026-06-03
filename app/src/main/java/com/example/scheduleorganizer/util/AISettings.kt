package com.example.scheduleorganizer.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object AISettings {
    private const val PREFS = "ai_settings"
    private const val KEY_PROVIDER = "provider"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"

    enum class Provider { LOCAL, OPENAI }

    private fun prefs(context: Context): SharedPreferences {
        val legacy = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val encrypted = EncryptedSharedPreferences.create(
                context,
                PREFS,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            // Migrate any existing plain prefs into the encrypted store if not already present
            try {
                // API key
                val legacyApi = legacy.getString(KEY_API_KEY, null)
                val encApi = encrypted.getString(KEY_API_KEY, null)
                if (!legacyApi.isNullOrBlank() && encApi.isNullOrBlank()) {
                    encrypted.edit().putString(KEY_API_KEY, legacyApi).apply()
                    legacy.edit().remove(KEY_API_KEY).apply()
                }

                // Provider
                val legacyProv = legacy.getString(KEY_PROVIDER, null)
                val encProv = encrypted.getString(KEY_PROVIDER, null)
                if (!legacyProv.isNullOrBlank() && encProv.isNullOrBlank()) {
                    encrypted.edit().putString(KEY_PROVIDER, legacyProv).apply()
                    legacy.edit().remove(KEY_PROVIDER).apply()
                }

                // Model
                val legacyModel = legacy.getString(KEY_MODEL, null)
                val encModel = encrypted.getString(KEY_MODEL, null)
                if (!legacyModel.isNullOrBlank() && encModel.isNullOrBlank()) {
                    encrypted.edit().putString(KEY_MODEL, legacyModel).apply()
                    legacy.edit().remove(KEY_MODEL).apply()
                }
            } catch (e: Exception) {
                // Ignore migration failures and continue with encrypted prefs
            }

            encrypted
        } catch (e: Exception) {
            // If EncryptedSharedPreferences isn't available for any reason, fall back to normal prefs
            legacy
        }
    }

    fun getProvider(context: Context): Provider {
        val p = prefs(context).getString(KEY_PROVIDER, Provider.LOCAL.name)
        return try { Provider.valueOf(p ?: Provider.LOCAL.name) } catch (e: Exception) { Provider.LOCAL }
    }

    fun setProvider(context: Context, provider: Provider) {
        prefs(context).edit().putString(KEY_PROVIDER, provider.name).apply()
    }

    fun getApiKey(context: Context): String {
        return prefs(context).getString(KEY_API_KEY, "") ?: ""
    }

    fun setApiKey(context: Context, apiKey: String) {
        prefs(context).edit().putString(KEY_API_KEY, apiKey.trim()).apply()
    }

    fun getModel(context: Context): String {
        return prefs(context).getString(KEY_MODEL, "gpt-3.5-turbo") ?: "gpt-3.5-turbo"
    }

    fun setModel(context: Context, model: String) {
        prefs(context).edit().putString(KEY_MODEL, model).apply()
    }
}


