package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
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
    private data class Key(val label: String, val action: KeyAction, val weight: Float = 1f, val special: Boolean = false, val hint: String? = null)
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
    private var themeColor = KeyboardPreferences.keyboardThemeColor(context)
    private var panelColor = 0xFFDADBE1.toInt()
    private var keyColor = android.graphics.Color.WHITE
    private var keyTextColor = 0xFF202124.toInt()
    private var suggestionTextColor = 0xFF303036.toInt()
    private var suggestions: List<String> = emptyList()
    private var clipboardEnabled = true
    private var dictationActive = false
    private var themePreference = KeyboardPreferences.keyboardTheme(context)
    private var fontScaleFactor = KeyboardPreferences.fontScale(context)
    private var blurAvailable = false
    private var navigationInsetBottom = 0
    private val repeatHandler = Handler(Looper.getMainLooper())
    private val waveformHandler = Handler(Looper.getMainLooper())
    private val waveformTick = object : Runnable {
        override fun run() {
            if (!dictationActive) return
            invalidate()
            waveformHandler.postDelayed(this, 72L)
        }
    }
    private var repeatDelete = false
    private val repeatDeleteTask = object : Runnable {
        override fun run() {
            if (!repeatDelete) return
            onAction(KeyAction.Delete)
            repeatHandler.postDelayed(this, 55L)
        }
    }
    private val swipeTrace = StringBuilder()
    private var swipeMoved = false
    private var lastSwipeKey: Key? = null
    private var cursorDragging = false
    private var lastCursorX = 0f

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
        themeColor = KeyboardPreferences.keyboardThemeColor(context)
        fontScaleFactor = KeyboardPreferences.fontScale(context)
        clipboardEnabled = KeyboardPreferences.clipboardEnabled(context)
        updateTheme()
        rebuild()
        invalidate()
    }

    fun setClipboardEnabled(enabled: Boolean) { clipboardEnabled = enabled; rebuild(); invalidate() }

    fun setBlurAvailable(available: Boolean) {
        if (blurAvailable == available) return
        blurAvailable = available
        updateTheme()
        invalidate()
    }

    fun setNavigationInsetBottom(inset: Int) {
        val safeInset = inset.coerceAtLeast(0)
        if (navigationInsetBottom == safeInset) return
        navigationInsetBottom = safeInset
        rebuild()
        invalidate()
    }

    fun setSuggestions(values: List<String>) {
        suggestions = values.take(3)
        rebuild()
        invalidate()
    }

    fun setDictationActive(active: Boolean) {
        if (dictationActive == active) return
        dictationActive = active
        waveformHandler.removeCallbacks(waveformTick)
        if (active) waveformHandler.post(waveformTick)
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
        // The reference uses four compact typing rows and a taller prediction strip.
        // Keep the landscape profile shorter so the IME does not consume the whole screen.
        val screenHeight = resources.displayMetrics.heightPixels.toFloat()
        // Reference geometry: 51dp prediction strip, four 43dp typing rows,
        // 11dp row gaps and the navigation inset.
        val preferred = if (landscape) 208f * density else 285f * density
        val safeCap = (screenHeight * if (landscape) 0.42f else 0.38f).coerceAtLeast(220f * density)
        setMeasuredDimension(width, resolveSize(min(preferred, safeCap).toInt(), heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = 27f * density
        val panel = android.graphics.Path().apply {
            moveTo(0f, height.toFloat())
            lineTo(0f, radius)
            quadTo(0f, 0f, radius, 0f)
            lineTo(width - radius, 0f)
            quadTo(width.toFloat(), 0f, width.toFloat(), radius)
            lineTo(width.toFloat(), height.toFloat())
            close()
        }
        val save = canvas.save()
        canvas.clipPath(panel)
        canvas.drawColor(panelColor)
        keys.forEach { drawKey(canvas, it) }
        paint.clearShadowLayer()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.5f * density
        paint.color = if (dark) 0x1AFFFFFF else 0x1A000000
        canvas.drawPath(panel, paint)
        paint.style = Paint.Style.FILL
        canvas.restoreToCount(save)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun updateTheme() {
        val systemDark = (resources.configuration.uiMode and 0x30) == 0x20
        dark = when (themePreference) {
            "dark", "black" -> true
            "light", "white", "color" -> false
            "glass" -> systemDark
            else -> systemDark
        }
        when (themePreference) {
            "glass" -> {
                panelColor = if (systemDark) {
                    if (blurAvailable) 0x85292929.toInt() else 0xFF252529.toInt()
                } else {
                    if (blurAvailable) 0x85DADBE1.toInt() else 0xFFDADBE1.toInt()
                }
                keyColor = if (systemDark) {
                    if (blurAvailable) 0x29FFFFFF.toInt() else 0xFF3A3A3C.toInt()
                } else {
                    if (blurAvailable) 0xEFFFFFFF.toInt() else 0xFFFFFFFF.toInt()
                }
                keyTextColor = if (systemDark) 0xFFF7F7FA.toInt() else 0xFF202124.toInt()
            }
            "white" -> { panelColor = 0xFFE2E3E8.toInt(); keyColor = -1; keyTextColor = 0xFF202124.toInt() }
            "black" -> { panelColor = 0xFF202020.toInt(); keyColor = 0xFF444444.toInt(); keyTextColor = 0xFFF5F5F7.toInt() }
            "color" -> { panelColor = blend(themeColor, -1, 0.78f); keyColor = 0xF2FFFFFF.toInt(); keyTextColor = 0xFF202124.toInt() }
            else -> {
                panelColor = if (dark) 0xFF252529.toInt() else 0xFFD1D5DC.toInt()
                keyColor = if (dark) 0xFF3A3A3C.toInt() else -1
                keyTextColor = if (dark) 0xFFF5F5F7.toInt() else 0xFF202124.toInt()
            }
        }
        suggestionTextColor = if (dark) 0xFFF2F2F7.toInt() else 0xFF303036.toInt()
    }

    private fun blend(foreground: Int, background: Int, amount: Float): Int {
        val t = amount.coerceIn(0f, 1f)
        fun ch(shift: Int) = (((foreground ushr shift) and 255) * (1f - t) + ((background ushr shift) and 255) * t).toInt()
        return android.graphics.Color.rgb(ch(16), ch(8), ch(0))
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
        val suggestionCell = key.action is KeyAction.Suggestion || key.action == KeyAction.Clipboard
        // The reference keeps all keycaps on one material level; special keys are
        // distinguished by their glyphs and widths rather than a second gray fill.
        val fill = if (key.action == KeyAction.Dictation && dictationActive) {
            if (dark) 0xFF31566A.toInt() else 0xFFD8EAF4.toInt()
        } else if (isPressed) {
            if (dark) 0xFF626267.toInt() else blend(themeColor, 0xFFE4E7ED.toInt(), 0.18f)
        } else keyColor
        paint.clearShadowLayer()
        paint.color = fill
        paint.style = Paint.Style.FILL
        val toolbarAction = key.action == KeyAction.Dictation ||
            key.action == KeyAction.ThemeCycle || key.action == KeyAction.Language ||
            key.action == KeyAction.Clipboard || key.action == KeyAction.EmojiSearch ||
            key.action == KeyAction.Emoji || key.action == KeyAction.Symbols
        if (!suggestionCell && (!toolbarAction || key.action == KeyAction.Dictation)) {
            if (!dark && !toolbarAction) paint.setShadowLayer(1.2f * density, 0f, 1.2f * density, 0x26000000)
            if (toolbarAction && key.action == KeyAction.Dictation) {
                val diameter = min(rect.height(), rect.width() * 0.78f)
                val circle = RectF(rect.centerX() - diameter / 2f, rect.centerY() - diameter / 2f,
                    rect.centerX() + diameter / 2f, rect.centerY() + diameter / 2f)
                canvas.drawRoundRect(circle, diameter / 2f, diameter / 2f, paint)
            } else {
                canvas.drawRoundRect(rect, 9f * density, 9f * density, paint)
            }
            paint.clearShadowLayer()
        }
        paint.clearShadowLayer()
        if (suggestionCell) {
            paint.color = if (dark) 0xFFBFC0C5.toInt() else 0xFF55565B.toInt()
            paint.strokeWidth = 0.75f * density
            paint.style = Paint.Style.STROKE
            if (rect.left > 8f * density) {
                canvas.drawLine(
                    rect.left - 2.1f * density,
                    rect.top + 7f * density,
                    rect.left - 2.1f * density,
                    rect.bottom - 7f * density,
                    paint
                )
            }
            paint.style = Paint.Style.FILL
            paint.color = suggestionTextColor
        } else {
            paint.color = keyTextColor
        }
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
        val preferredSize = (if (emojiKey) 23f else if (suggestionCell) 17f else 22f) * density * fontScaleFactor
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
        if (drawActionGlyph(canvas, key.action, rect, paint.color)) return
        canvas.drawText(key.label, 0, key.label.length, rect.centerX(), baseline, paint)
        key.hint?.let { hint ->
            paint.textAlign = Paint.Align.RIGHT
            paint.textSize = 9f * density
            paint.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            paint.color = if (dark) 0xFFB8BBC2.toInt() else 0xFF777B83.toInt()
            canvas.drawText(hint, rect.right - 5f * density, rect.top + 11f * density, paint)
            paint.textAlign = Paint.Align.CENTER
        }
    }

    /** Draws the small system-style control symbols as vectors instead of relying on
     * device-dependent Unicode glyphs. Letter and language labels still use their
     * script-specific typefaces. */
    private fun drawActionGlyph(canvas: Canvas, action: KeyAction, rect: RectF, color: Int): Boolean {
        if (action !is KeyAction.Shift && action !is KeyAction.Delete &&
            action !is KeyAction.Enter && action !is KeyAction.Language &&
            action !is KeyAction.Dictation) return false

        val scale = min(rect.width(), rect.height()) / 24f
        if (scale <= 0f) return false
        val path = android.graphics.Path()
        canvas.save()
        canvas.translate(rect.centerX() - 12f * scale, rect.centerY() - 12f * scale)
        canvas.scale(scale, scale)
        paint.color = color
        paint.strokeWidth = (1.7f * density / scale).coerceAtLeast(0.8f)
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.style = Paint.Style.STROKE

        when (action) {
            KeyAction.Shift -> {
                path.moveTo(12f, 3.5f)
                path.lineTo(3.5f, 12f)
                path.lineTo(8f, 12f)
                path.lineTo(8f, 20f)
                path.lineTo(16f, 20f)
                path.lineTo(16f, 12f)
                path.lineTo(20.5f, 12f)
                path.close()
                paint.style = Paint.Style.FILL
                canvas.drawPath(path, paint)
            }
            KeyAction.Delete -> {
                path.moveTo(8f, 4.5f)
                path.lineTo(21f, 4.5f)
                path.lineTo(21f, 19.5f)
                path.lineTo(8f, 19.5f)
                path.lineTo(2.5f, 12f)
                path.close()
                canvas.drawPath(path, paint)
                canvas.drawLine(11f, 9f, 17f, 15f, paint)
                canvas.drawLine(17f, 9f, 11f, 15f, paint)
            }
            KeyAction.Enter -> {
                path.moveTo(19.5f, 5f)
                path.lineTo(19.5f, 12.5f)
                path.lineTo(4f, 12.5f)
                path.moveTo(9f, 7.5f)
                path.lineTo(4f, 12.5f)
                path.lineTo(9f, 17.5f)
                canvas.drawPath(path, paint)
            }
            KeyAction.Language -> {
                canvas.drawCircle(12f, 12f, 9f, paint)
                path.moveTo(3.5f, 12f)
                path.lineTo(20.5f, 12f)
                path.moveTo(12f, 3f)
                path.cubicTo(7f, 7f, 7f, 17f, 12f, 21f)
                path.moveTo(12f, 3f)
                path.cubicTo(17f, 7f, 17f, 17f, 12f, 21f)
                canvas.drawPath(path, paint)
            }
            KeyAction.Dictation -> {
                if (dictationActive) {
                    paint.style = Paint.Style.FILL
                    val phase = android.os.SystemClock.uptimeMillis() / 155f
                    for (i in 0 until 7) {
                        val wave = kotlin.math.abs(kotlin.math.sin(phase + i * 0.72))
                        val barHeight = 4.5f + wave.toFloat() * 12f
                        val left = 4.5f + i * 2.5f
                        canvas.drawRoundRect(left, 12f - barHeight / 2f, left + 1.5f,
                            12f + barHeight / 2f, 0.8f, 0.8f, paint)
                    }
                } else {
                    canvas.drawRoundRect(8f, 3f, 16f, 15f, 4f, 4f, paint)
                    path.moveTo(5.5f, 11f)
                    path.cubicTo(5.5f, 20f, 18.5f, 20f, 18.5f, 11f)
                    path.moveTo(12f, 18f)
                    path.lineTo(12f, 21f)
                    path.moveTo(8.5f, 21f)
                    path.lineTo(15.5f, 21f)
                    canvas.drawPath(path, paint)
                }
            }
            else -> Unit
        }
        canvas.restore()
        paint.style = Paint.Style.FILL
        paint.strokeCap = Paint.Cap.BUTT
        paint.strokeJoin = Paint.Join.MITER
        return true
    }

    private fun rebuild() {
        keys.clear()
        if (width <= 0 || height <= 0) return
        val gap = 6f * density
        val side = 6.5f * density
        val verticalPadding = 0f
        val bottomPadding = 5f * density
        val rows = buildRows()
        if (rows.isEmpty()) return
        val landscape = resources.configuration.orientation == 2
        val rowGap = (if (landscape) 5f else 11f) * density
        val toolbarStrip = !emoji && !symbols &&
            rows.firstOrNull()?.any {
                it.action == KeyAction.ThemeCycle || it.action == KeyAction.Dictation ||
                    it.action is KeyAction.Suggestion || it.action == KeyAction.Clipboard
            } == true
        val normalRowUnits = rows.size - if (toolbarStrip) 1 else 0
        // The toolbar occupies a fixed band; typing rows never resize when suggestions appear.
        val contentBottom = (height - navigationInsetBottom).coerceAtLeast(1)
        val typingGapCount = (normalRowUnits - 1).coerceAtLeast(0)
        val availableHeight = (contentBottom - bottomPadding - verticalPadding * 2 -
            rowGap * typingGapCount).coerceAtLeast(1f)
        val toolbarHeight = if (toolbarStrip) min(43f * density, availableHeight * 0.23f) else 0f
        val normalRowHeight = if (toolbarStrip) {
            min(43f * density, ((availableHeight - toolbarHeight) /
                normalRowUnits.coerceAtLeast(1)).coerceAtLeast(1f))
        } else {
            (availableHeight / rows.size.coerceAtLeast(1)).coerceAtLeast(1f)
        }
        val oneHanded = KeyboardPreferences.oneHandedEnabled(context)
        val contentWidth = if (oneHanded) width * 0.78f else width.toFloat()

        rows.forEachIndexed { rowIndex, row ->
            val isToolbarRow = toolbarStrip && rowIndex == 0
            val rowHeight = if (isToolbarRow) toolbarHeight else normalRowHeight
            val keyboardRowIndex = rowIndex - if (toolbarStrip) 1 else 0
            val split = KeyboardPreferences.splitEnabled(context) && row.size >= 6 && !isToolbarRow
            val centerGap = if (split) 16f * density else 0f
            // The middle letter row is indented by half a key, as on the iPhone layout.
            val staggerInset = if (!isToolbarRow && !emoji && !symbols && keyboardRowIndex == 1) {
                contentWidth * 0.045f
            } else 0f
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            val available = contentWidth - side * 2 - staggerInset * 2 -
                gap * (row.size - 1) - centerGap
            var x = (width - contentWidth) / 2f + side + staggerInset
            val top = if (toolbarStrip && rowIndex > 0) {
                verticalPadding + toolbarHeight + keyboardRowIndex * (normalRowHeight + rowGap)
            } else {
                verticalPadding + rowIndex * (normalRowHeight + rowGap)
            }
            row.forEachIndexed { keyIndex, key ->
                if (split && keyIndex == row.size / 2) x += centerGap
                val keyWidth = available * key.weight / totalWeight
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
        val rtl = isCurrentLayoutRtl()
        val persian = currentProfile().languageTag == "fa"
        val rows = if (persian) {
            val digits = "۱۲۳۴۵۶۷۸۹۰"
            listOf(
                "ض ص ث ق ف غ ع ه خ ح ج",
                "ش س ی ب ل ا ت ن م ک گ",
                "ظ ط ز ر ذ د پ و چ"
            ).mapIndexed { rowIndex, line ->
                line.split(" ").mapIndexed { index, letter ->
                    val hint = if (rowIndex == 0) digits.getOrNull(index)?.toString() else null
                    Key(letter, KeyAction.Text(letter), hint = hint)
                }
            }
        } else layoutCharacterRows()
        val first = rows.getOrNull(0).orEmpty()
        val second = rows.getOrNull(1).orEmpty()
        val third = if (persian) {
            rows.getOrNull(2).orEmpty() + Key("⌫", KeyAction.Delete, 1.2f, true)
        } else {
            val row = listOf(Key("⇧", KeyAction.Shift, 1.35f, true)) +
                rows.getOrNull(2).orEmpty() + Key("⌫", KeyAction.Delete, 1.35f, true)
            if (rtl) row.reversed() else row
        }

        val visibleSuggestions = if (KeyboardPreferences.suggestionsEnabled(context)) suggestions else emptyList()
        val toolbar = if (visibleSuggestions.any { it.isNotBlank() }) {
            (if (dictationEnabled) listOf(Key("🎙", KeyAction.Dictation, 1.05f, true)) else emptyList()) +
                (0 until 2).map { index ->
                    val value = visibleSuggestions.getOrNull(index).orEmpty()
                    Key(value, KeyAction.Suggestion(value), 1f, false)
                } +
                (if (clipboardEnabled) listOf(Key("▤", KeyAction.Clipboard, 0.9f, true)) else emptyList()) +
                listOf(Key("◉", KeyAction.ThemeCycle, 1f, true))
        } else {
            buildList {
                if (dictationEnabled) add(Key("🎙", KeyAction.Dictation, 1.05f, true))
                add(Key("◉", KeyAction.ThemeCycle, 1f, true))
                add(Key("文", KeyAction.Language, 1f, true))
                if (clipboardEnabled) add(Key("▤", KeyAction.Clipboard, 1f, true))
                add(Key("GIF", KeyAction.EmojiSearch, 1f, true))
                add(Key("☻", KeyAction.Emoji, 1f, true))
                add(Key("☷", KeyAction.Symbols, 1f, true))
            }
        }

        val bottom = if (persian) {
            listOf(
                Key("؟۱۲۳", KeyAction.Symbols, 1.35f, true),
                Key("☻", KeyAction.Emoji, 0.9f, true),
                Key("🌐", KeyAction.Language, 0.95f, true),
                Key("،", KeyAction.Text("،"), 0.75f),
                Key("فارسی", KeyAction.Space, 3.3f),
                Key("◀", KeyAction.CursorLeft, 0.75f, true),
                Key("▶", KeyAction.CursorRight, 0.75f, true),
                Key(".", KeyAction.Text("."), 0.75f),
                Key("↵", KeyAction.Enter, 1.05f, true)
            )
        } else {
            val keys = mutableListOf(
                Key("123", KeyAction.Symbols, 1.25f, true),
                Key("🌐", KeyAction.Language, 1f, true),
                Key("😊", KeyAction.Emoji, 1f, true),
                Key(commaLabel(), KeyAction.Text(commaLabel()), 0.85f),
                Key(spaceLabel(), KeyAction.Space, 3.8f),
                Key(".", KeyAction.Text("."), 0.85f)
            )
            if (dictationEnabled) keys.add(Key("🎙", KeyAction.Dictation, 1f, true))
            keys.add(Key("↵", KeyAction.Enter, 1.2f, true))
            if (rtl) keys.reversed() else keys
        }
        return listOf(toolbar, first, second, third, bottom)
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
                    if (target.key.action is KeyAction.Suggestion && target.key.label.isBlank()) return true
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
