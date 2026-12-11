package com.cmt.app.data

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * In-app language (Android per-app language). The same choice decides which
 * translation of the site's content the app asks for.
 */
object Language {
    val supported = listOf("el", "en")

    /** "el", "en", or "" for the phone's language. */
    fun chosen(): String {
        val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        return tags.split(',').firstOrNull()?.substringBefore('-').orEmpty()
    }

    fun choose(lang: String) {
        val list = if (lang.isBlank()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(lang)
        AppCompatDelegate.setApplicationLocales(list)
    }

    /** Language of the content to request from the site. Greek phones get Greek, others English. */
    fun content(): String {
        val c = chosen()
        if (c in supported) return c
        return if (Locale.getDefault().language == "el") "el" else "en"
    }
}
