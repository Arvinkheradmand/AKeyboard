package com.arvinkheradmand.akeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.util.TypedValue
import com.arvinkheradmand.akeyboard.keyboard.KeyboardPreferences

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var languageStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshStatus()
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
        val preferences = section(getString(R.string.keyboard_preferences))
        languageStatus = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.rgb(75, 83, 96))
            setPadding(0, 0, 0, dp(10))
        }
        preferences.addView(languageStatus)
        val languageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("en" to "English", "fa" to "فارسی", "ar" to "العربية").forEach { (code, title) ->
            val button = Button(this).apply {
                text = title
                isAllCaps = false
                setOnClickListener {
                    KeyboardPreferences.setLanguage(this@MainActivity, code)
                    refreshStatus()
                }
            }
            languageRow.addView(button, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginEnd = dp(5)
            })
        }
        preferences.addView(languageRow)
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
        root.addView(TextView(this).apply {
            text = getString(R.string.privacy_note)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.rgb(103, 111, 124))
            setPadding(dp(4), dp(18), dp(4), 0)
        })
        refreshStatus()
        setContentView(scroll)
    }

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
        Button(this).apply {
            text = title
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun refreshStatus() {
        val enabled = isKeyboardEnabled()
        status.text = getString(if (enabled) R.string.keyboard_enabled else R.string.keyboard_not_enabled)
        languageStatus.text = getString(
            R.string.selected_keyboard_language,
            when (KeyboardPreferences.language(this)) {
                "fa" -> getString(R.string.language_persian)
                "ar" -> getString(R.string.language_arabic)
                else -> getString(R.string.language_english)
            }
        )
    }

    private fun isKeyboardEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_INPUT_METHODS) ?: return false
        val component = "$packageName/.keyboard.AKeyboardService"
        return enabled.split(':').any { it.equals(component, ignoreCase = true) }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
}
