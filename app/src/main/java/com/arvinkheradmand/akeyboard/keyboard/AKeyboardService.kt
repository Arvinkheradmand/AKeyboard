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
    private var currentLanguage = "en"
    private var symbols = false
    private var emoji = false
    private var emojiSearchMode = false
    private var emojiSearchQuery = ""
    private var shifted = false
    private var dictationActive = false
    private var sensitiveField = false
    private var discardDictationResult = false
    private var speechController: OfflineSpeechController? = null
    private val clipboardHistory = ArrayDeque<String>()
    private var composingWord = ""
    private var previousWord = ""
    private var spellCheckerSession: android.view.textservice.SpellCheckerSession? = null
    private val sessionNextWords = LinkedHashMap<String, LinkedHashMap<String, Int>>()
    private val spellCheckerListener = object : android.view.textservice.SpellCheckerSession.SpellCheckerSessionListener {
        override fun onGetSuggestions(results: Array<android.view.textservice.SuggestionsInfo>) {
            if (sensitiveField || composingWord.isBlank()) return
            val candidates = results.flatMap { info ->
                (0 until info.suggestionsCount).mapNotNull { index -> info.getSuggestionAt(index) }
            }.distinct().take(3)
            if (candidates.isNotEmpty() && currentSuggestions().isEmpty()) keyboardView?.setSuggestions(candidates)
        }
        override fun onGetSentenceSuggestions(results: Array<android.view.textservice.SentenceSuggestionsInfo>) = Unit
    }
    private var clipboardManager: android.content.ClipboardManager? = null
    private val clipboardListener = android.content.ClipboardManager.OnPrimaryClipChangedListener {
        captureClipboard()
    }

    override fun onCreate() {
        super.onCreate()
        currentLanguage = KeyboardPreferences.language(this)
        speechController = OfflineSpeechController(this, object : OfflineSpeechController.Listener {
            override fun onState(message: String) {
                if (message == "Listening offline")
                    Toast.makeText(this@AKeyboardService, getString(com.arvinkheradmand.akeyboard.R.string.dictation_listening), Toast.LENGTH_SHORT).show()
                if (message == "Dictation stopped") {
                    dictationActive = false
                    keyboardView?.setDictationActive(false)
                }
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
                keyboardView?.setDictationActive(false)
            }
            override fun onLanguagesAvailable(languageCodes: List<String>) {}
            override fun onError(message: String) {
                if (!discardDictationResult && !sensitiveField) currentInputConnection?.finishComposingText()
                dictationActive = false
                keyboardView?.setDictationActive(false)
                Toast.makeText(this@AKeyboardService, getString(com.arvinkheradmand.akeyboard.R.string.dictation_error), Toast.LENGTH_LONG).show()
            }
        })
    }

    override fun onCreateInputView(): View {
        keyboardView = KeyboardCanvasView(this) { action -> handle(action) }.also { view ->
            view.setSuggestions(currentSuggestions())
            view.setClipboardEnabled(!sensitiveField && KeyboardPreferences.clipboardEnabled(this))
            view.setDictationEnabled(!sensitiveField && KeyboardPreferences.dictationEnabled(this))
            view.setDictationActive(dictationActive)
            view.setState(currentLanguage, symbols, emoji, shifted)
        }
        return keyboardView!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        clipboardManager = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        sensitiveField = isSensitiveField(info)
        if (!sensitiveField && KeyboardPreferences.clipboardEnabled(this))
            clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
        if (sensitiveField) {
            discardDictationResult = true
            speechController?.stop()
            dictationActive = false
        }
        if (!KeyboardPreferences.clipboardEnabled(this) || sensitiveField) clipboardHistory.clear()
        currentLanguage = KeyboardPreferences.language(this)
        openSpellChecker()
        symbols = false
        emoji = false
        emojiSearchMode = false
        emojiSearchQuery = ""
        shifted = false
        composingWord = ""
        previousWord = ""
        if (!KeyboardPreferences.personalizedPredictionsEnabled(this)) sessionNextWords.clear()
        keyboardView?.refreshPreferences()
        keyboardView?.setEmojiSearchMode(false)
        keyboardView?.setDictationEnabled(!sensitiveField && KeyboardPreferences.dictationEnabled(this))
        keyboardView?.setClipboardEnabled(!sensitiveField && KeyboardPreferences.clipboardEnabled(this))
        keyboardView?.setDictationActive(dictationActive)
        keyboardView?.setState(currentLanguage, symbols, emoji, shifted)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        spellCheckerSession?.close()
        spellCheckerSession = null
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
                connection.commitText(action.value, 1)
                if (!sensitiveField) updateComposingState(action.value)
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
                } else {
                    val correction = if (KeyboardPreferences.autocorrectEnabled(this))
                        TypingEngine.autocorrect(composingWord, KeyboardLanguageCatalog.find(currentLanguage)?.languageTag ?: "en")
                    else null
                    if (correction != null) {
                        connection.deleteSurroundingText(composingWord.length, 0)
                        connection.commitText(correction + " ", 1)
                    } else connection.commitText(" ", 1)
                    if (!sensitiveField && composingWord.isNotBlank()) {
                        if (KeyboardPreferences.personalizedPredictionsEnabled(this) && previousWord.isNotBlank()) {
                            val counts = sessionNextWords.getOrPut(previousWord) { LinkedHashMap() }
                            counts[composingWord] = (counts[composingWord] ?: 0) + 1
                        } else if (!KeyboardPreferences.personalizedPredictionsEnabled(this)) {
                            sessionNextWords.clear()
                        }
                        previousWord = composingWord
                    }
                    composingWord = ""
                    refreshSuggestions()
                }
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
            is KeyAction.Suggestion -> {
                connection.deleteSurroundingText(composingWord.length, 0)
                connection.commitText(action.value, 1)
                previousWord = action.value
                composingWord = ""
                refreshSuggestions()
            }
            is KeyAction.Swipe -> {
                val candidate = TypingEngine.swipeCandidate(action.trace, KeyboardLanguageCatalog.find(currentLanguage)?.languageTag ?: "en")
                if (candidate != null) {
                    connection.commitText(candidate + " ", 1)
                    previousWord = candidate
                    composingWord = ""
                    refreshSuggestions()
                }
            }
            KeyAction.Clipboard -> showClipboardHistory()
            is KeyAction.ClipboardInsert -> {
                connection.commitText(action.value, 1)
                composingWord = ""
                refreshSuggestions()
            }
            KeyAction.CursorLeft -> {
                connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
                connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT))
            }
            KeyAction.CursorRight -> {
                connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
                connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT))
            }
            KeyAction.Shift -> shifted = !shifted
            KeyAction.Language -> {
                currentLanguage = KeyboardPreferences.nextLanguage(this)
                openSpellChecker()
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
        keyboardView?.setState(currentLanguage, symbols, emoji, shifted)
        refreshSuggestions()
        if (KeyboardPreferences.soundEnabled(this)) keyboardView?.playSoundEffect(android.view.SoundEffectConstants.CLICK)
        if (emojiSearchMode) keyboardView?.setEmojiSearchQuery(emojiSearchQuery)
    }

    private fun updateComposingState(inserted: String) {
        if (inserted.any { it.isWhitespace() || it in ".,!?;:،؛؟" }) {
            val parts = inserted.split(Regex("[\\s.,!?;:،؛؟]+"))
            if (parts.size > 1 && parts.first().isNotBlank()) previousWord = parts.first()
            composingWord = parts.last()
        } else if (inserted.length == 1 && inserted[0].isLetterOrDigit()) {
            composingWord = (composingWord + inserted).takeLast(40)
        } else if (inserted.length > 1) composingWord = inserted.takeLast(40)
        refreshSuggestions()
    }

    private fun currentSuggestions(): List<String> {
        if (!KeyboardPreferences.suggestionsEnabled(this) || sensitiveField || emoji || symbols) return emptyList()
        val tag = KeyboardLanguageCatalog.find(currentLanguage)?.languageTag ?: "en"
        val learnedNext = if (composingWord.isBlank() && KeyboardPreferences.personalizedPredictionsEnabled(this)) {
            sessionNextWords[previousWord]?.entries?.sortedByDescending { it.value }?.map { it.key }?.take(3).orEmpty()
        } else emptyList()
        return (TypingEngine.suggestions(composingWord, previousWord, tag) + learnedNext).distinct().take(3)
    }

    private fun refreshSuggestions() {
        val local = currentSuggestions()
        keyboardView?.setSuggestions(local)
        if (local.isEmpty() && composingWord.isNotBlank()) {
            try {
                spellCheckerSession?.getSuggestions(android.view.textservice.TextInfo(composingWord), 3)
            } catch (_: RuntimeException) { }
        }
    }

    private fun openSpellChecker() {
        spellCheckerSession?.close()
        spellCheckerSession = null
        if (sensitiveField) return
        val tag = KeyboardLanguageCatalog.find(currentLanguage)?.languageTag ?: "en"
        try {
            val manager = getSystemService(TEXT_SERVICES_MANAGER_SERVICE) as android.view.textservice.TextServicesManager
            spellCheckerSession = manager.newSpellCheckerSession(
                null, java.util.Locale.forLanguageTag(tag), spellCheckerListener, true
            )
        } catch (_: RuntimeException) { spellCheckerSession = null }
    }

    private fun captureClipboard() {
        if (sensitiveField || !KeyboardPreferences.clipboardEnabled(this)) return
        val clip = clipboardManager?.primaryClip ?: return
        for (i in 0 until clip.itemCount) {
            val value = clip.getItemAt(i).coerceToText(this)?.toString()?.trim().orEmpty()
            if (value.isNotEmpty() && value.length <= 4000) {
                clipboardHistory.remove(value)
                clipboardHistory.addFirst(value)
            }
        }
        while (clipboardHistory.size > 12) clipboardHistory.removeLast()
    }

    private fun showClipboardHistory() {
        if (sensitiveField || !KeyboardPreferences.clipboardEnabled(this)) return
        val manager = clipboardManager ?: (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager)
        manager.primaryClip?.let { clip ->
            for (i in 0 until clip.itemCount) {
                val value = clip.getItemAt(i).coerceToText(this)?.toString()?.trim().orEmpty()
                if (value.isNotEmpty() && value.length <= 4000) {
                    clipboardHistory.remove(value)
                    clipboardHistory.addFirst(value)
                }
            }
        }
        while (clipboardHistory.size > 12) clipboardHistory.removeLast()
        if (clipboardHistory.isEmpty()) {
            Toast.makeText(this, com.arvinkheradmand.akeyboard.R.string.clipboard_empty, Toast.LENGTH_SHORT).show()
            return
        }
        val items = clipboardHistory.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle(com.arvinkheradmand.akeyboard.R.string.clipboard_history)
            .setItems(items) { _, index -> handle(KeyAction.ClipboardInsert(items[index])) }
            .setNegativeButton(android.R.string.cancel, null).show()
    }

    private fun toggleDictation() {
        if (sensitiveField || !KeyboardPreferences.dictationEnabled(this)) return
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
        val keyboardCode = (KeyboardLanguageCatalog.find(currentLanguage)?.languageTag ?: "en").substringBefore('-')
        val speechPreference = KeyboardPreferences.speechLanguage(this)
        val automaticLanguage = speechPreference == "auto"
        val language = if (speechPreference == "keyboard" || automaticLanguage) keyboardCode
            else speechPreference.substringBefore('-')
        val modelDirectory = File(filesDir, "models")
        val pack = if (automaticLanguage) {
            val compatible = TinyAsrCatalog.speechPacks.filter { keyboardCode in it.languageCodes }
            compatible.firstOrNull { File(modelDirectory, it.installedFileName).isFile }
                ?: compatible.maxByOrNull { it.languageCodes.size }
        } else {
            val compatible = TinyAsrCatalog.speechPacks.filter { language in it.languageCodes }
            compatible.firstOrNull { File(modelDirectory, it.installedFileName).isFile }
                ?: compatible.firstOrNull()
        }
        if (pack == null) {
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.speech_model_not_available), Toast.LENGTH_LONG).show()
            return
        }
        val asr = File(modelDirectory, pack.installedFileName)
        val vad = File(modelDirectory, "silero_vad.onnx")
        val lid = File(modelDirectory, "tinylid.bin").takeIf { it.isFile }
        if (!asr.isFile || !vad.isFile) {
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.speech_model_missing), Toast.LENGTH_LONG).show()
            return
        }
        discardDictationResult = false
        dictationActive = true
        keyboardView?.setDictationActive(true)
        try {
            speechController?.loadModels(asr, vad, lid) { loaded ->
                if (discardDictationResult || sensitiveField || !loaded) {
                    dictationActive = false
                    keyboardView?.setDictationActive(false)
                } else if (automaticLanguage && lid != null && speechController?.hasLanguageIdentifier() == true) {
                    speechController?.start(null, pack.languageCodes)
                } else {
                    speechController?.start(language, emptyList())
                }
            }
        } catch (_: LinkageError) {
            dictationActive = false
            keyboardView?.setDictationActive(false)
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
        if (composingWord.isNotEmpty()) composingWord = composingWord.dropLast(1)
        refreshSuggestions()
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
