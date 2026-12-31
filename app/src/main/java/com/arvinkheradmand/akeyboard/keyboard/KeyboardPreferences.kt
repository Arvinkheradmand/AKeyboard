package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context

internal object KeyboardPreferences {
    private const val FILE_NAME = "akeyboard_preferences"
    private const val KEY_LANGUAGE = "keyboard_language"
    private const val KEY_HAPTICS = "keyboard_haptics"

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
}
