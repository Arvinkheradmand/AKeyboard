package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context

internal object KeyboardPreferences {
    private const val FILE_NAME = "akeyboard_preferences"
    private const val KEY_LANGUAGE = "keyboard_language"
    private const val KEY_HAPTICS = "keyboard_haptics"
    private const val KEY_RECENT_EMOJI = "recent_emoji"

    fun language(context: Context): String =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, "en") ?: "en"

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language)
            .apply()
    }

    fun hapticsEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAPTICS, true)

    fun recentEmojis(context: Context): List<String> =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_EMOJI, "")
            .orEmpty()
            .split('|')
            .filter { it.isNotBlank() }

    fun recordEmoji(context: Context, emoji: String) {
        val current = recentEmojis(context).filterNot { it == emoji }
        val updated = (listOf(emoji) + current).take(32)
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENT_EMOJI, updated.joinToString("|"))
            .apply()
    }
}
