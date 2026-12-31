package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Selects a bundled font by writing system, not merely by the language's first
 * two letters. Android's system fallback remains the last-resort path for
 * scripts that do not need a dedicated bundled face.
 *
 * Font loading is lazy and cached, so the IME does not load every script font
 * at startup. The cache stores only Typeface objects, never user text.
 */
internal object KeyboardFontResolver {
    private val cache = ConcurrentHashMap<String, Typeface>()

    private val scriptFonts = mapOf(
        "fa" to "Vazirmatn",
        "ar" to "NotoSansArabic",
        "ur" to "NotoNastaliqUrdu",
        "ps" to "NotoSansArabic",
        "ku" to "NotoSansArabic",
        "sd" to "NotoSansArabic",
        "hi" to "NotoSansDevanagari",
        "bn" to "NotoSansBengali",
        "th" to "NotoSansThai",
        "ta" to "NotoSansTamil",
        "ko" to "NotoSansKR",
        "ja" to "NotoSansJP",
        "zh" to "NotoSansSC",
        "he" to "NotoSansHebrew",
        "hy" to "NotoSansArmenian",
        "ka" to "NotoSansGeorgian"
    )

    fun forLanguage(context: Context, language: String, style: Int = Typeface.NORMAL): Typeface {
        val locale = Locale.forLanguageTag(language.replace('_', '-'))
        val script = locale.script.takeIf { it.isNotBlank() }
        val languageCode = locale.language.lowercase(Locale.ROOT)
        val family = when {
            languageCode == "zh" -> when (locale.country.uppercase(Locale.ROOT)) {
                "TW", "HK", "MO" -> "NotoSansTC"
                else -> "NotoSansSC"
            }
            script == "Arab" && languageCode != "ur" -> "NotoSansArabic"
            script == "Deva" -> "NotoSansDevanagari"
            script == "Beng" -> "NotoSansBengali"
            script == "Thai" -> "NotoSansThai"
            script == "Taml" -> "NotoSansTamil"
            script == "Hang" -> "NotoSansKR"
            script == "Jpan" -> "NotoSansJP"
            script == "Hebr" -> "NotoSansHebrew"
            script == "Armn" -> "NotoSansArmenian"
            script == "Geor" -> "NotoSansGeorgian"
            languageCode == "ku" && script == "Latn" -> "system"
            languageCode == "zh" && locale.country.uppercase(Locale.ROOT) in setOf("TW", "HK", "MO") -> "NotoSansTC"
            else -> scriptFonts[languageCode] ?: "system"
        }

        val key = "$family:$style"
        cache[key]?.let { return it }
        val loaded = load(context.applicationContext, family, style)
        return cache.putIfAbsent(key, loaded) ?: loaded
    }

    private fun load(context: Context, family: String, style: Int): Typeface {
        if (family == "system") return Typeface.create("sans-serif", style)
        // Variable-font support arrived in Android 8.0. API 21–25 use the
        // platform Noto fallback chain instead of risking an unreadable TTF.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && family != "Vazirmatn") {
            return Typeface.create("sans-serif", style)
        }

        val file = when (family) {
            "Vazirmatn" -> when (style) {
                Typeface.BOLD, Typeface.BOLD_ITALIC -> "fonts/Vazirmatn-Bold.ttf"
                Typeface.ITALIC -> "fonts/Vazirmatn-Regular.ttf"
                else -> "fonts/Vazirmatn-Regular.ttf"
            }
            else -> "fonts/$family.ttf"
        }

        val base = try {
            Typeface.createFromAsset(context.assets, file)
        } catch (_: RuntimeException) {
            // A damaged/missing optional font must never crash the keyboard.
            return Typeface.create("sans-serif", style)
        }
        return if (family == "Vazirmatn" && style == Typeface.NORMAL) base
        else Typeface.create(base, style)
    }
}
