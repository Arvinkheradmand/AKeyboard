package com.arvinkheradmand.akeyboard

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.widget.Toast
import com.arvinkheradmand.akeyboard.keyboard.KeyboardPreferences
import com.arvinkheradmand.akeyboard.keyboard.KeyboardLanguageCatalog
import com.arvinkheradmand.akeyboard.models.DownloadCancelledException
import com.arvinkheradmand.akeyboard.models.DownloadControl
import com.arvinkheradmand.akeyboard.models.DownloadPausedException
import com.arvinkheradmand.akeyboard.models.ModelDownloadProgress
import com.arvinkheradmand.akeyboard.models.ModelInstaller
import com.arvinkheradmand.akeyboard.models.ModelPackage
import com.arvinkheradmand.akeyboard.models.TinyAsrCatalog
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.Collections
import java.util.HashSet
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var languageStatus: TextView
    private val main = Handler(Looper.getMainLooper())
    private val downloads = Executors.newFixedThreadPool(2)
    private val sizeLookups = Executors.newFixedThreadPool(4)
    private val installer = ModelInstaller()
    private val controls = ConcurrentHashMap<String, DownloadControl>()
    private val modelStatus = ConcurrentHashMap<String, TextView>()
    private val modelProgress = ConcurrentHashMap<String, ProgressBar>()
    private val modelButtons = ConcurrentHashMap<String, Button>()
    private val cancelButtons = ConcurrentHashMap<String, Button>()
    private val modelSizeLabels = ConcurrentHashMap<String, TextView>()
    private val sizeChecks = Collections.synchronizedSet(HashSet<String>())
    private lateinit var storageStatus: TextView
    private lateinit var speechLanguageStatus: TextView

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        applyAppTypeface(root)
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshStatus()
    }

    override fun onDestroy() {
        controls.values.forEach { it.cancel() }
        downloads.shutdownNow()
        sizeLookups.shutdownNow()
        super.onDestroy()
    }


    private fun applyAppTypeface(view: View) {
        val localeCode = if (android.os.Build.VERSION.SDK_INT >= 24) {
            resources.configuration.locales[0].language
        } else {
            @Suppress("DEPRECATION")
            resources.configuration.locale.language
        }
        if (view is TextView) {
            val style = view.typeface?.style ?: Typeface.NORMAL
            view.typeface = com.arvinkheradmand.akeyboard.keyboard.KeyboardFontResolver
                .forLanguage(this, localeCode, style)
        }
        if (view is android.view.ViewGroup) {
            for (index in 0 until view.childCount) applyAppTypeface(view.getChildAt(index))
        }
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { clipToPadding = false }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(32))
            setBackgroundColor(Color.rgb(242, 244, 248))
        }
        scroll.addView(root)
        root.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.rgb(24, 29, 39))
        })
        root.addView(TextView(this).apply {
            text = getString(R.string.setup_description)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(Color.rgb(91, 99, 112))
            setPadding(0, dp(8), 0, dp(22))
        })

        val setup = section(getString(R.string.setup_title))
        status = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.rgb(75, 83, 96))
            setPadding(0, 0, 0, dp(12))
        }
        setup.addView(status)
        setup.addView(actionButton(getString(R.string.enable_keyboard)) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        setup.addView(actionButton(getString(R.string.choose_keyboard)) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        setup.addView(actionButton(getString(R.string.enable_microphone)) {
            if (android.os.Build.VERSION.SDK_INT >= 23 &&
                checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_MICROPHONE)
            } else {
                Toast.makeText(this, R.string.microphone_ready, Toast.LENGTH_SHORT).show()
            }
        })

        val preferences = section(getString(R.string.keyboard_preferences))
        languageStatus = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.rgb(75, 83, 96))
            setPadding(0, 0, 0, dp(10))
        }
        preferences.addView(languageStatus)
        preferences.addView(actionButton(getString(R.string.manage_keyboard_languages)) {
            showKeyboardLanguagePicker()
        })

        val appLanguageSection = section(getString(R.string.app_language_title))
        val appLanguageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf(
            "system" to getString(R.string.app_language_system),
            "en" to getString(R.string.app_language_english),
            "fa" to getString(R.string.app_language_persian),
            "ar" to getString(R.string.app_language_arabic)
        ).forEach { (code, title) ->
            appLanguageRow.addView(Button(this).apply {
                text = title
                isAllCaps = false
                setOnClickListener {
                    KeyboardPreferences.setAppLanguage(this@MainActivity, code)
                    recreate()
                }
            }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(3) })
        }
        appLanguageSection.addView(appLanguageRow)

        val haptics = Switch(this).apply {
            text = getString(R.string.haptic_feedback)
            textSize = 15f
            setTextColor(Color.rgb(42, 49, 61))
            isChecked = KeyboardPreferences.hapticsEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                KeyboardPreferences.setHapticsEnabled(this@MainActivity, checked)
            }
        }
        preferences.addView(haptics, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(54)
        ).apply { topMargin = dp(10) })

        addPreferenceSwitch(preferences, getString(R.string.typing_suggestions),
            KeyboardPreferences.suggestionsEnabled(this), KeyboardPreferences::setSuggestionsEnabled)
        addPreferenceSwitch(preferences, getString(R.string.autocorrect),
            KeyboardPreferences.autocorrectEnabled(this), KeyboardPreferences::setAutocorrectEnabled)
        addPreferenceSwitch(preferences, getString(R.string.swipe_typing),
            KeyboardPreferences.swipeEnabled(this), KeyboardPreferences::setSwipeEnabled)
        addPreferenceSwitch(preferences, getString(R.string.key_sounds),
            KeyboardPreferences.soundEnabled(this), KeyboardPreferences::setSoundEnabled)
        addPreferenceSwitch(preferences, getString(R.string.one_handed_mode),
            KeyboardPreferences.oneHandedEnabled(this), KeyboardPreferences::setOneHandedEnabled)
        addPreferenceSwitch(preferences, getString(R.string.split_keyboard),
            KeyboardPreferences.splitEnabled(this), KeyboardPreferences::setSplitEnabled)
        addPreferenceSwitch(preferences, getString(R.string.voice_typing_enabled),
            KeyboardPreferences.dictationEnabled(this), KeyboardPreferences::setDictationEnabled)

        preferences.addView(actionButton(getString(R.string.keyboard_theme)) {
            showKeyboardThemePicker()
        })
        preferences.addView(TextView(this).apply {
            text = getString(R.string.keyboard_font_size)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.rgb(42, 49, 61))
            setPadding(0, dp(10), 0, dp(2))
        })
        val fontSize = SeekBar(this).apply {
            max = 10
            progress = ((KeyboardPreferences.fontScale(this@MainActivity) - 0.8f) / 0.05f).toInt().coerceIn(0, 10)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) KeyboardPreferences.setFontScale(this@MainActivity, 0.8f + progress * 0.05f)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        preferences.addView(fontSize, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(44)
        ))

        val models = section(getString(R.string.speech_models_title))
        models.addView(TextView(this).apply {
            text = getString(R.string.speech_models_description)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.rgb(100, 108, 121))
            setPadding(0, 0, 0, dp(12))
        })
        storageStatus = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.rgb(85, 94, 108))
            setPadding(0, 0, 0, dp(12))
        }
        models.addView(storageStatus)
        models.addView(actionButton(getString(R.string.speech_language_select)) {
            showSpeechLanguagePicker()
        })
        speechLanguageStatus = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.rgb(75, 83, 96))
            setPadding(0, 0, 0, dp(12))
        }
        models.addView(speechLanguageStatus)
        models.addView(actionButton(getString(R.string.download_required_speech_models)) {
            downloadRequiredSpeechModels()
        })
        models.addView(TextView(this).apply {
            text = getString(R.string.speech_models_license_warning)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.rgb(130, 91, 48))
            setPadding(0, 0, 0, dp(12))
        })
        TinyAsrCatalog.sharedAssets.forEach { addModelRow(models, it) }
        TinyAsrCatalog.speechPacks.forEach { addModelRow(models, it) }

        val privacy = section(getString(R.string.privacy_settings))
        addPreferenceSwitch(privacy, getString(R.string.clipboard_history_enabled),
            KeyboardPreferences.clipboardEnabled(this), KeyboardPreferences::setClipboardEnabled)
        addPreferenceSwitch(privacy, getString(R.string.personalized_predictions),
            KeyboardPreferences.personalizedPredictionsEnabled(this), KeyboardPreferences::setPersonalizedPredictionsEnabled)
        privacy.addView(TextView(this).apply {
            text = getString(R.string.clipboard_policy_description)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.rgb(103, 111, 124))
            setPadding(dp(4), dp(2), dp(4), dp(10))
        })

        root.addView(TextView(this).apply {
            text = getString(R.string.privacy_note)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.rgb(103, 111, 124))
            setPadding(dp(4), dp(18), dp(4), 0)
        })
        refreshStatus()
        setContentView(scroll)
    }

    private fun speechLanguageLabel(): String {
        return when (val selected = KeyboardPreferences.speechLanguage(this)) {
            "keyboard" -> getString(R.string.speech_language_keyboard)
            "auto" -> getString(R.string.speech_language_auto)
            else -> {
                val locale = java.util.Locale.forLanguageTag(selected)
                locale.getDisplayName(locale).replaceFirstChar { it.uppercase(locale) }
            }
        }
    }

    private fun showSpeechLanguagePicker() {
        val codes = TinyAsrCatalog.speechPacks.flatMap { it.languageCodes }.distinct().sorted()
        val values = listOf("keyboard", "auto") + codes
        val labels = values.map { code ->
            when (code) {
                "keyboard" -> getString(R.string.speech_language_keyboard)
                "auto" -> getString(R.string.speech_language_auto)
                else -> {
                    val locale = java.util.Locale.forLanguageTag(code)
                    locale.getDisplayName(locale).replaceFirstChar { it.uppercase(locale) } + " (" + code + ")"
                }
            }
        }.toTypedArray()
        val selected = values.indexOf(KeyboardPreferences.speechLanguage(this)).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(R.string.speech_language_select)
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                KeyboardPreferences.setSpeechLanguage(this, values[which])
                dialog.dismiss()
                refreshStatus()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showKeyboardThemePicker() {
        val values = listOf("glass", "white", "black", "color", "system")
        val labels = arrayOf(
            getString(R.string.theme_glass),
            getString(R.string.theme_white),
            getString(R.string.theme_black),
            getString(R.string.theme_color),
            getString(R.string.theme_system)
        )
        val selected = values.indexOf(KeyboardPreferences.keyboardTheme(this)).let { if (it < 0) 4 else it }
        AlertDialog.Builder(this)
            .setTitle(R.string.keyboard_theme)
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                KeyboardPreferences.setKeyboardTheme(this, values[which])
                dialog.dismiss()
                if (values[which] == "color") showKeyboardColorPicker()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showKeyboardColorPicker() {
        val colors = intArrayOf(
            0xFF5B8DEF.toInt(), 0xFF26A69A.toInt(), 0xFF8E6CCF.toInt(),
            0xFFE8799A.toInt(), 0xFFE59A45.toInt(), 0xFF4F9B68.toInt(),
            0xFF3977A8.toInt(), 0xFF697386.toInt()
        )
        val labels = arrayOf(
            getString(R.string.theme_color_blue), getString(R.string.theme_color_teal),
            getString(R.string.theme_color_purple), getString(R.string.theme_color_rose),
            getString(R.string.theme_color_orange), getString(R.string.theme_color_green),
            getString(R.string.theme_color_ocean), getString(R.string.theme_color_slate)
        )
        val selected = colors.indexOf(KeyboardPreferences.keyboardThemeColor(this)).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(R.string.theme_color_title)
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                KeyboardPreferences.setKeyboardThemeColor(this, colors[which])
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun addPreferenceSwitch(parent: LinearLayout, title: String, initial: Boolean, update: (Context, Boolean) -> Unit) {
        parent.addView(Switch(this).apply {
            text = title
            textSize = 14f
            setTextColor(Color.rgb(42, 49, 61))
            isChecked = initial
            setOnCheckedChangeListener { _, checked -> update(this@MainActivity, checked) }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)))
    }

    private fun showKeyboardLanguagePicker() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }
        val search = EditText(this).apply {
            hint = getString(R.string.language_search_hint)
            setSingleLine(true)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(rows)
        content.addView(search, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
        ))
        val availableHeightDp = (resources.displayMetrics.heightPixels /
            resources.displayMetrics.density * 0.58f).toInt().coerceIn(180, 480)
        content.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(availableHeightDp)
        ))

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.manage_keyboard_languages)
            .setView(content)
            .setPositiveButton(android.R.string.ok, null)
            .create()

        fun render(query: String) {
            rows.removeAllViews()
            val active = KeyboardPreferences.activeLanguages(this)
            val matches = KeyboardLanguageCatalog.search(query)
            if (matches.isEmpty()) {
                rows.addView(TextView(this).apply {
                    text = getString(R.string.language_no_results)
                    setTextColor(Color.rgb(95, 103, 116))
                    setPadding(dp(8), dp(18), dp(8), dp(18))
                })
                return
            }
            matches.forEach { profile ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(5), 0, dp(5))
                }
                val enabled = CheckBox(this).apply {
                    isChecked = profile.id in active
                    contentDescription = getString(R.string.language_active_toggle, profile.nativeName)
                    setOnCheckedChangeListener { _, checked ->
                        val latest = KeyboardPreferences.activeLanguages(this@MainActivity).toMutableList()
                        if (checked) {
                            if (profile.id !in latest) latest.add(profile.id)
                        } else {
                            if (latest.size == 1) {
                                isChecked = true
                                Toast.makeText(this@MainActivity, R.string.language_keep_one, Toast.LENGTH_SHORT).show()
                                return@setOnCheckedChangeListener
                            }
                            latest.remove(profile.id)
                        }
                        KeyboardPreferences.setActiveLanguages(this@MainActivity, latest)
                        refreshStatus()
                        render(search.text?.toString().orEmpty())
                    }
                }
                val title = TextView(this).apply {
                    val uiLocale = if (android.os.Build.VERSION.SDK_INT >= 24)
                        resources.configuration.locales[0] else @Suppress("DEPRECATION") resources.configuration.locale
                    val languageName = java.util.Locale.forLanguageTag(profile.languageTag)
                        .getDisplayLanguage(uiLocale).replaceFirstChar { it.uppercase(uiLocale) }
                    text = profile.icon + "  " + languageName + "  ·  " + profile.nativeName
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER_VERTICAL
                    setTextColor(Color.rgb(39, 47, 60))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    typeface = com.arvinkheradmand.akeyboard.keyboard.KeyboardFontResolver
                        .forLanguage(this@MainActivity, profile.languageTag, Typeface.NORMAL)
                    setPadding(dp(8), dp(5), dp(8), dp(5))
                }
                val use = Button(this).apply {
                    text = if (KeyboardPreferences.language(this@MainActivity) == profile.id)
                        getString(R.string.language_current) else getString(R.string.language_use)
                    isAllCaps = false
                    setOnClickListener {
                        if (profile.id !in KeyboardPreferences.activeLanguages(this@MainActivity)) {
                            KeyboardPreferences.setActiveLanguages(
                                this@MainActivity,
                                KeyboardPreferences.activeLanguages(this@MainActivity) + profile.id
                            )
                        }
                        KeyboardPreferences.setLanguage(this@MainActivity, profile.id)
                        refreshStatus()
                        render(search.text?.toString().orEmpty())
                    }
                }
                row.addView(enabled, LinearLayout.LayoutParams(dp(42), dp(48)))
                row.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(use, LinearLayout.LayoutParams(0, dp(44), 0.72f))
                rows.addView(row)
                rows.addView(View(this).apply { setBackgroundColor(0xFFE9ECF1.toInt()) },
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
            }
        }

        render("")
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                render(text?.toString().orEmpty())
            }
            override fun afterTextChanged(editable: Editable?) = Unit
        })
        dialog.show()
    }

    private fun addModelRow(parent: LinearLayout, model: ModelPackage) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(9), 0, dp(9))
        }
        val title = TextView(this).apply {
            val uiLocale = if (android.os.Build.VERSION.SDK_INT >= 24)
                resources.configuration.locales[0] else @Suppress("DEPRECATION") resources.configuration.locale
            text = if (model.shared) {
                when (model.id) {
                    "tinylid" -> getString(R.string.model_name_language_detection)
                    "vad" -> getString(R.string.model_name_voice_activity)
                    else -> model.id
                }
            } else model.languageCodes.joinToString("، ") { code ->
                java.util.Locale.forLanguageTag(code).getDisplayLanguage(uiLocale)
                    .replaceFirstChar { it.uppercase(uiLocale) }
            }
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(37, 44, 56))
        }
        val detail = TextView(this).apply {
            text = getString(R.string.model_pack_identifier, model.id) + " · " +
                model.languageCodes.joinToString(", ") { it.uppercase(java.util.Locale.ROOT) }
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.rgb(105, 112, 124))
        }
        val state = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.rgb(73, 91, 113))
        }
        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val action = Button(this).apply {
            isAllCaps = false
            setOnClickListener { handleModelAction(model) }
        }
        val cancel = Button(this).apply {
            text = getString(R.string.download_cancel)
            isAllCaps = false
            visibility = View.GONE
            setOnClickListener {
                val active = controls[model.id]
                val wasPaused = active?.paused?.get() == true
                active?.cancel()
                modelStatus[model.id]?.text = getString(R.string.download_cancelling)
                if (wasPaused) {
                    File(modelDirectory(), "${model.fileName}.part").delete()
                    controls.remove(model.id)
                    cancelButtons[model.id]?.visibility = View.GONE
                    modelProgress[model.id]?.visibility = View.GONE
                    refreshModelRow(model)
                }
            }
        }
        actions.addView(action, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(cancel, LinearLayout.LayoutParams(0, dp(48), 1f))
        modelStatus[model.id] = state
        modelProgress[model.id] = progress
        modelButtons[model.id] = action
        cancelButtons[model.id] = cancel
        row.addView(title)
        row.addView(detail)
        val sizeLabel = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.rgb(105, 112, 124))
        }
        modelSizeLabels[model.id] = sizeLabel
        row.addView(sizeLabel)
        row.addView(state)
        row.addView(progress)
        row.addView(actions)
        parent.addView(row)
        refreshModelRow(model)
        row.addView(View(this).apply { setBackgroundColor(0xFFE8EBF0.toInt()) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
    }

    private fun handleModelAction(model: ModelPackage) {
        val existing = controls[model.id]
        if (existing != null && !existing.cancelled.get() && !existing.paused.get()) {
            existing.pause()
            modelButtons[model.id]?.isEnabled = false
            modelStatus[model.id]?.text = getString(R.string.download_pausing)
            return
        }
        startModelDownload(model)
    }

    private fun downloadRequiredSpeechModels() {
        val keyboardCode = (KeyboardLanguageCatalog.find(KeyboardPreferences.language(this))
            ?.languageTag ?: "en").substringBefore('-')
        val preference = KeyboardPreferences.speechLanguage(this)
        val automatic = preference == "auto"
        val language = if (preference == "keyboard" || automatic) keyboardCode
            else preference.substringBefore('-')
        val pack = if (automatic) {
            TinyAsrCatalog.speechPacks
                .filter { keyboardCode in it.languageCodes }
                .maxByOrNull { it.languageCodes.size }
        } else {
            TinyAsrCatalog.packForLanguage(language)
        }
        if (pack == null) {
            Toast.makeText(this, R.string.speech_model_not_available, Toast.LENGTH_LONG).show()
            return
        }

        val required = buildList {
            add(pack)
            add(TinyAsrCatalog.sharedAssets.first { it.id == "vad" })
            if (automatic) add(TinyAsrCatalog.sharedAssets.first { it.id == "tinylid" })
        }
        var started = 0
        required.forEach { model ->
            val installed = File(modelDirectory(), model.installedFileName)
            val active = controls[model.id]
            if (!installed.isFile && (active == null || active.cancelled.get())) {
                startModelDownload(model)
                started++
            }
        }
        Toast.makeText(
            this,
            if (started > 0) getString(R.string.speech_models_queued, started)
            else getString(R.string.speech_models_already_ready),
            Toast.LENGTH_LONG
        ).show()
    }

    private fun startModelDownload(model: ModelPackage) {
        val control = DownloadControl()
        controls[model.id] = control
        modelButtons[model.id]?.apply { isEnabled = false; text = getString(R.string.download_starting) }
        cancelButtons[model.id]?.visibility = View.VISIBLE
        modelProgress[model.id]?.visibility = View.VISIBLE
        modelProgress[model.id]?.isIndeterminate = true
        modelStatus[model.id]?.text = getString(R.string.checking_model_size)
        downloads.execute {
            try {
                val exactSize = installer.remoteSizeBytes(model.downloadUrl)
                val required = exactSize?.let {
                    it + maxOf(128L * 1024L * 1024L, it)
                } ?: (128L * 1024L * 1024L)
                if (modelDirectory().usableSpace < required) {
                    throw IllegalStateException(getString(R.string.model_storage_insufficient))
                }
                main.post {
                    modelStatus[model.id]?.text = exactSize?.let {
                        getString(R.string.model_download_size, formatMB(it))
                    } ?: getString(R.string.model_size_from_transfer)
                }
                val installed = installer.downloadAndInstall(model, modelDirectory(), control) { progress ->
                    main.post { updateProgress(model, progress) }
                }
                main.post {
                    controls.remove(model.id)
                    cancelButtons[model.id]?.visibility = View.GONE
                    modelStatus[model.id]?.text = getString(R.string.model_installed, formatMB(installed.length()))
                    modelProgress[model.id]?.visibility = View.GONE
                    refreshModelRow(model)
                    refreshStorageStatus()
                }
            } catch (_: DownloadPausedException) {
                main.post {
                    modelStatus[model.id]?.text = getString(R.string.download_paused)
                    modelButtons[model.id]?.apply { isEnabled = true; text = getString(R.string.download_resume) }
                    cancelButtons[model.id]?.visibility = View.VISIBLE
                    refreshStorageStatus()
                }
            } catch (_: DownloadCancelledException) {
                main.post {
                    controls.remove(model.id)
                    cancelButtons[model.id]?.visibility = View.GONE
                    refreshModelRow(model)
                    modelStatus[model.id]?.text = getString(R.string.download_cancelled)
                    refreshStorageStatus()
                }
            } catch (error: Exception) {
                main.post {
                    controls.remove(model.id)
                    cancelButtons[model.id]?.visibility = View.GONE
                    modelProgress[model.id]?.visibility = View.GONE
                    refreshModelRow(model)
                    val reason = error.message?.take(180).orEmpty()
                    modelStatus[model.id]?.text = if (reason.isBlank())
                        getString(R.string.model_download_failed)
                    else getString(R.string.model_download_failed_detail, reason)
                    refreshStorageStatus()
                }
            }
        }
    }

    private fun updateProgress(model: ModelPackage, progress: ModelDownloadProgress) {
        val bar = modelProgress[model.id] ?: return
        if (progress.totalBytes > 0L) {
            bar.isIndeterminate = false
            bar.progress = progress.percent
            modelStatus[model.id]?.text = getString(
                R.string.model_progress,
                formatMB(progress.downloadedBytes),
                formatMB(progress.totalBytes),
                progress.percent
            )
        } else {
            bar.isIndeterminate = true
            modelStatus[model.id]?.text = getString(R.string.model_downloaded, formatMB(progress.downloadedBytes))
        }
        modelButtons[model.id]?.apply { isEnabled = true; text = getString(R.string.download_pause) }
        cancelButtons[model.id]?.visibility = View.VISIBLE
    }

    private fun refreshModelRow(model: ModelPackage) {
        if (controls[model.id]?.let { !it.cancelled.get() } == true) return
        val installed = File(modelDirectory(), model.installedFileName)
        if (installed.isFile && installed.length() > 0L) {
            cancelButtons[model.id]?.visibility = View.GONE
            modelStatus[model.id]?.text = getString(R.string.model_installed, formatMB(installed.length()))
            modelButtons[model.id]?.text = getString(R.string.model_remove)
            modelButtons[model.id]?.isEnabled = true
            modelButtons[model.id]?.setOnClickListener {
                installed.delete()
                File(modelDirectory(), "${model.fileName}.part").delete()
                refreshModelRow(model)
                refreshStorageStatus()
            }
        } else {
            modelStatus[model.id]?.text = getString(R.string.model_not_installed)
            modelButtons[model.id]?.text = getString(R.string.model_download)
            modelButtons[model.id]?.isEnabled = true
            modelButtons[model.id]?.setOnClickListener { handleModelAction(model) }
        }
    }

    private fun modelDirectory(): File = File(filesDir, "models").apply { if (!exists()) mkdirs() }
    private fun formatMB(bytes: Long): String =
        String.format(java.util.Locale.ROOT, "%.2f", bytes / 1_000_000.0) + " " + getString(R.string.megabytes_unit)

    private fun section(title: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(22).toFloat()
            }
            elevation = dp(2).toFloat()
        }
        root.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(16) })
        card.addView(TextView(this).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(30, 37, 49))
            setPadding(0, 0, 0, dp(14))
        })
        return card
    }

    private fun actionButton(title: String, action: () -> Unit): Button =
        Button(this).apply { text = title; isAllCaps = false; setOnClickListener { action() } }

    private fun refreshStatus() {
        val enabled = isKeyboardEnabled()
        status.text = getString(if (enabled) R.string.keyboard_enabled else R.string.keyboard_not_enabled)
        val selectedProfile = KeyboardLanguageCatalog.find(KeyboardPreferences.language(this))
            ?: KeyboardLanguageCatalog.find("en")!!
        languageStatus.text = getString(
            R.string.selected_keyboard_language,
            "${selectedProfile.icon} ${selectedProfile.nativeName}"
        ) + " · " + getString(R.string.active_language_count, KeyboardPreferences.activeLanguages(this).size)
        if (::speechLanguageStatus.isInitialized)
            speechLanguageStatus.text = getString(R.string.speech_language_current, speechLanguageLabel())
        TinyAsrCatalog.sharedAssets.forEach { refreshModelRow(it); refreshModelSize(it) }
        TinyAsrCatalog.speechPacks.forEach { refreshModelRow(it); refreshModelSize(it) }
        refreshStorageStatus()
    }

    private fun refreshModelSize(model: ModelPackage) {
        val label = modelSizeLabels[model.id] ?: return
        val prefs = getSharedPreferences("model_size_cache", Context.MODE_PRIVATE)
        val key = "size_${model.id}"
        val timeKey = "time_${model.id}"
        val cached = prefs.getLong(key, -1L)
        val cachedAt = prefs.getLong(timeKey, 0L)
        val now = System.currentTimeMillis()
        if (cached > 0L && now - cachedAt < 30L * 24L * 60L * 60L * 1000L) {
            label.text = getString(R.string.model_download_size, formatMB(cached))
            return
        }
        if (!sizeChecks.add(model.id)) return
        label.text = getString(R.string.checking_model_size)
        sizeLookups.execute {
            val size = try { installer.remoteSizeBytes(model.downloadUrl) } catch (_: Exception) { null }
            if (size != null && size > 0L) {
                prefs.edit().putLong(key, size).putLong(timeKey, now).apply()
            }
            sizeChecks.remove(model.id)
            main.post {
                label.text = if (size != null && size > 0L)
                    getString(R.string.model_download_size, formatMB(size))
                else getString(R.string.model_size_from_transfer)
            }
        }
    }

    private fun refreshStorageStatus() {
        if (!::storageStatus.isInitialized) return
        val directory = modelDirectory()
        val used = directory.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        val available = directory.usableSpace
        storageStatus.text = getString(
            R.string.model_storage_summary,
            formatMB(used),
            formatMB(available)
        )
    }

    private fun isKeyboardEnabled(): Boolean {
        // Android 14+ restricts direct reads of Settings.Secure.ENABLED_INPUT_METHODS
        // for apps targeting API 34+. Use the public InputMethodManager API instead.
        val expectedId = android.content.ComponentName(
            this,
            com.arvinkheradmand.akeyboard.keyboard.AKeyboardService::class.java
        ).flattenToString()
        return try {
            val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            manager.enabledInputMethodList.any { info ->
                info.id.equals(expectedId, ignoreCase = true)
            }
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object { private const val REQUEST_MICROPHONE = 7301 }
}
