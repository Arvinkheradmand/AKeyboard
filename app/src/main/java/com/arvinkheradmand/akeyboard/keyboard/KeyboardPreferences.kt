package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context

internal object KeyboardPreferences {
    private const val FILE_NAME = "akeyboard_preferences"
    private const val KEY_LANGUAGE = "keyboard_language"
    private const val KEY_ACTIVE_LANGUAGES = "keyboard_active_languages"
    private const val KEY_HAPTICS = "keyboard_haptics"
    private const val KEY_RECENT_EMOJI = "recent_emoji"
    private const val KEY_APP_LANGUAGE = "app_language"
    private val defaultLanguages = listOf("en", "fa", "ar")

    private fun preferences(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun language(context: Context): String {
        val saved = preferences(context).getString(KEY_LANGUAGE, "en") ?: "en"
        return KeyboardLanguageCatalog.find(saved)?.id ?: "en"
    }

    fun activeLanguages(context: Context): List<String> {
        val stored = preferences(context).getString(KEY_ACTIVE_LANGUAGES, null)
        val candidates = stored?.split('|') ?: defaultLanguages
        val valid = candidates.filter { KeyboardLanguageCatalog.find(it) != null }.distinct()
        return valid.ifEmpty { defaultLanguages }
    }

    fun setActiveLanguages(context: Context, languages: List<String>) {
        val valid = languages.filter { KeyboardLanguageCatalog.find(it) != null }.distinct()
        require(valid.isNotEmpty()) { "At least one keyboard language must remain active." }
        val current = language(context)
        val selected = if (current in valid) current else valid.first()
        preferences(context).edit()
            .putString(KEY_ACTIVE_LANGUAGES, valid.joinToString("|"))
            .putString(KEY_LANGUAGE, selected)
            .apply()
    }

    fun setLanguage(context: Context, language: String) {
        require(KeyboardLanguageCatalog.find(language) != null) { "Unknown keyboard language profile: $language" }
        val active = activeLanguages(context)
        val updated = if (language in active) active else active + language
        preferences(context).edit()
            .putString(KEY_ACTIVE_LANGUAGES, updated.joinToString("|"))
            .putString(KEY_LANGUAGE, language)
            .apply()
    }

    fun nextLanguage(context: Context): String {
        val active = activeLanguages(context)
        val current = language(context)
        val next = active[(active.indexOf(current).coerceAtLeast(0) + 1) % active.size]
        preferences(context).edit().putString(KEY_LANGUAGE, next).apply()
        return next
    }

    fun appLanguage(context: Context): String =
        preferences(context).getString(KEY_APP_LANGUAGE, "system") ?: "system"

    fun setAppLanguage(context: Context, language: String) {
        require(language in setOf("system", "en", "fa", "ar"))
        preferences(context).edit().putString(KEY_APP_LANGUAGE, language).apply()
    }

    fun hapticsEnabled(context: Context): Boolean =
        preferences(context).getBoolean(KEY_HAPTICS, true)

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun recentEmojis(context: Context): List<String> =
        preferences(context).getString(KEY_RECENT_EMOJI, "").orEmpty()
            .split('|').filter { it.isNotBlank() }

    fun recordEmoji(context: Context, emoji: String) {
        val updated = (listOf(emoji) + recentEmojis(context).filterNot { it == emoji }).take(32)
        preferences(context).edit().putString(KEY_RECENT_EMOJI, updated.joinToString("|")).apply()
    }
}
