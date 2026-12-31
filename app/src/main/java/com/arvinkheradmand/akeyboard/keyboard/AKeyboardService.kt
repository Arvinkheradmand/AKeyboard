package com.arvinkheradmand.akeyboard.keyboard

import android.Manifest
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.text.InputType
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
    private var emojiSearchMode = false
    private var emojiSearchQuery = ""
    private var shifted = false
    private var dictationActive = false
    private var sensitiveField = false
    private var discardDictationResult = false
    private var speechController: OfflineSpeechController? = null

    override fun onCreate() {
        super.onCreate()
        val saved = KeyboardPreferences.language(this)
        languageIndex = languages.indexOf(saved).takeIf { it >= 0 } ?: 0
        speechController = OfflineSpeechController(this, object : OfflineSpeechController.Listener {
            override fun onState(message: String) {
                if (message == "Listening offline")
                    Toast.makeText(this@AKeyboardService, getString(com.arvinkheradmand.akeyboard.R.string.dictation_listening), Toast.LENGTH_SHORT).show()
                if (message == "Dictation stopped") dictationActive = false
            }
            override fun onPartial(text: String) {
                if (!sensitiveField && !discardDictationResult && text.isNotBlank()) currentInputConnection?.setComposingText(text, 1)
            }
            override fun onFinal(text: String) {
                if (!sensitiveField && !discardDictationResult) {
                    if (text.isNotBlank()) currentInputConnection?.commitText(text, 1)
                    else currentInputConnection?.finishComposingText()
                }
                dictationActive = false
            }
            override fun onLanguagesAvailable(languageCodes: List<String>) {}
            override fun onError(message: String) {
                if (!discardDictationResult && !sensitiveField) currentInputConnection?.finishComposingText()
                dictationActive = false
                Toast.makeText(this@AKeyboardService, getString(com.arvinkheradmand.akeyboard.R.string.dictation_error), Toast.LENGTH_LONG).show()
            }
        })
    }

    override fun onCreateInputView(): View {
        keyboardView = KeyboardCanvasView(this) { action -> handle(action) }.also { view ->
            view.setDictationEnabled(!sensitiveField)
            view.setState(languages[languageIndex], symbols, emoji, shifted)
        }
        return keyboardView!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        sensitiveField = isSensitiveField(info)
        if (sensitiveField) {
            discardDictationResult = true
            speechController?.stop()
            dictationActive = false
        }
        languageIndex = languages.indexOf(KeyboardPreferences.language(this)).takeIf { it >= 0 } ?: languageIndex
        symbols = false
        emoji = false
        emojiSearchMode = false
        emojiSearchQuery = ""
        shifted = false
        keyboardView?.setEmojiSearchMode(false)
        keyboardView?.setDictationEnabled(!sensitiveField)
        keyboardView?.setState(languages[languageIndex], symbols, emoji, shifted)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        discardDictationResult = true
        speechController?.stop()
        currentInputConnection?.finishComposingText()
        dictationActive = false
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        speechController?.close()
        speechController = null
        super.onDestroy()
    }

    private fun isSensitiveField(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (inputClass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    private fun handle(action: KeyAction) {
        val connection = currentInputConnection ?: return
        when (action) {
            is KeyAction.Text -> {
                if (emojiSearchMode) {
                    emojiSearchQuery = (emojiSearchQuery + action.value).take(48)
                    keyboardView?.setEmojiSearchQuery(emojiSearchQuery)
                    return
                }
                val value = if (shifted && languages[languageIndex] == "en") action.value.uppercase() else action.value
                connection.commitText(value, 1)
                if (emoji && (action.value.any { Character.isSurrogate(it) } || action.value.contains('\uFE0F')))
                    KeyboardPreferences.recordEmoji(this, action.value)
                if (shifted) shifted = false
            }
            is KeyAction.EmojiInsert -> {
                connection.commitText(action.value, 1)
                KeyboardPreferences.recordEmoji(this, action.value)
            }
            KeyAction.Space -> {
                if (emojiSearchMode) {
                    emojiSearchQuery = (emojiSearchQuery + " ").take(48)
                    keyboardView?.setEmojiSearchQuery(emojiSearchQuery)
                } else connection.commitText(" ", 1)
            }
            KeyAction.Delete -> {
                if (emojiSearchMode) {
                    if (emojiSearchQuery.isNotEmpty()) {
                        val end = emojiSearchQuery.offsetByCodePoints(emojiSearchQuery.length, -1)
                        emojiSearchQuery = emojiSearchQuery.substring(0, end)
                        keyboardView?.setEmojiSearchQuery(emojiSearchQuery)
                    }
                } else deletePreviousGrapheme()
            }
            KeyAction.Enter -> {
                if (emojiSearchMode) {
                    emojiSearchMode = false
                    emojiSearchQuery = ""
                    keyboardView?.setEmojiSearchMode(false)
                    return
                }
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
                if (!emojiSearchMode) emoji = false
            }
            KeyAction.Symbols -> { symbols = !symbols; emoji = false }
            KeyAction.Letters -> { symbols = false; emoji = false }
            KeyAction.Emoji -> {
                emoji = !emoji
                emojiSearchMode = false
                emojiSearchQuery = ""
                keyboardView?.setEmojiSearchMode(false)
                if (emoji) symbols = false
            }
            KeyAction.EmojiSearch -> {
                emojiSearchMode = !emojiSearchMode
                emojiSearchQuery = ""
                keyboardView?.setEmojiSearchMode(emojiSearchMode)
            }
            KeyAction.Dictation -> toggleDictation()
            is KeyAction.EmojiCategory -> keyboardView?.setEmojiCategory(action.index)
            is KeyAction.EmojiPage -> keyboardView?.moveEmojiPage(action.delta)
        }
        keyboardView?.setState(languages[languageIndex], symbols, emoji, shifted)
        if (emojiSearchMode) keyboardView?.setEmojiSearchQuery(emojiSearchQuery)
    }

    private fun toggleDictation() {
        if (sensitiveField) return
        if (android.os.Build.SUPPORTED_ABIS.firstOrNull() == "armeabi-v7a" && !hasArmv7Neon()) {
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.speech_engine_unavailable), Toast.LENGTH_LONG).show()
            return
        }
        if (dictationActive) {
            discardDictationResult = false
            speechController?.stop()
            dictationActive = false
            return
        }
        if (speechController?.isCapturing() == true) {
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.dictation_error), Toast.LENGTH_SHORT).show()
            return
        }
        if (android.os.Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.dictation_permission_required), Toast.LENGTH_LONG).show()
            return
        }
        val language = languages[languageIndex]
        val pack = TinyAsrCatalog.packForLanguage(language)
        if (pack == null) {
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.speech_model_not_available), Toast.LENGTH_LONG).show()
            return
        }
        val modelDirectory = File(filesDir, "models")
        val asr = File(modelDirectory, pack.installedFileName)
        val vad = File(modelDirectory, "silero_vad.onnx")
        val lid = File(modelDirectory, "tinylid.bin").takeIf { it.isFile }
        if (!asr.isFile || !vad.isFile) {
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.speech_model_missing), Toast.LENGTH_LONG).show()
            return
        }
        discardDictationResult = false
        dictationActive = true
        try {
            speechController?.loadModels(asr, vad, lid) { loaded ->
                if (discardDictationResult || sensitiveField || !loaded) {
                    dictationActive = false
                } else if (lid != null && speechController?.hasLanguageIdentifier() == true) {
                    speechController?.start(null, pack.languageCodes)
                } else {
                    speechController?.start(language, emptyList())
                }
            }
        } catch (_: LinkageError) {
            dictationActive = false
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.speech_engine_unavailable), Toast.LENGTH_LONG).show()
        }
    }

    private fun hasArmv7Neon(): Boolean = try {
        File("/proc/cpuinfo").useLines { lines ->
            lines.any { line ->
                line.substringBefore(':').trim().equals("Features", ignoreCase = true) &&
                    line.substringAfter(':').split(Regex("\\s+")).any { it.equals("neon", ignoreCase = true) }
            }
        }
    } catch (_: Exception) {
        false
    }

    private fun deletePreviousGrapheme() {
        val connection = currentInputConnection ?: return
        val before = connection.getTextBeforeCursor(64, 0)
        val deleteCount = UnicodeText.previousGraphemeLength(before)
        if (deleteCount == 0) {
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        } else {
            connection.deleteSurroundingText(deleteCount, 0)
        }
    }
}
