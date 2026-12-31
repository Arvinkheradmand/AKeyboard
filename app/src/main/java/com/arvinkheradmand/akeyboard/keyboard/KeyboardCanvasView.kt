package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.HapticFeedbackConstants
import android.view.View
import com.arvinkheradmand.akeyboard.emoji.EmojiCatalog
import kotlin.math.max
import kotlin.math.min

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
    } catch (_: RuntimeException) {
        null
    }
    private val keys = mutableListOf<PlacedKey>()
    private var language = "en"
    private var symbols = false
    private var emoji = false
    private var shifted = false
    private var emojiCategoryIndex = 0
    private var emojiPage = 0
    private var pressed: PlacedKey? = null
    private var dark = false

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        updateTheme()
    }

    fun setState(language: String, symbols: Boolean, emoji: Boolean, shifted: Boolean) {
        this.language = language
        this.symbols = symbols
        this.emoji = emoji
        this.shifted = shifted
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
        val items = selectedEmojiList()
        val lastPage = ((items.size - 1).coerceAtLeast(0)) / 32
        emojiPage = (emojiPage + delta).coerceIn(0, lastPage)
        rebuild()
        invalidate()
    }

    private fun selectedEmojiList(): List<String> {
        if (emojiCategoryIndex == 0) {
            return KeyboardPreferences.recentEmojis(context).ifEmpty {
                EmojiCatalog.categories[0].emojis
            }
        }
        return EmojiCatalog.categories[emojiCategoryIndex].emojis
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val landscape = resources.configuration.orientation == 2
        val wanted = (if (landscape) 218f else 264f) * density
        val height = resolveSize(wanted.toInt(), heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        updateTheme()
        canvas.drawColor(if (dark) 0xFF202124.toInt() else 0xFFD1D5DB.toInt())
        for (placed in keys) drawKey(canvas, placed)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun updateTheme() {
        dark = (resources.configuration.uiMode and 0x30) == 0x20
    }

    private fun isEmojiLabel(label: String): Boolean =
        label.any { Character.isSurrogate(it) } || label.contains('\uFE0F')

    private fun drawKey(canvas: Canvas, placed: PlacedKey) {
        val key = placed.key
        val rect = placed.rect
        val isPressed = placed.key == pressed?.key
        val fill = when {
            isPressed -> if (dark) 0xFF777B83.toInt() else 0xFFB5BBC4.toInt()
            key.special -> if (dark) 0xFF41454D.toInt() else 0xFFADB4BE.toInt()
            else -> if (dark) 0xFF555A63.toInt() else 0xFFF9FAFC.toInt()
        }
        paint.clearShadowLayer()
        paint.color = fill
        paint.style = Paint.Style.FILL
        if (!dark && !key.special) paint.setShadowLayer(1.2f * density, 0f, 1.5f * density, 0x55000000)
        canvas.drawRoundRect(rect, 5.5f * density, 5.5f * density, paint)
        paint.clearShadowLayer()
        paint.color = if (key.special && !dark) 0xFF20242B.toInt() else if (dark) 0xFFF5F5F5.toInt() else 0xFF202124.toInt()
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = if (isEmojiLabel(key.label) && emojiTypeface != null) emojiTypeface else Typeface.create("sans-serif", Typeface.NORMAL)
        paint.textSize = min(24f * density, rect.height() * 0.43f)
        val baseline = rect.centerY() - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(key.label, rect.centerX(), baseline, paint)
    }

    private fun rebuild() {
        keys.clear()
        if (width <= 0 || height <= 0) return
        val gap = 4f * density
        val side = 3f * density
        val rows = buildRows()
        val rowGap = 8f * density
        val rowHeight = (height - side * 2 - rowGap * (rows.size - 1)) / rows.size
        rows.forEachIndexed { rowIndex, row ->
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val available = width - side * 2 - gap * (row.size - 1)
            var x = side
            row.forEach { key ->
                val keyWidth = available * key.weight / totalWeight
                val rect = RectF(x, side + rowIndex * (rowHeight + rowGap), x + keyWidth, side + rowIndex * (rowHeight + rowGap) + rowHeight)
                keys.add(PlacedKey(key, rect))
                x += keyWidth + gap
            }
        }
    }

    private fun buildRows(): List<List<Key>> {
        if (emoji) {
            val categoryRow = EmojiCatalog.categories.mapIndexed { index, category ->
                Key(category.icon, KeyAction.EmojiCategory(index), 1f, index == emojiCategoryIndex)
            }
            val items = selectedEmojiList()
            val start = emojiPage * 32
            val pageItems = items.drop(start).take(32)
            val emojiRows = pageItems.chunked(8).map { row ->
                row.map { Key(it, KeyAction.Text(it)) }
            }
            val bottomRow = listOf(
                Key("ABC", KeyAction.Emoji, 1.2f, true),
                Key("🌐", KeyAction.Language, 1f, true),
                Key("‹", KeyAction.EmojiPage(-1), 0.8f, true),
                Key("space", KeyAction.Space, 3.2f),
                Key("›", KeyAction.EmojiPage(1), 0.8f, true),
                Key("⌫", KeyAction.Delete, 1.2f, true),
                Key("↵", KeyAction.Enter, 1.2f, true)
            )
            return listOf(categoryRow) + emojiRows + listOf(bottomRow)
        }
        if (symbols) return listOf(
            "1234567890".map { Key(it.toString(), KeyAction.Text(it.toString())) },
            listOf("!", "@", "#", "$", "%", "&", "-", "+", "(", ")").map { Key(it, KeyAction.Text(it)) },
            listOf(Key("=\\<", KeyAction.Letters, 1.4f, true)) + listOf("*", "\"", "'", ":", ";", "/", "?").map { Key(it, KeyAction.Text(it)) } + Key("⌫", KeyAction.Delete, 1.4f, true),
            listOf(Key("ABC", KeyAction.Letters, 1.4f, true), Key("🌐", KeyAction.Language, 1.2f, true), Key("😊", KeyAction.Emoji, 1.2f, true), Key(",", KeyAction.Text(","), 1f), Key("space", KeyAction.Space, 3.8f), Key(".", KeyAction.Text("."), 1f), Key("🎙", KeyAction.Dictation, 1.0f, true), Key("↵", KeyAction.Enter, 1.3f, true))
        )
        val rows = when (language) {
            "fa" -> listOf("ض ص ث ق ف غ ع ه خ ح ج چ", "ش س ی ب ل ا ت ن م ک گ", "ظ ط ز ر ذ د پ و")
            "ar" -> listOf("ض ص ث ق ف غ ع ه خ ح ج", "ش س ي ب ل ا ت ن م ك", "ظ ط ز ر ذ د و")
            else -> listOf("q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m")
        }
        val rtl = language == "fa" || language == "ar"
        fun letters(line: String): List<Key> = line.split(" ").map {
            Key(if (shifted && language == "en") it.uppercase() else it, KeyAction.Text(it))
        }.let { if (rtl) it.reversed() else it }
        val thirdRow = listOf(Key("⇧", KeyAction.Shift, 1.45f, true)) +
            rows[2].split(" ").map { Key(if (shifted && language == "en") it.uppercase() else it, KeyAction.Text(it)) } +
            Key("⌫", KeyAction.Delete, 1.45f, true)
        return listOf(
            letters(rows[0]),
            letters(rows[1]),
            if (rtl) thirdRow.reversed() else thirdRow,
            listOf(Key("123", KeyAction.Symbols, 1.35f, true), Key("🌐", KeyAction.Language, 1.1f, true), Key("😊", KeyAction.Emoji, 1.1f, true), Key(",", KeyAction.Text(","), 0.9f), Key("space", KeyAction.Space, 4.2f), Key(".", KeyAction.Text("."), 0.9f), Key("🎙", KeyAction.Dictation, 1.0f, true), Key("↵", KeyAction.Enter, 1.25f, true))
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressed = keys.firstOrNull { it.rect.contains(event.x, event.y) }
                if (pressed != null && KeyboardPreferences.hapticsEnabled(context)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val target = keys.firstOrNull { it.rect.contains(event.x, event.y) }
                val previous = pressed
                pressed = null
                invalidate()
                if (target != null && previous?.key == target.key) onAction(target.key.action)
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pressed = null
                invalidate()
                return true
            }
        }
        return true
    }
}
