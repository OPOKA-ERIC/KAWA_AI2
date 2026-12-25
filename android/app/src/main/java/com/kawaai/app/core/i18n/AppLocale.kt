package com.kawaai.app.core.i18n

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object AppLocale {
    val LANGUAGES = listOf("English", "Luganda", "Runyankole", "Swahili")

    private val TAG = mapOf(
        "English" to "en",
        "Luganda" to "lg",
        "Runyankole" to "nyn",
        "Swahili" to "sw",
    )

    fun tag(language: String): String = TAG[language] ?: "en"

    /**
     * A context whose resources are in the chosen language.
     *
     * Switching language through AppCompatDelegate.setApplicationLocales recreates the
     * activity, which blanks the screen. Providing this context to Compose instead
     * (see MainActivity) re-renders the strings in place, with no restart.
     */
    fun localizedContext(base: Context, language: String): Context {
        val locale = Locale.forLanguageTag(tag(language))
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }
}
