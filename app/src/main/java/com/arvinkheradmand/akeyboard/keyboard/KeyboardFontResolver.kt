package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context
import android.graphics.Typeface
import java.util.concurrent.ConcurrentHashMap

/**
 * Script-aware font selection. Bundled fonts are loaded once and kept in memory.
 * Unsupported scripts deliberately fall back to Android's Noto/system font chain.
 */
internal object KeyboardFontResolver {
    private val cache = ConcurrentHashMap<String, Typeface>()

    fun forLanguage(context: Context, language: String, style: Int = Typeface.NORMAL): Typeface {
        val normalized = language.lowercase().substringBefore('-').substringBefore('_')
        val family = when (normalized) {
            "fa", "ar", "ur", "ps", "ku", "sd" -> "Vazirmatn"
            else -> "system"
        }
        val key = "$family:$style"
        return cache[key] ?: load(context, family, style).also { cache.putIfAbsent(key, it) ?: it }
    }

    private fun load(context: Context, family: String, style: Int): Typeface {
        if (family == "system") return Typeface.create("sans-serif", style)
        val file = when (style) {
            Typeface.BOLD, Typeface.BOLD_ITALIC -> "fonts/Vazirmatn-Bold.ttf"
            Typeface.ITALIC -> "fonts/Vazirmatn-Regular.ttf"
            else -> "fonts/Vazirmatn-Regular.ttf"
        }
        val base = try {
            Typeface.createFromAsset(context.assets, file)
        } catch (_: RuntimeException) {
            Typeface.create("sans-serif", style)
        }
        return if (style == Typeface.BOLD || style == Typeface.BOLD_ITALIC) base
        else Typeface.create(base, style)
    }
}
