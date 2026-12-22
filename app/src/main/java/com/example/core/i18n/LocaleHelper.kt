package com.example.core.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale

/**
 * Wraps an Android [Context] with a localized [Configuration] matching [AppLanguage]
 * so `stringResource(...)` switches immediately between English (`values/`),
 * Urdu (`values-ur/`), and Roman Urdu (`values-b+ur+Latn/`) without Activity recreation.
 */
object LocaleHelper {

    fun toLocale(language: AppLanguage): Locale =
        Locale.forLanguageTag(language.languageTag)

    fun wrapContext(base: Context, language: AppLanguage): Context {
        val locale = toLocale(language)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        val localized = base.createConfigurationContext(config)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localized.resources
            override fun getAssets() = localized.assets
        }
    }
}
