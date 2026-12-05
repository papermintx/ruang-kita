package com.papermintx.ruangkita.ui.common

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    INDONESIAN("id"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val normalized = tag?.lowercase(Locale.ROOT)
            return when {
                normalized.isNullOrBlank() -> SYSTEM
                normalized.startsWith("id") || normalized.startsWith("in") -> INDONESIAN
                normalized.startsWith("en") -> ENGLISH
                else -> SYSTEM
            }
        }
    }
}

object AppLanguageManager {
    private const val PREFS_NAME = "ruangkita_app_language"
    private const val KEY_LANGUAGE_TAG = "language_tag"

    fun getSelectedLanguage(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            val tag = if (locales == null || locales.isEmpty) null else locales.get(0)?.toLanguageTag()
            return AppLanguage.fromTag(tag)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromTag(prefs.getString(KEY_LANGUAGE_TAG, null))
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val localeList = if (language.tag == null) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(language.tag)
            }
            localeManager?.applicationLocales = localeList
            return
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE_TAG, language.tag)
            .apply()

        (context as? Activity)?.recreate()
    }

    fun wrapContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val savedTag = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE_TAG, null)
            ?: return base
        val locale = Locale.forLanguageTag(savedTag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}
