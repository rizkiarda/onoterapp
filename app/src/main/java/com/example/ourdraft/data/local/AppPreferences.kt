package com.example.ourdraft.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Penyimpanan preferensi ringan (tema gelap/terang, grup kustom, dan OAuth Client ID opsional).
 */
class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("onoter_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _isDarkTheme = MutableStateFlow(prefs.getBoolean(KEY_DARK_THEME, false))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _customGroups = MutableStateFlow(loadGroups())
    val customGroups: StateFlow<List<String>> = _customGroups.asStateFlow()

    fun toggleDarkTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        prefs.edit().putBoolean(KEY_DARK_THEME, next).apply()
    }

    fun addCustomGroup(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val current = _customGroups.value
        if (!current.contains(trimmed)) {
            val updated = current + trimmed
            _customGroups.value = updated
            prefs.edit().putString(KEY_GROUPS, json.encodeToString(updated)).apply()
        }
    }

    fun getGoogleToken(): String = prefs.getString(KEY_GOOGLE_TOKEN, "") ?: ""

    fun saveGoogleToken(token: String) {
        prefs.edit().putString(KEY_GOOGLE_TOKEN, token.trim()).apply()
    }

    private fun loadGroups(): List<String> {
        val raw = prefs.getString(KEY_GROUPS, null) ?: return DEFAULT_GROUPS
        return runCatching {
            val parsed = json.decodeFromString<List<String>>(raw)
            if (parsed.isEmpty()) DEFAULT_GROUPS else parsed
        }.getOrDefault(DEFAULT_GROUPS)
    }

    companion object {
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_GROUPS = "custom_groups"
        private const val KEY_GOOGLE_TOKEN = "google_access_token"
        val DEFAULT_GROUPS = listOf("Semua Catatan", "Kuliah", "Kerja", "Pribadi")
    }
}
