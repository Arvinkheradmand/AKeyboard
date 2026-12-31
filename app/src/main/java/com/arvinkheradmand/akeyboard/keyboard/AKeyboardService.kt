package com.arvinkheradmand.akeyboard.keyboard

import android.Manifest
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import com.arvinkheradmand.akeyboard.models.TinyAsrCatalog
import com.arvinkheradmand.akeyboard.speech.OfflineSpeechController
import java.io.File

class AKeyboardService : InputMethodService() {
    private var keyboardView: KeyboardCanvasView? = null
    private val languages = listOf("en", "fa", "ar")
    private var languageIndex = 0
    private var symbols = false
    private var emoji = false
    private var shifted = false
    private var dictationActive = false
    private var speechController: OfflineSpeechController? = null

    override fun onCreate() {
        super.onCreate()
        val saved = KeyboardPreferences.language(this)
        languageIndex = languages.indexOf(saved).takeIf { it >= 0 } ?: 0
        speechController = OfflineSpeechController(this, object : OfflineSpeechController.Listener {
            override fun onState(message: String) {
                if (message == "Listening offline")
                    Toast.makeText(this@AKeyboardService, message, Toast.LENGTH_SHORT).show()
                if (message == "Dictation stopped") dictationActive = false
            }
            override fun onPartial(text: String) {}
            override fun onFinal(text: String) {
                if (text.isNotBlank()) currentInputConnection?.commitText(text, 1)
                dictationActive = false
            }
            override fun onLanguagesAvailable(languageCodes: List<String>) {}
            override fun onError(message: String) {
                dictationActive = false
                Toast.makeText(this@AKeyboardService, message, Toast.LENGTH_LONG).show()
            }
        })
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

    override fun onFinishInputView(finishingInput: Boolean) {
        speechController?.stop()
        dictationActive = false
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        speechController?.close()
        speechController = null
        super.onDestroy()
    }

    private fun handle(action: KeyAction) {
        val connection = currentInputConnection ?: return
        when (action) {
            is KeyAction.Text -> {
                val value = if (shifted && languages[languageIndex] == "en") action.value.uppercase() else action.value
                connection.commitText(value, 1)
                if (emoji && (action.value.any { Character.isSurrogate(it) } || action.value.contains('\uFE0F')))
                    KeyboardPreferences.recordEmoji(this, action.value)
                if (shifted) shifted = false
            }
            KeyAction.Space -> connection.commitText(" ", 1)
            KeyAction.Delete -> deletePreviousCodePoint()
            KeyAction.Enter -> {
                val info = currentInputEditorInfo
                val imeAction = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                if (imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED)
                    connection.performEditorAction(imeAction)
                else {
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
            KeyAction.Symbols -> { symbols = !symbols; emoji = false }
            KeyAction.Letters -> { symbols = false; emoji = false }
            KeyAction.Emoji -> { emoji = !emoji; if (emoji) symbols = false }
            KeyAction.Dictation -> toggleDictation()
            is KeyAction.EmojiCategory -> keyboardView?.setEmojiCategory(action.index)
            is KeyAction.EmojiPage -> keyboardView?.moveEmojiPage(action.delta)
        }
        keyboardView?.setState(languages[languageIndex], symbols, emoji, shifted)
    }

    private fun toggleDictation() {
        if (dictationActive) {
            speechController?.stop()
            dictationActive = false
            return
        }
        if (android.os.Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Enable microphone permission in AKeyboard settings first", Toast.LENGTH_LONG).show()
            return
        }
        val language = languages[languageIndex]
        val pack = TinyAsrCatalog.packForLanguage(language)
        if (pack == null) {
            Toast.makeText(this, "No speech model supports this language", Toast.LENGTH_LONG).show()
            return
        }
        val modelDirectory = File(filesDir, "models")
        val asr = File(modelDirectory, pack.installedFileName)
        val vad = File(modelDirectory, "silero_vad.onnx")
        val lid = File(modelDirectory, "tinylid.bin").takeIf { it.isFile }
        if (!asr.isFile || !vad.isFile) {
            Toast.makeText(this, "Download the matching speech model and VAD in AKeyboard settings", Toast.LENGTH_LONG).show()
            return
        }
        dictationActive = true
        try {
            speechController?.loadModels(asr, vad, lid) { loaded ->
                if (!loaded) {
                    dictationActive = false
                } else if (lid != null) {
                    speechController?.start(null, pack.languageCodes)
                } else {
                    speechController?.start(language, emptyList())
                }
            }
        } catch (error: LinkageError) {
            dictationActive = false
            Toast.makeText(this, "Offline speech engine is not available in this build", Toast.LENGTH_LONG).show()
        }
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
