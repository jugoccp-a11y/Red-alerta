package com.example.utils

import android.content.Context

object AppThemePrefs {
    private const val PREFS_NAME = "red_activa_ui_prefs"
    private const val KEY_DARK_THEME = "dark_theme_enabled"
    private const val KEY_HOME_GUIDE_EXPANDED = "home_guide_expanded"
    private const val KEY_FAMILY_GUIDE_EXPANDED = "family_guide_expanded"
    private const val KEY_DAILY_CHECKIN_ENABLED = "daily_checkin_enabled"

    fun isDarkTheme(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DARK_THEME, true)
    }

    fun setDarkTheme(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME, enabled)
            .apply()
    }

    fun isHomeGuideExpanded(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HOME_GUIDE_EXPANDED, true)
    }

    fun setHomeGuideExpanded(context: Context, expanded: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HOME_GUIDE_EXPANDED, expanded)
            .apply()
    }

    fun isFamilyGuideExpanded(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_FAMILY_GUIDE_EXPANDED, true)
    }

    fun setFamilyGuideExpanded(context: Context, expanded: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_FAMILY_GUIDE_EXPANDED, expanded)
            .apply()
    }

    fun isDailyCheckInEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DAILY_CHECKIN_ENABLED, true)
    }

    fun setDailyCheckInEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DAILY_CHECKIN_ENABLED, enabled)
            .apply()
    }
}
