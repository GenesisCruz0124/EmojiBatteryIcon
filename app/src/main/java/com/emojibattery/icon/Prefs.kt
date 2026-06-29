package com.emojibattery.icon

import android.content.Context
import androidx.core.content.edit

/** Wraps the user's battery-icon customization choices in SharedPreferences. */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("emoji_battery_prefs", Context.MODE_PRIVATE)

    var emoji: String
        get() = sp.getString(KEY_EMOJI, DEFAULT_EMOJI) ?: DEFAULT_EMOJI
        set(value) = sp.edit { putString(KEY_EMOJI, value) }

    var showPercentage: Boolean
        get() = sp.getBoolean(KEY_SHOW_PERCENT, true)
        set(value) = sp.edit { putBoolean(KEY_SHOW_PERCENT, value) }

    var lowColor: Int
        get() = sp.getInt(KEY_LOW_COLOR, 0xFFE53935.toInt())
        set(value) = sp.edit { putInt(KEY_LOW_COLOR, value) }

    var mediumColor: Int
        get() = sp.getInt(KEY_MEDIUM_COLOR, 0xFFFFB300.toInt())
        set(value) = sp.edit { putInt(KEY_MEDIUM_COLOR, value) }

    var highColor: Int
        get() = sp.getInt(KEY_HIGH_COLOR, 0xFF43A047.toInt())
        set(value) = sp.edit { putInt(KEY_HIGH_COLOR, value) }

    var serviceEnabled: Boolean
        get() = sp.getBoolean(KEY_SERVICE_ENABLED, false)
        set(value) = sp.edit { putBoolean(KEY_SERVICE_ENABLED, value) }

    var overlayEnabled: Boolean
        get() = sp.getBoolean(KEY_OVERLAY_ENABLED, false)
        set(value) = sp.edit { putBoolean(KEY_OVERLAY_ENABLED, value) }

    fun colorForLevel(percent: Int): Int = when {
        percent <= LOW_THRESHOLD -> lowColor
        percent <= MEDIUM_THRESHOLD -> mediumColor
        else -> highColor
    }

    companion object {
        private const val KEY_EMOJI = "emoji"
        private const val KEY_SHOW_PERCENT = "show_percentage"
        private const val KEY_LOW_COLOR = "low_color"
        private const val KEY_MEDIUM_COLOR = "medium_color"
        private const val KEY_HIGH_COLOR = "high_color"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"

        const val DEFAULT_EMOJI = "🔋"
        const val LOW_THRESHOLD = 20
        const val MEDIUM_THRESHOLD = 60

        val PRESET_EMOJIS = listOf(
            "🔋", "⚡", "😀", "😴", "🔥", "🌟", "💀", "😈", "❤️", "🐱", "🍕", "🌚",
        )
    }
}
