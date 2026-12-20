package com.example.data

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import java.util.Locale

/**
 * Android 8–16 compatible runtime locale wrapper using SharedPreferences + ContextWrapper.
 */
object LocaleHelper {

    fun wrapContext(base: Context, language: AppLanguage): Context {
        val locale = resolveLocale(language)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(android.os.LocaleList(locale))
        }
        val localized = base.createConfigurationContext(config)
        return ContextWrapper(localized)
    }

    fun resolveLocale(language: AppLanguage): Locale = when (language) {
        AppLanguage.SYSTEM -> getSystemLocale()
        AppLanguage.EN -> Locale("en")
        AppLanguage.PT -> Locale("pt", "BR")
        AppLanguage.ES -> Locale("es")
    }

    fun getSystemLocale(): Locale {
        val sysConfig = Resources.getSystem().configuration
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            sysConfig.locales.get(0) ?: Locale.getDefault()
        } else {
            @Suppress("DEPRECATION")
            sysConfig.locale ?: Locale.getDefault()
        }
    }

    fun detectedSystemLanguageLabel(): String {
        val lang = getSystemLocale().language.lowercase(Locale.ROOT)
        return when {
            lang.startsWith("pt") -> "Português"
            lang.startsWith("es") -> "Español"
            else -> "English"
        }
    }
}
