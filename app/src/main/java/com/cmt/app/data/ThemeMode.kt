package com.cmt.app.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Light / dark choice, saved on the phone. Compose reads [mode] (so a change shows
 * at once, without restarting the screen); AppCompat's night mode is set as well for
 * the window background.
 */
object ThemeMode {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    private const val PREFS = "settings"
    private const val KEY = "theme"

    private val _mode = MutableStateFlow(SYSTEM)
    val mode: StateFlow<String> = _mode.asStateFlow()

    fun chosen(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, SYSTEM) ?: SYSTEM

    fun choose(context: Context, mode: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode).apply()
        _mode.value = mode
        apply(mode)
    }

    /** Call once at start-up (Application.onCreate). */
    fun applySaved(context: Context) {
        _mode.value = chosen(context)
        apply(_mode.value)
    }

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
