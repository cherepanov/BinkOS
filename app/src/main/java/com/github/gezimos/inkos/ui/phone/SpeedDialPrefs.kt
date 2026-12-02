package com.github.gezimos.inkos.ui.phone

import android.content.SharedPreferences
import androidx.core.content.edit

/** Speed dial for keys 2–9. Pref keys match a simple local scheme. */
class SpeedDialPrefs(private val prefs: SharedPreferences) {
    fun numberFor(key: Char): String? =
        if (key in KEYS) prefs.getString(prefKey(key), null) else null

    fun assign(key: Char, number: String) {
        if (key !in KEYS) return
        prefs.edit { putString(prefKey(key), number) }
    }

    fun clear(key: Char) {
        if (key !in KEYS) return
        prefs.edit { remove(prefKey(key)) }
    }

    private fun prefKey(key: Char) = "phone_speed_dial_$key"

    companion object {
        val KEYS = ('2'..'9').toList()
    }
}
