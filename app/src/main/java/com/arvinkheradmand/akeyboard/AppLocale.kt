package com.arvinkheradmand.akeyboard

import android.content.Context
import android.content.res.Configuration
import com.arvinkheradmand.akeyboard.keyboard.KeyboardPreferences
import java.util.Locale

object AppLocale {
    @Suppress("DEPRECATION")
    fun wrap(base: Context): Context {
        val selected = KeyboardPreferences.appLanguage(base)
        val configuration = Configuration(base.resources.configuration)
        val locale = if (selected == "system") {
            configuration.locale ?: Locale.getDefault()
        } else {
            Locale.forLanguageTag(selected)
        }
        Locale.setDefault(locale)
        if (selected == "system") return base
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return base.createConfigurationContext(configuration)
    }
}
