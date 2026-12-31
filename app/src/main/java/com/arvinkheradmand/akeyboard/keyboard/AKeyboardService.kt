package com.arvinkheradmand.akeyboard.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo

class AKeyboardService : InputMethodService() {
    private var keyboardView: KeyboardCanvasView? = null
    private val languages = listOf("en", "fa", "ar")
    private var languageIndex = 0
    private var symbols = false
    private var emoji = false
    private var shifted = false

    override fun onCreate() {
        super.onCreate()
        val saved = KeyboardPreferences.language(this)
        languageIndex = languages.indexOf(saved).takeIf { it >= 0 } ?: 0
    }

    override fun onCreateInputView(): View {
        keyboardView = KeyboardCanvasView(this) { action -> handle(action) }
        return keyboardView!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        languageIndex = languages.indexOf(KeyboardPreferences.language(this)).takeIf { it >= 0 } ?: languageIndex
        symbols = false
        emoji = false
        shifted = false
        keyboardView?.setState(languages[languageIndex], symbols, emoji, shifted)
    }

    private fun handle(action: KeyAction) {
        val connection = currentInputConnection ?: return
        when (action) {
            is KeyAction.Text -> {
                val value = if (shifted && languages[languageIndex] == "en") action.value.uppercase() else action.value
                connection.commitText(value, 1)
                if (emoji && (action.value.any { Character.isSurrogate(it) } || action.value.contains('\uFE0F'))) {
                    KeyboardPreferences.recordEmoji(this, action.value)
                }
                if (shifted) shifted = false
            }
            KeyAction.Space -> connection.commitText(" ", 1)
            KeyAction.Delete -> deletePreviousCodePoint()
            KeyAction.Enter -> {
                val info = currentInputEditorInfo
                val imeAction = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                if (imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
                    connection.performEditorAction(imeAction)
                } else {
                    connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                    connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                }
            }
            KeyAction.Shift -> shifted = !shifted
            KeyAction.Language -> {
                languageIndex = (languageIndex + 1) % languages.size
                KeyboardPreferences.setLanguage(this, languages[languageIndex])
                emoji = false
            }
            KeyAction.Symbols -> {
                symbols = !symbols
                emoji = false
            }
            KeyAction.Letters -> {
                symbols = false
                emoji = false
            }
            KeyAction.Emoji -> {
                emoji = !emoji
                if (emoji) symbols = false
            }
            is KeyAction.EmojiCategory -> keyboardView?.setEmojiCategory(action.index)
            is KeyAction.EmojiPage -> keyboardView?.moveEmojiPage(action.delta)
        }
        keyboardView?.setState(languages[languageIndex], symbols, emoji, shifted)
    }

    private fun deletePreviousCodePoint() {
        val connection = currentInputConnection ?: return
        val before = connection.getTextBeforeCursor(32, 0)
        val deleteCount = UnicodeText.previousGraphemeLength(before)
        if (deleteCount == 0) {
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        } else {
            connection.deleteSurroundingText(deleteCount, 0)
        }
    }
}
