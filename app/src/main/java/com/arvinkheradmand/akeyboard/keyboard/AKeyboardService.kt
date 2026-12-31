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

    override fun onCreateInputView(): View {
        keyboardView = KeyboardCanvasView(this) { action -> handle(action) }
        return keyboardView!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        symbols = false
        emoji = false
        keyboardView?.setState(languages[languageIndex], symbols, emoji, shifted)
    }

    private fun handle(action: KeyAction) {
        val connection = currentInputConnection ?: return
        when (action) {
            is KeyAction.Text -> {
                val value = if (shifted && languages[languageIndex] == "en") action.value.uppercase() else action.value
                connection.commitText(value, 1)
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
            KeyAction.Language -> languageIndex = (languageIndex + 1) % languages.size
            KeyAction.Symbols -> symbols = !symbols
            KeyAction.Letters -> symbols = false
            KeyAction.Emoji -> emoji = !emoji
        }
        keyboardView?.setState(languages[languageIndex], symbols, emoji, shifted)
    }

    private fun deletePreviousCodePoint() {
        val connection = currentInputConnection ?: return
        val before = connection.getTextBeforeCursor(2, 0)
        if (before.isNullOrEmpty()) {
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
            return
        }
        val length = before.length
        val deleteCount = if (length >= 2 && Character.isHighSurrogate(before[length - 2]) &&
            Character.isLowSurrogate(before[length - 1])) 2 else 1
        connection.deleteSurroundingText(deleteCount, 0)
    }
}
