package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import com.arvinkheradmand.akeyboard.emoji.EmojiCatalog
import kotlin.math.min
import java.util.Locale

class KeyboardCanvasView(
    context: Context,
    private val onAction: (KeyAction) -> Unit
) : View(context) {
    private data class Key(val label: String, val action: KeyAction, val weight: Float = 1f, val special: Boolean = false)
    private data class PlacedKey(val key: Key, val rect: RectF)

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val emojiTypeface: Typeface? = try {
        Typeface.createFromAsset(context.assets, "fonts/NotoColorEmoji.ttf")
    } catch (_: RuntimeException) { null }
    private val keys = mutableListOf<PlacedKey>()
    private var language = "en"
    private var symbols = false
    private var emoji = false
    private var shifted = false
    private var dictationEnabled = true
    private var emojiCategoryIndex = 0
    private var emojiPage = 0
    private var emojiSearchMode = false
    private var emojiSearchQuery = ""
    private var pressed: PlacedKey? = null
    private var downAt = 0L
    private var dark = false
    private var suggestions: List<String> = emptyList()
    private var clipboardEnabled = true
    private var dictationActive = false
    private var themePreference = KeyboardPreferences.keyboardTheme(context)
    private var fontScaleFactor = KeyboardPreferences.fontScale(context)

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        clipboardEnabled = KeyboardPreferences.clipboardEnabled(context)
        updateTheme()
        EmojiCatalog.initialize(context)
        KeyboardLayoutRepository.validateLanguageProfiles(context)
    }

    fun refreshPreferences() {
        themePreference = KeyboardPreferences.keyboardTheme(context)
        fontScaleFactor = KeyboardPreferences.fontScale(context)
        clipboardEnabled = KeyboardPreferences.clipboardEnabled(context)
        updateTheme()
        rebuild()
        invalidate()
    }

    fun setClipboardEnabled(enabled: Boolean) { clipboardEnabled = enabled; rebuild(); invalidate() }

    fun setSuggestions(values: List<String>) {
        suggestions = values.take(3)
        rebuild()
        invalidate()
    }

    fun setDictationActive(active: Boolean) {
        dictationActive = active
        rebuild()
        invalidate()
    }

    fun setDictationEnabled(enabled: Boolean) {
        dictationEnabled = enabled
        rebuild()
        invalidate()
    }

    fun setState(language: String, symbols: Boolean, emoji: Boolean, shifted: Boolean) {
        this.language = language
        this.symbols = symbols
        this.emoji = emoji
        this.shifted = shifted
        rebuild()
        invalidate()
    }

    fun setEmojiSearchMode(enabled: Boolean) {
        emojiSearchMode = enabled
        emojiSearchQuery = ""
        emojiPage = 0
        rebuild()
        invalidate()
    }

    fun setEmojiSearchQuery(query: String) {
        emojiSearchQuery = query
        emojiPage = 0
        rebuild()
        invalidate()
    }

    fun setEmojiCategory(index: Int) {
        emojiCategoryIndex = index.coerceIn(0, EmojiCatalog.categories.lastIndex)
        emojiPage = 0
        rebuild()
        invalidate()
    }

    fun moveEmojiPage(delta: Int) {
        val lastPage = ((selectedEmojiList().size - 1).coerceAtLeast(0)) / 32
        emojiPage = (emojiPage + delta).coerceIn(0, lastPage)
        rebuild()
        invalidate()
    }

    private fun selectedEmojiList(): List<String> {
        val source = if (emojiCategoryIndex == 0) {
            KeyboardPreferences.recentEmojis(context).ifEmpty { EmojiCatalog.categories[0].emojis }
        } else EmojiCatalog.categories[emojiCategoryIndex].emojis
        return source.filterNot { it in blockedEmoji }.distinct()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val landscape = resources.configuration.orientation == 2
        val wanted = (if (landscape) 218f else 264f) * density
        setMeasuredDimension(width, resolveSize(wanted.toInt(), heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(if (dark) 0xFF1C1C1E.toInt() else 0xFFD1D5DB.toInt())
        keys.forEach { drawKey(canvas, it) }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun updateTheme() {
        dark = when (themePreference) {
            "dark" -> true
            "light" -> false
            else -> (resources.configuration.uiMode and 0x30) == 0x20
        }
    }

    private fun isEmojiLabel(label: String): Boolean {
        var index = 0
        while (index < label.length) {
            val cp = Character.codePointAt(label, index)
            if (cp > 0xFFFF || cp in 0x2600..0x27BF) return true
            index += Character.charCount(cp)
        }
        return false
    }

    private fun drawKey(canvas: Canvas, placed: PlacedKey) {
        val key = placed.key
        val isPressed = key == pressed?.key
        val rect = if (isPressed) RectF(placed.rect).apply { inset(1.5f * density, 1.5f * density) } else placed.rect
        val suggestionCell = key.action is KeyAction.Suggestion
        val fill = when {
            isPressed -> if (dark) 0xFF77777A.toInt() else 0xFFB8BEC8.toInt()
            key.special -> if (dark) 0xFF48484A.toInt() else 0xFFADB5C0.toInt()
            else -> if (dark) 0xFF636366.toInt() else 0xFFFAFAFC.toInt()
        }
        paint.clearShadowLayer()
        paint.color = fill
        paint.style = Paint.Style.FILL
        if (!suggestionCell && !dark && !key.special)
            paint.setShadowLayer(1.15f * density, 0f, 1.4f * density, 0x44000000)
        if (!suggestionCell) canvas.drawRoundRect(rect, 5.2f * density, 5.2f * density, paint)
        paint.clearShadowLayer()
        paint.color = if (dark) 0xFFF5F5F7.toInt() else 0xFF202124.toInt()
        paint.textAlign = Paint.Align.CENTER
        val emojiKey = isEmojiLabel(key.label)
        val locale = Locale.forLanguageTag(currentProfile().languageTag)
        paint.textLocale = locale
        paint.isElegantTextHeight = true
        paint.fontFeatureSettings = "kern,liga,clig,calt"
        paint.typeface = if (emojiKey && emojiTypeface != null) emojiTypeface
        else KeyboardFontResolver.forLanguage(context, currentProfile().languageTag, Typeface.NORMAL)

        // Fit complete grapheme strings inside narrow keys without clipping combining
        // marks or shrinking the entire keyboard. Android's text engine shapes each
        // complete run; no code-point-by-code-point drawing is performed.
        val preferredSize = (if (emojiKey) 23f else 17f) * density * fontScaleFactor
        val heightLimit = rect.height() * if (emojiKey) 0.48f else 0.43f
        val widthLimit = (rect.width() - 8f * density).coerceAtLeast(1f)
        paint.textSize = min(preferredSize, heightLimit)
        if (!emojiKey) {
            val measuredWidth = paint.measureText(key.label)
            if (measuredWidth > widthLimit && measuredWidth > 0f) {
                paint.textSize *= widthLimit / measuredWidth
            }
        }
        val baseline = rect.centerY() - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(key.label, 0, key.label.length, rect.centerX(), baseline, paint)
    }

    private fun rebuild() {
        keys.clear()
        if (width <= 0 || height <= 0) return
        val gap = 4.2f * density
        val side = 3f * density
        val rows = buildRows()
        val rowGap = 7.5f * density
        val rowHeight = (height - side * 2 - rowGap * (rows.size - 1)).coerceAtLeast(1f) / rows.size
        rows.forEachIndexed { rowIndex, row ->
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            val oneHanded = KeyboardPreferences.oneHandedEnabled(context)
            val split = KeyboardPreferences.splitEnabled(context) && row.size >= 6
            val centerGap = if (split) 16f * density else 0f
            val contentWidth = if (oneHanded) width * 0.78f else width.toFloat()
            val available = contentWidth - side * 2 - gap * (row.size - 1) - centerGap
            var x = (width - contentWidth) / 2f + side
            row.forEachIndexed { keyIndex, key ->
                if (split && keyIndex == row.size / 2) x += centerGap
                val keyWidth = available * key.weight / totalWeight
                val top = side + rowIndex * (rowHeight + rowGap)
                keys.add(PlacedKey(key, RectF(x, top, x + keyWidth, top + rowHeight)))
                x += keyWidth + gap
            }
        }
    }

    private fun currentProfile(): KeyboardLanguageProfile =
        KeyboardLanguageCatalog.find(language) ?: KeyboardLanguageCatalog.find("en")!!

    private fun currentLayout(): KeyboardLayoutRepository.Layout =
        KeyboardLayoutRepository.find(context, currentProfile().layoutId)
            ?: throw IllegalStateException("Missing keyboard layout for profile: ${currentProfile().id}")

    private fun isCurrentLayoutRtl(): Boolean =
        currentProfile().rtlOverride ?: currentLayout().isRtl

    private fun digit(value: Int): String =
        currentProfile().digits.getOrNull(value)?.toString() ?: value.toString()

    private fun commaLabel() = currentProfile().comma
    private fun questionLabel() = currentProfile().question
    private fun spaceLabel() = currentProfile().spaceLabel

    /** Converts the selected upstream layout into the actual rows rendered and typed by the IME. */
    private fun layoutCharacterRows(): List<List<Key>> {
        val profile = currentProfile()
        val layout = currentLayout()
        val locale = Locale.forLanguageTag(profile.languageTag)
        return layout.rows.map { sourceRow ->
            val row = sourceRow.map { sourceKey ->
                val base = sourceKey.label
                val selected = if (shifted && sourceKey.alternateLabel != null) {
                    sourceKey.alternateLabel
                } else base
                val output = if (shifted) selected.uppercase(locale) else selected
                Key(output, KeyAction.Text(output))
            }
            if (isCurrentLayoutRtl()) row.reversed() else row
        }
    }

    private fun buildRows(): List<List<Key>> {
        if (emoji && emojiSearchMode) {
            val queryLabel = if (emojiSearchQuery.isEmpty()) "⌕" else "⌕ " + emojiSearchQuery.take(14)
            val queryRow = listOf(Key(queryLabel, KeyAction.EmojiSearch, 1f, true))
            val results = EmojiCatalog.search(emojiSearchQuery, currentProfile().languageTag).filterNot { it in blockedEmoji }.take(8)
            val resultRow = if (results.isEmpty()) listOf(Key("—", KeyAction.EmojiSearch, 1f, true))
                else results.map { Key(it, KeyAction.EmojiInsert(it)) }
            val searchRows = layoutCharacterRows().take(3)
            val bottom = listOf(
                Key("ABC", KeyAction.EmojiSearch, 1.1f, true),
                Key("🌐", KeyAction.Language, 0.9f, true),
                Key(spaceLabel(), KeyAction.Space, 2.2f),
                Key("⌫", KeyAction.Delete, 1f, true),
                Key("✓", KeyAction.Enter, 1f, true)
            )
            return listOf(queryRow, resultRow) + searchRows + listOf(if (isCurrentLayoutRtl()) bottom.reversed() else bottom)
        }
        if (emoji) {
            val categoryRow = EmojiCatalog.categories.mapIndexed { index, category ->
                Key(category.icon, KeyAction.EmojiCategory(index), 1f, index == emojiCategoryIndex)
            } + Key("⌕", KeyAction.EmojiSearch, 1f, true)
            val items = selectedEmojiList()
            val pageItems = items.drop(emojiPage * 32).take(32)
            val emojiRows = pageItems.chunked(8).map { row -> row.map { Key(it, KeyAction.Text(it)) } }
            val bottom = listOf(
                Key("ABC", KeyAction.Emoji, 1.2f, true),
                Key("🌐", KeyAction.Language, 1f, true),
                Key("‹", KeyAction.EmojiPage(-1), 0.8f, true),
                Key(spaceLabel(), KeyAction.Space, 2.8f),
                Key("›", KeyAction.EmojiPage(1), 0.8f, true),
                Key("⌫", KeyAction.Delete, 1.1f, true),
                Key("↵", KeyAction.Enter, 1.1f, true)
            )
            return listOf(categoryRow) + emojiRows + listOf(if (isCurrentLayoutRtl()) bottom.reversed() else bottom)
        }
        if (symbols) {
            val digitRow = (0..9).map { n -> Key(digit(n), KeyAction.Text(digit(n))) }
            val punctuation = listOf("!", "@", "#", "$", "%", "&", "-", "+", "(", ")")
            val bottom = mutableListOf(
                Key("ABC", KeyAction.Letters, 1.2f, true),
                Key("🌐", KeyAction.Language, 1f, true),
                Key("😊", KeyAction.Emoji, 1f, true),
                Key(commaLabel(), KeyAction.Text(commaLabel()), 0.9f),
                Key(spaceLabel(), KeyAction.Space, 3.2f),
                Key(".", KeyAction.Text("."), 0.9f)
            )
            if (dictationEnabled) bottom.add(Key(if (dictationActive) "⏹" else "🎙", KeyAction.Dictation, 1f, true))
            bottom.add(Key("↵", KeyAction.Enter, 1.2f, true))
            val punctuationRow = punctuation.map { Key(it, KeyAction.Text(it)) }
            val modifierRow = listOf(Key("=<", KeyAction.Letters, 1.3f, true)) +
                listOf("*", 34.toChar().toString(), "'", ":", ";", "/", questionLabel()).map { Key(it, KeyAction.Text(it)) } +
                Key("⌫", KeyAction.Delete, 1.3f, true)
            val rtl = isCurrentLayoutRtl()
            return listOf(
                digitRow,
                if (rtl) punctuationRow.reversed() else punctuationRow,
                if (rtl) modifierRow.reversed() else modifierRow,
                if (rtl) bottom.reversed() else bottom
            )
        }
        val rows = layoutCharacterRows()
        val rtl = isCurrentLayoutRtl()
        val first = rows.getOrNull(0).orEmpty()
        val second = rows.getOrNull(1).orEmpty()
        val third = listOf(Key("⇧", KeyAction.Shift, 1.35f, true)) +
            rows.getOrNull(2).orEmpty() +
            Key("⌫", KeyAction.Delete, 1.35f, true)
        val bottom = mutableListOf(
            Key("123", KeyAction.Symbols, 1.25f, true),
            Key("🌐", KeyAction.Language, 1f, true),
            Key("😊", KeyAction.Emoji, 1f, true),
            Key(commaLabel(), KeyAction.Text(commaLabel()), 0.85f),
            Key(spaceLabel(), KeyAction.Space, 3.8f),
            Key(".", KeyAction.Text("."), 0.85f)
        )
        if (dictationEnabled) bottom.add(Key("🎙", KeyAction.Dictation, 1f, true))
        bottom.add(Key("↵", KeyAction.Enter, 1.2f, true))
        val suggestionItems = (if (KeyboardPreferences.suggestionsEnabled(context)) suggestions else emptyList()) +
            (if (clipboardEnabled) listOf("📋") else emptyList())
        val suggestionRow = suggestionItems.map { value ->
            if (value == "📋") Key(value, KeyAction.Clipboard, 0.9f, true)
            else Key(value, KeyAction.Suggestion(value), 1f, false)
        }
        return (if (suggestionRow.isNotEmpty()) listOf(suggestionRow) else emptyList()) + listOf(
            first, second, if (rtl) third.reversed() else third,
            if (rtl) bottom.reversed() else bottom
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressed = keys.firstOrNull { it.rect.contains(event.x, event.y) }
                downAt = event.eventTime
                if (pressed?.key?.action == KeyAction.Delete) {
                    repeatDelete = true
                    repeatHandler.postDelayed(repeatDeleteTask, 420L)
                }
                swipeTrace.setLength(0)
                swipeMoved = false
                lastSwipeKey = pressed?.key
                cursorDragging = false
                lastCursorX = event.x
                if (pressed != null && KeyboardPreferences.hapticsEnabled(context))
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val origin = pressed
                if (origin?.key?.action == KeyAction.Space && kotlin.math.abs(event.x - lastCursorX) >= 8f) {
                    cursorDragging = true
                    onAction(if (event.x > lastCursorX) KeyAction.CursorRight else KeyAction.CursorLeft)
                    lastCursorX = event.x
                    return true
                }
                if (origin?.key?.action is KeyAction.Text) {
                    val current = keys.firstOrNull { it.rect.contains(event.x, event.y) }?.key
                    if (current != null && current != lastSwipeKey && current.action is KeyAction.Text) {
                        swipeMoved = true
                        if (swipeTrace.isEmpty()) swipeTrace.append(origin.key.label)
                        swipeTrace.append(current.label)
                        lastSwipeKey = current
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                repeatDelete = false
                repeatHandler.removeCallbacks(repeatDeleteTask)
                val target = keys.firstOrNull { it.rect.contains(event.x, event.y) }
                val previous = pressed
                pressed = null
                invalidate()
                if (cursorDragging) return true
                if (swipeMoved && swipeTrace.length >= 3 && KeyboardPreferences.swipeEnabled(context)) {
                    onAction(KeyAction.Swipe(swipeTrace.toString()))
                    return true
                }
                if (target != null && previous?.key == target.key) {
                    val held = event.eventTime - downAt
                    if (held >= 500L && target.key.action is KeyAction.Text && isEmojiLabel(target.key.label)) {
                        showSkinTonePicker(target.key.label, target.rect)
                    } else if (held >= 500L && target.key.action is KeyAction.Text && target.key.label.length == 1) {
                        showAlternatives(target.key.label, target.rect)
                    } else onAction(target.key.action)
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                repeatDelete = false
                repeatHandler.removeCallbacks(repeatDeleteTask)
                pressed = null
                invalidate()
                return true
            }
        }
        return true
    }

    private fun showAlternatives(value: String, rect: RectF) {
        val options = when (value.lowercase(Locale.ROOT)) {
            "a" -> listOf("á", "à", "â", "ä", "ã")
            "e" -> listOf("é", "è", "ê", "ë")
            "i" -> listOf("í", "ì", "î", "ï")
            "o" -> listOf("ó", "ò", "ô", "ö", "õ")
            "u" -> listOf("ú", "ù", "û", "ü")
            else -> listOf(value.uppercase(Locale.ROOT), value + "́", value + "̀")
        }
        val strip = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable().apply {
                setColor(if (dark) 0xFF30343B.toInt() else 0xFFF8FAFD.toInt())
                cornerRadius = dp(14).toFloat()
            }
        }
        val popup = PopupWindow(strip, ViewGroup.LayoutParams.WRAP_CONTENT, dp(50), true)
        options.forEach { option ->
            strip.addView(TextView(context).apply {
                text = option
                textSize = 21f
                gravity = Gravity.CENTER
                setPadding(dp(8), 0, dp(8), 0)
                setOnClickListener { popup.dismiss(); onAction(KeyAction.Text(option)) }
            }, LinearLayout.LayoutParams(dp(42), dp(40)))
        }
        popup.showAtLocation(this, Gravity.TOP or Gravity.CENTER_HORIZONTAL, 0,
            (rect.top - dp(54)).toInt().coerceAtLeast(dp(8)))
    }

    private fun showSkinTonePicker(emojiValue: String, rect: RectF) {
        val modifierBases = setOf(
            0x261D, 0x26F9, 0x270A, 0x270B, 0x270C, 0x270D,
            0x1F385, 0x1F3C2, 0x1F3C3, 0x1F3C4, 0x1F3C7, 0x1F3CA, 0x1F3CB,
            0x1F3CC, 0x1F442, 0x1F443, 0x1F446, 0x1F447, 0x1F448, 0x1F449,
            0x1F44A, 0x1F44B, 0x1F44C, 0x1F44D, 0x1F44E, 0x1F44F, 0x1F450,
            0x1F466, 0x1F467, 0x1F468, 0x1F469, 0x1F46A, 0x1F46B, 0x1F46C,
            0x1F46D, 0x1F46E, 0x1F470, 0x1F471, 0x1F472, 0x1F473, 0x1F474,
            0x1F475, 0x1F476, 0x1F477, 0x1F478, 0x1F481, 0x1F482, 0x1F483,
            0x1F485, 0x1F486, 0x1F487, 0x1F4AA, 0x1F574, 0x1F575, 0x1F57A,
            0x1F590, 0x1F595, 0x1F596, 0x1F645, 0x1F646, 0x1F647, 0x1F64B,
            0x1F64D, 0x1F64E, 0x1F64F, 0x1F6A3, 0x1F6B4, 0x1F6B5, 0x1F6B6,
            0x1F6C0, 0x1F6CC, 0x1F90F, 0x1F918, 0x1F919, 0x1F91A, 0x1F91B,
            0x1F91C, 0x1F91D, 0x1F91E, 0x1F91F, 0x1F926, 0x1F930, 0x1F931,
            0x1F932, 0x1F933, 0x1F934, 0x1F935, 0x1F936, 0x1F937, 0x1F938,
            0x1F939, 0x1F93C, 0x1F93D, 0x1F93E, 0x1F9B5, 0x1F9B6, 0x1F9B8,
            0x1F9B9, 0x1F9BB, 0x1F9CD, 0x1F9CE, 0x1F9CF, 0x1F9D1, 0x1F9D2,
            0x1F9D3, 0x1F9D4, 0x1F9D5, 0x1F9D6, 0x1F9D7, 0x1F9D8, 0x1F9D9,
            0x1F9DA, 0x1F9DB, 0x1F9DC, 0x1F9DD, 0x1FAF0, 0x1FAF1, 0x1FAF2,
            0x1FAF3, 0x1FAF4, 0x1FAF5, 0x1FAF6, 0x1FAF7, 0x1FAF8
        )
        var offset = 0
        var modifierStart = -1
        var modifierEnd = -1
        var insertAt = -1
        while (offset < emojiValue.length) {
            val cp = Character.codePointAt(emojiValue, offset)
            val end = offset + Character.charCount(cp)
            if (cp in modifierBases) {
                insertAt = if (end < emojiValue.length && emojiValue.codePointAt(end) == 0xFE0F) {
                    end + Character.charCount(0xFE0F)
                } else end
                if (insertAt < emojiValue.length) {
                    val next = emojiValue.codePointAt(insertAt)
                    if (next in 0x1F3FB..0x1F3FF) {
                        modifierStart = insertAt
                        modifierEnd = insertAt + Character.charCount(next)
                    }
                }
                break
            }
            offset = end
        }
        if (insertAt < 0) {
            onAction(KeyAction.Text(emojiValue))
            return
        }
        val baseValue = if (modifierStart >= 0) {
            emojiValue.removeRange(modifierStart, modifierEnd)
        } else emojiValue
        val insertion = if (modifierStart >= 0) modifierStart else insertAt
        val tones = listOf("", "🏻", "🏼", "🏽", "🏾", "🏿")
        val options = tones.map { tone ->
            baseValue.substring(0, insertion) + tone + baseValue.substring(insertion)
        }
        val strip = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = GradientDrawable().apply {
                setColor(if (dark) 0xFF30343B.toInt() else 0xFFF8FAFD.toInt())
                cornerRadius = dp(18).toFloat()
            }
        }
        val popup = PopupWindow(strip, ViewGroup.LayoutParams.WRAP_CONTENT, dp(52), true).apply {
            elevation = dp(8).toFloat()
        }
        options.forEach { value ->
            strip.addView(TextView(context).apply {
                text = value
                textSize = 23f
                gravity = Gravity.CENTER
                setPadding(dp(5), 0, dp(5), 0)
                setOnClickListener {
                    popup.dismiss()
                    onAction(KeyAction.Text(value))
                }
            }, LinearLayout.LayoutParams(dp(42), dp(40)))
        }
        popup.showAtLocation(this, Gravity.TOP or Gravity.CENTER_HORIZONTAL, 0,
            (rect.top - dp(56)).toInt().coerceAtLeast(dp(8)))
    }

    private fun dp(value: Int) = (value * density + 0.5f).toInt()

    private val blockedEmoji = emptySet<String>()
}
