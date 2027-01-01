package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context

internal object KeyboardPreferences {
    private const val FILE_NAME = "akeyboard_preferences"
    private const val KEY_LANGUAGE = "keyboard_language"
    private const val KEY_ACTIVE_LANGUAGES = "keyboard_active_languages"
    private const val KEY_HAPTICS = "keyboard_haptics"
    private const val KEY_SOUND = "keyboard_sound"
    private const val KEY_SUGGESTIONS = "keyboard_suggestions"
    private const val KEY_AUTOCORRECT = "keyboard_autocorrect"
    private const val KEY_SWIPE = "keyboard_swipe"
    private const val KEY_ONE_HANDED = "keyboard_one_handed"
    private const val KEY_SPLIT = "keyboard_split"
    private const val KEY_RECENT_EMOJI = "recent_emoji"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_SPEECH_LANGUAGE = "speech_language"
    private const val KEY_THEME = "keyboard_theme"
    private const val KEY_THEME_COLOR = "keyboard_theme_color"
    private const val KEY_FONT_SCALE = "keyboard_font_scale"
    private const val KEY_CLIPBOARD = "keyboard_clipboard"
    private const val KEY_PERSONALIZED_PREDICTIONS = "personalized_predictions"
    private const val KEY_DICTATION = "dictation_enabled"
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


    fun speechLanguage(context: Context): String =
        preferences(context).getString(KEY_SPEECH_LANGUAGE, "keyboard") ?: "keyboard"

    fun setSpeechLanguage(context: Context, language: String) {
        require(language == "keyboard" || language == "auto" ||
            language.matches(Regex("[a-z]{2,3}(-[A-Z]{2})?")))
        preferences(context).edit().putString(KEY_SPEECH_LANGUAGE, language).apply()
    }

    fun keyboardTheme(context: Context): String =
        preferences(context).getString(KEY_THEME, "system") ?: "system"

    fun setKeyboardTheme(context: Context, theme: String) {
        require(theme in setOf("system", "light", "dark", "glass", "white", "black", "color"))
        preferences(context).edit().putString(KEY_THEME, theme).apply()
    }

    fun keyboardThemeColor(context: Context): Int =
        preferences(context).getInt(KEY_THEME_COLOR, 0xFF5B8DEF.toInt())

    fun setKeyboardThemeColor(context: Context, color: Int) {
        preferences(context).edit().putInt(KEY_THEME_COLOR, color).apply()
    }

    fun fontScale(context: Context): Float =
        preferences(context).getFloat(KEY_FONT_SCALE, 1f).coerceIn(0.8f, 1.3f)

    fun setFontScale(context: Context, scale: Float) {
        preferences(context).edit().putFloat(KEY_FONT_SCALE, scale.coerceIn(0.8f, 1.3f)).apply()
    }

    fun clipboardEnabled(context: Context): Boolean =
        preferences(context).getBoolean(KEY_CLIPBOARD, true)

    fun setClipboardEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_CLIPBOARD, enabled).apply()
    }

    fun personalizedPredictionsEnabled(context: Context): Boolean =
        preferences(context).getBoolean(KEY_PERSONALIZED_PREDICTIONS, true)

    fun setPersonalizedPredictionsEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_PERSONALIZED_PREDICTIONS, enabled).apply()
    }

    fun dictationEnabled(context: Context): Boolean =
        preferences(context).getBoolean(KEY_DICTATION, true)

    fun setDictationEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_DICTATION, enabled).apply()
    }

    fun hapticsEnabled(context: Context): Boolean =
        preferences(context).getBoolean(KEY_HAPTICS, true)

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun soundEnabled(context: Context) = preferences(context).getBoolean(KEY_SOUND, false)
    fun setSoundEnabled(context: Context, enabled: Boolean) { preferences(context).edit().putBoolean(KEY_SOUND, enabled).apply() }
    fun suggestionsEnabled(context: Context) = preferences(context).getBoolean(KEY_SUGGESTIONS, true)
    fun setSuggestionsEnabled(context: Context, enabled: Boolean) { preferences(context).edit().putBoolean(KEY_SUGGESTIONS, enabled).apply() }
    fun autocorrectEnabled(context: Context) = preferences(context).getBoolean(KEY_AUTOCORRECT, true)
    fun setAutocorrectEnabled(context: Context, enabled: Boolean) { preferences(context).edit().putBoolean(KEY_AUTOCORRECT, enabled).apply() }
    fun swipeEnabled(context: Context) = preferences(context).getBoolean(KEY_SWIPE, true)
    fun setSwipeEnabled(context: Context, enabled: Boolean) { preferences(context).edit().putBoolean(KEY_SWIPE, enabled).apply() }
    fun oneHandedEnabled(context: Context) = preferences(context).getBoolean(KEY_ONE_HANDED, false)
    fun setOneHandedEnabled(context: Context, enabled: Boolean) { preferences(context).edit().putBoolean(KEY_ONE_HANDED, enabled).apply() }
    fun splitEnabled(context: Context) = preferences(context).getBoolean(KEY_SPLIT, false)
    fun setSplitEnabled(context: Context, enabled: Boolean) { preferences(context).edit().putBoolean(KEY_SPLIT, enabled).apply() }

    fun recentEmojis(context: Context): List<String> =
        preferences(context).getString(KEY_RECENT_EMOJI, "").orEmpty()
            .split('|').filter { it.isNotBlank() }

    fun recordEmoji(context: Context, emoji: String) {
        val updated = (listOf(emoji) + recentEmojis(context).filterNot { it == emoji }).take(32)
        preferences(context).edit().putString(KEY_RECENT_EMOJI, updated.joinToString("|")).apply()
    }
}
