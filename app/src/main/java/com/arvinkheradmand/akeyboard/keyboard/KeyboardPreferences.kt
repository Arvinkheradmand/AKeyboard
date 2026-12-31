package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context

internal object KeyboardPreferences {
    private const val FILE_NAME = "akeyboard_preferences"
    private const val KEY_LANGUAGE = "keyboard_language"
    private const val KEY_HAPTICS = "keyboard_haptics"
    private const val KEY_RECENT_EMOJI = "recent_emoji"
    private const val KEY_APP_LANGUAGE = "app_language"

    fun language(context: Context): String =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, "en") ?: "en"

    fun setLanguage(context: Context, language: String) {
        require(language in setOf("en", "fa", "ar"))
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, language).apply()
    }

    fun appLanguage(context: Context): String =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getString(KEY_APP_LANGUAGE, "system") ?: "system"

    fun setAppLanguage(context: Context, language: String) {
        require(language in setOf("system", "en", "fa", "ar"))
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_APP_LANGUAGE, language).apply()
    }

    fun hapticsEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAPTICS, true)

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun recentEmojis(context: Context): List<String> =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_EMOJI, "").orEmpty()
            .split('|').filter { it.isNotBlank() }

    fun recordEmoji(context: Context, emoji: String) {
        val updated = (listOf(emoji) + recentEmojis(context).filterNot { it == emoji }).take(32)
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECENT_EMOJI, updated.joinToString("|")).apply()
    }
}
