package com.kawaai.app.core.i18n

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object AppLocale {
    val LANGUAGES = listOf("English", "Luganda", "Runyankole", "Swahili")

    private val TAG = mapOf(
        "English" to "en",
        "Luganda" to "lg",
        "Runyankole" to "nyn",
        "Swahili" to "sw",
    )

    fun tag(language: String): String = TAG[language] ?: "en"

    /** Apply locale — AppCompatDelegate.setApplicationLocales is static and persists per app. */
    fun apply(language: String) {
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(tag(language))
        )
    }
}
