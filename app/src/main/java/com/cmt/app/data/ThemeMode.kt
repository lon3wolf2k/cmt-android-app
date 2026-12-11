package com.cmt.app.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/**
 * Light / dark choice, saved on the phone. Applied through AppCompat's night mode,
 * so the whole app, the system bars and isSystemInDarkTheme() follow it.
 */
object ThemeMode {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    private const val PREFS = "settings"
    private const val KEY = "theme"

    fun chosen(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, SYSTEM) ?: SYSTEM

    fun choose(context: Context, mode: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode).apply()
        apply(mode)
    }

    /** Call once at start-up (Application.onCreate). */
    fun applySaved(context: Context) = apply(chosen(context))

    private fun apply(mode: String) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                DARK -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }
}
