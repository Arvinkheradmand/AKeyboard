package com.arvinkheradmand.akeyboard.keyboard

import android.Manifest
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.View
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import com.arvinkheradmand.akeyboard.models.TinyAsrCatalog
import com.arvinkheradmand.akeyboard.speech.OfflineSpeechController
import java.io.File
import android.content.ClipDescription
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.inputmethod.InputConnection
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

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
    private val clipboardStore by lazy { ClipboardHistoryStore(this) }
    private val clipboardSearchExecutor = Executors.newSingleThreadExecutor()
    private val clipboardMainHandler = Handler(Looper.getMainLooper())
    private var clipboardSearchGeneration = 0
    private var clipboardSearchRunnable: Runnable? = null
    private var codeOrStructuredField = false
    private var codeField = false
    private var composingWord = ""
    private var previousWord = ""
    private var spellCheckerSession: android.view.textservice.SpellCheckerSession? = null
    private val sessionNextWords = LinkedHashMap<String, LinkedHashMap<String, Int>>()
    private val spellCheckerListener = object : android.view.textservice.SpellCheckerSession.SpellCheckerSessionListener {
        override fun onGetSuggestions(results: Array<android.view.textservice.SuggestionsInfo>) {
            if (sensitiveField || codeField || composingWord.isBlank()) return
            val candidates = results.flatMap { info ->
                (0 until info.suggestionsCount).mapNotNull { index -> info.getSuggestionAt(index) }
            }.distinct().take(3)
            val merged = (currentSuggestions() + candidates).distinct().take(3)
            if (merged.isNotEmpty()) keyboardView?.setSuggestions(merged)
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
        ClipboardCleanupJobService.schedule(this)
        clipboardStore.cleanup()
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

    override fun onWindowShown() {
        super.onWindowShown()
        configureKeyboardWindow()
    }

    private fun configureKeyboardWindow() {
        val dialogWindow = window?.window ?: return
        val glass = KeyboardPreferences.keyboardTheme(this) == "glass"
        dialogWindow.setFormat(PixelFormat.TRANSLUCENT)
        dialogWindow.setBackgroundDrawable(GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            cornerRadius = 27f * resources.displayMetrics.density
        })
        dialogWindow.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        val blurEnabled = android.os.Build.VERSION.SDK_INT >= 31 &&
            (getSystemService(WINDOW_SERVICE) as android.view.WindowManager).isCrossWindowBlurEnabled
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            dialogWindow.setBackgroundBlurRadius(
                if (glass && blurEnabled) (22f * resources.displayMetrics.density).toInt() else 0
            )
        }
        keyboardView?.setBlurAvailable(glass && blurEnabled)
    }

    override fun onCreateInputView(): View {
        keyboardView = KeyboardCanvasView(this) { action -> handle(action) }.also { view ->
            view.setOnApplyWindowInsetsListener { target, insets ->
                val bottomInset = if (android.os.Build.VERSION.SDK_INT >= 30) {
                    insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom
                } else {
                    @Suppress("DEPRECATION")
                    insets.systemWindowInsetBottom
                }
                view.setNavigationInsetBottom(bottomInset)
                insets
            }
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
        codeField = isCodeField(info)
        codeOrStructuredField = isCodeOrStructuredField(info)
        if (!sensitiveField && KeyboardPreferences.clipboardEnabled(this))
            clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
        if (sensitiveField) {
            discardDictationResult = true
            speechController?.stop()
            dictationActive = false
        }
        if (!KeyboardPreferences.clipboardEnabled(this)) clipboardStore.clear()
        else {
            clipboardStore.cleanup()
            if (!sensitiveField) captureClipboard()
        }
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
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        clipboardSearchRunnable?.let(clipboardMainHandler::removeCallbacks)
        clipboardSearchExecutor.shutdownNow()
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

    /**
     * Android has no universal code-editor input type. Prefer explicit editor hints or
     * known IDE/terminal package identifiers, then use a conservative source-code
     * context heuristic while the user types. Ordinary multiline chat fields stay normal.
     */
    private fun isCodeField(info: EditorInfo?): Boolean {
        if (info == null) return false
        val hints = info.privateImeOptions.orEmpty().lowercase(Locale.ROOT)
        val packageName = info.packageName.orEmpty().lowercase(Locale.ROOT)
        return listOf("code", "terminal", "programming").any { it in hints } ||
            listOf("termux", "acode", "spck", "droidedit", "anwriter", "quickedit", "ide.").any { it in packageName }
    }

    private fun isCodeOrStructuredField(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val structuredVariation = variation == InputType.TYPE_TEXT_VARIATION_URI ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_FILTER
        val privateHints = info.privateImeOptions.orEmpty().lowercase(Locale.ROOT)
        return isCodeField(info) || structuredVariation || "noautocorrect" in privateHints
    }

    private fun looksLikeSourceCode(value: String): Boolean {
        if (value.length < 5) return false
        return Regex("""\b(fun|class|const|let|var|def|return|import|package|public|private|override)\b|[{};]|=>|::""")
            .containsMatchIn(value)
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
                    val correction = if (KeyboardPreferences.autocorrectEnabled(this) && !codeOrStructuredField && !codeField)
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
            KeyAction.ThemeCycle -> {
                val themes = listOf("glass", "white", "black", "color")
                val current = KeyboardPreferences.keyboardTheme(this)
                val next = themes[(themes.indexOf(current).coerceAtLeast(-1) + 1) % themes.size]
                KeyboardPreferences.setKeyboardTheme(this, next)
                keyboardView?.refreshPreferences()
                configureKeyboardWindow()
            }
            is KeyAction.EmojiCategory -> keyboardView?.setEmojiCategory(action.index)
            is KeyAction.EmojiPage -> keyboardView?.moveEmojiPage(action.delta)
        }
        keyboardView?.setState(currentLanguage, symbols, emoji, shifted)
        refreshSuggestions()
        if (KeyboardPreferences.soundEnabled(this)) keyboardView?.playSoundEffect(android.view.SoundEffectConstants.CLICK)
        if (emojiSearchMode) keyboardView?.setEmojiSearchQuery(emojiSearchQuery)
    }

    private fun updateComposingState(inserted: String) {
        if (!codeField) {
            val context = currentInputConnection?.getTextBeforeCursor(240, 0)?.toString().orEmpty()
            if (looksLikeSourceCode(context + inserted)) {
                codeField = true
                codeOrStructuredField = true
            }
        }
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
        val base = if (codeField) TypingEngine.codeSuggestions(composingWord)
            else TypingEngine.suggestions(composingWord, previousWord, tag)
        val learnedNext = if (!codeField && composingWord.isBlank() && KeyboardPreferences.personalizedPredictionsEnabled(this)) {
            sessionNextWords[previousWord]?.entries?.sortedByDescending { it.value }?.map { it.key }?.take(3).orEmpty()
        } else emptyList()
        return (base + learnedNext).distinct().take(3)
    }

    private fun refreshSuggestions() {
        val local = currentSuggestions()
        keyboardView?.setSuggestions(local)
        if (local.size < 3 && composingWord.isNotBlank() && !codeField) {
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
        val description = clip.description
        val markedSensitive = android.os.Build.VERSION.SDK_INT >= 24 && description.extras?.getBoolean("android.content.extra.IS_SENSITIVE", false) == true
        if (markedSensitive) return
        for (i in 0 until clip.itemCount) {
            val value = try { clip.getItemAt(i).coerceToText(this)?.toString() } catch (_: RuntimeException) { null }
            if (!value.isNullOrEmpty()) clipboardStore.save(value)
        }
    }

    private fun showClipboardHistory() {
        if (sensitiveField || !KeyboardPreferences.clipboardEnabled(this)) return
        clipboardStore.cleanup()

        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(4))
        }
        val search = EditText(this).apply {
            hint = getString(com.arvinkheradmand.akeyboard.R.string.clipboard_search)
            setSingleLine(true)
            setTextSize(15f)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val list = ListView(this)
        root.addView(search, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ))
        root.addView(list, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(390)
        ))

        val entries = mutableListOf<ClipboardHistoryStore.Entry>()
        val rows = mutableListOf<String>()
        val adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, rows) {
            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                val view = (convertView as? TextView) ?: TextView(this@AKeyboardService).apply {
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    setTextSize(14f)
                    maxLines = 3
                    ellipsize = android.text.TextUtils.TruncateAt.END
                }
                view.text = getItem(position)
                return view
            }
        }
        list.adapter = adapter

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle(com.arvinkheradmand.akeyboard.R.string.clipboard_history)
            .setView(root)
            .setNegativeButton(android.R.string.cancel, null)
            .setNeutralButton(com.arvinkheradmand.akeyboard.R.string.clipboard_clear_all, null)
            .create()

        fun render(query: String) {
            clipboardSearchRunnable?.let(clipboardMainHandler::removeCallbacks)
            val generation = ++clipboardSearchGeneration
            val task = Runnable {
                clipboardSearchExecutor.execute {
                    val found = clipboardStore.entries(query)
                    clipboardMainHandler.post {
                        if (generation != clipboardSearchGeneration || !dialog.isShowing) return@post
                        entries.clear()
                        entries.addAll(found)
                        rows.clear()
                        rows.addAll(found.map { entry ->
                            val preview = entry.preview.ifBlank { getString(com.arvinkheradmand.akeyboard.R.string.clipboard_empty_item) }
                            preview + "\n" + getString(
                                com.arvinkheradmand.akeyboard.R.string.clipboard_item_details,
                                entry.characterCount,
                                android.text.format.DateFormat.getTimeFormat(this).format(Date(entry.createdAt))
                            )
                        })
                        adapter.notifyDataSetChanged()
                    }
                }
            }
            clipboardSearchRunnable = task
            clipboardMainHandler.postDelayed(task, 180L)
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { render(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        list.setOnItemClickListener { _, _, position, _ ->
            val selected = entries.getOrNull(position) ?: return@setOnItemClickListener
            clipboardSearchExecutor.execute {
                val fullText = clipboardStore.read(selected.id)
                clipboardMainHandler.post {
                    if (fullText == null || !dialog.isShowing) return@post
                    val codeLike = fullText.contains('\n') || fullText.contains('{') || fullText.contains("=>")
                    val content = TextView(this).apply {
                        text = fullText
                        textSize = 14f
                        typeface = if (codeLike) android.graphics.Typeface.MONOSPACE else android.graphics.Typeface.DEFAULT
                        setTextIsSelectable(true)
                        setPadding(dp(16), dp(12), dp(16), dp(12))
                    }
                    val scroll = ScrollView(this).apply { addView(content) }
                    android.app.AlertDialog.Builder(this)
                        .setTitle(com.arvinkheradmand.akeyboard.R.string.clipboard_preview)
                        .setView(scroll)
                        .setPositiveButton(com.arvinkheradmand.akeyboard.R.string.clipboard_paste) { _, _ ->
                            currentInputConnection?.commitText(fullText, 1)
                            composingWord = ""
                            refreshSuggestions()
                        }
                        .setNeutralButton(com.arvinkheradmand.akeyboard.R.string.clipboard_copy) { _, _ ->
                            val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("AKeyboard", fullText))
                        }
                        .setNegativeButton(android.R.string.cancel, null)
                        .show()
                }
            }
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            val selected = entries.getOrNull(position) ?: return@setOnItemLongClickListener true
            android.app.AlertDialog.Builder(this)
                .setMessage(com.arvinkheradmand.akeyboard.R.string.clipboard_delete_confirm)
                .setPositiveButton(com.arvinkheradmand.akeyboard.R.string.clipboard_delete) { _, _ ->
                    clipboardStore.delete(selected.id)
                    render(search.text.toString())
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            true
        }

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                android.app.AlertDialog.Builder(this)
                    .setMessage(com.arvinkheradmand.akeyboard.R.string.clipboard_clear_confirm)
                    .setPositiveButton(com.arvinkheradmand.akeyboard.R.string.clipboard_clear_all) { _, _ ->
                        clipboardStore.clear()
                        render("")
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }
        dialog.setOnDismissListener {
            clipboardSearchRunnable?.let(clipboardMainHandler::removeCallbacks)
            clipboardSearchGeneration++
        }
        dialog.show()
        render("")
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
        if (automaticLanguage && lid == null) {
            Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.speech_lid_missing), Toast.LENGTH_LONG).show()
            return
        }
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
                } else if (automaticLanguage) {
                    if (lid != null && speechController?.hasLanguageIdentifier() == true) {
                        speechController?.start(null, pack.languageCodes)
                    } else {
                        dictationActive = false
                        keyboardView?.setDictationActive(false)
                        Toast.makeText(this, getString(com.arvinkheradmand.akeyboard.R.string.speech_lid_missing), Toast.LENGTH_LONG).show()
                    }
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
