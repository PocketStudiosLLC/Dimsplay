package io.github.malverma.dimsplay.data

import android.content.Context
import androidx.core.content.edit

class DimPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var level: Int
        get() = prefs.getInt(KEY_LEVEL, DEFAULT_LEVEL).coerceIn(MIN_LEVEL, MAX_LEVEL)
        set(value) = prefs.edit { putInt(KEY_LEVEL, value) }

    var filter: ScreenFilter
        get() = ScreenFilter.entries.firstOrNull { it.name == prefs.getString(KEY_FILTER, null) } ?: ScreenFilter.OFF
        set(value) = prefs.edit { putString(KEY_FILTER, value.name) }

    var filterStrength: Int
        get() = prefs.getInt(KEY_FILTER_STRENGTH, DEFAULT_FILTER_STRENGTH).coerceIn(MIN_LEVEL, MAX_LEVEL)
        set(value) = prefs.edit { putInt(KEY_FILTER_STRENGTH, value) }

    var extraDark: Boolean
        get() = prefs.getBoolean(KEY_EXTRA_DARK, false)
        set(value) = prefs.edit { putBoolean(KEY_EXTRA_DARK, value) }

    /** The accent color as opaque ARGB. */
    var accent: Int
        get() = prefs.getInt(KEY_ACCENT, DEFAULT_ACCENT) or OPAQUE
        set(value) = prefs.edit { putInt(KEY_ACCENT, value or OPAQUE) }

    /** Whether this install has supported the project, which removes ads and unlocks custom colors. */
    var supporter: Boolean
        get() = prefs.getBoolean(KEY_SUPPORTER, false)
        set(value) = prefs.edit { putBoolean(KEY_SUPPORTER, value) }

    /** Drops settings from the removed Extra dim feature. */
    fun removeLegacyKeys() {
        if (LEGACY_KEYS.any(prefs::contains)) prefs.edit { LEGACY_KEYS.forEach(::remove) }
    }

    private companion object {
        const val FILE_NAME = "dimsplay"
        const val KEY_LEVEL = "level"
        const val KEY_FILTER = "filter"
        const val KEY_FILTER_STRENGTH = "filter_strength"
        const val KEY_EXTRA_DARK = "extra_dark"
        const val KEY_ACCENT = "accent_argb"
        const val KEY_SUPPORTER = "supporter"
        const val OPAQUE = 0xFF000000.toInt()
        val LEGACY_KEYS = listOf("extra_dim", "saved_brightness", "saved_brightness_mode")
    }
}
