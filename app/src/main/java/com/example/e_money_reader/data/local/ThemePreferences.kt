package com.example.e_money_reader.data.local

import android.content.Context

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)

    fun setDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    private companion object {
        const val PREFS_NAME = "tapsaldo_prefs"
        const val KEY_DARK_THEME = "dark_theme"
    }
}
