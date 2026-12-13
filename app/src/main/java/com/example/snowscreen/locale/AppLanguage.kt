package com.hoangbinhan.snowscreen.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** A language the app is translated into. [tag] is a BCP 47 tag, [nativeName] how its speakers write it. */
data class AppLanguage(val tag: String, val nativeName: String)

/**
 * In-app language choice.
 *
 * Android 13+ keeps the choice itself (per-app language, also shown in the system Settings), so the whole
 * app, its notification and its tile follow it. Older versions keep it in our own preferences and every
 * entry point wraps its context with [wrap].
 */
object AppLanguages {

    /** Every translation shipped in res/values-*. Keep in sync with res/xml/locales_config.xml. */
    val all: List<AppLanguage> = listOf(
        AppLanguage("en", "English"),
        AppLanguage("es", "Español"),
        AppLanguage("pt-BR", "Português (Brasil)"),
        AppLanguage("fr", "Français"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("it", "Italiano"),
        AppLanguage("nl", "Nederlands"),
        AppLanguage("pl", "Polski"),
        AppLanguage("ro", "Română"),
        AppLanguage("tr", "Türkçe"),
        AppLanguage("ru", "Русский"),
        AppLanguage("uk", "Українська"),
        AppLanguage("be", "Беларуская"),
        AppLanguage("kk", "Қазақша"),
        AppLanguage("ky", "Кыргызча"),
        AppLanguage("ar", "العربية"),
        AppLanguage("hi", "हिन्दी"),
        AppLanguage("th", "ไทย"),
        AppLanguage("vi", "Tiếng Việt"),
        AppLanguage("id", "Bahasa Indonesia"),
        AppLanguage("ja", "日本語"),
        AppLanguage("ko", "한국어"),
        AppLanguage("zh-CN", "简体中文"),
        AppLanguage("zh-TW", "繁體中文")
    )

    private const val PREFS = "app_language"
    private const val KEY_TAG = "language_tag"
    private const val KEY_PICKED = "language_picked"

    /** True until the person has seen the first-launch language picker. */
    fun shouldAskOnLaunch(context: Context): Boolean =
        !prefs(context).getBoolean(KEY_PICKED, false)

    fun markAsked(context: Context) {
        prefs(context).edit().putBoolean(KEY_PICKED, true).apply()
    }

    /** The chosen language's tag, or "" when the app follows the phone's language. */
    fun currentTag(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            return if (locales == null || locales.isEmpty) "" else match(locales[0])?.tag.orEmpty()
        }
        return prefs(context).getString(KEY_TAG, "").orEmpty()
    }

    /** The supported language closest to the phone's own language, or null when none is close. */
    fun deviceLanguage(): AppLanguage? = match(LocaleList.getDefault()[0])

    private fun match(locale: Locale?): AppLanguage? {
        locale ?: return null
        // Java still reports Indonesian as the legacy "in".
        val lang = if (locale.language == "in") "id" else locale.language
        if (lang == "zh") {
            val traditional = locale.script == "Hant" ||
                locale.country in setOf("TW", "HK", "MO")
            return all.first { it.tag == if (traditional) "zh-TW" else "zh-CN" }
        }
        return all.firstOrNull { it.tag == lang || it.tag.substringBefore('-') == lang }
    }

    /**
     * Switches the app to [tag] ("" for the phone's language). On Android 13+ the system restarts the
     * screen by itself; before that the activity is recreated here when the language really changes.
     */
    fun apply(activity: Activity, tag: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = activity.getSystemService(LocaleManager::class.java) ?: return
            val wanted = if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
            if (manager.applicationLocales != wanted) manager.applicationLocales = wanted
            return
        }
        if (currentTag(activity) == tag) return
        prefs(activity).edit().putString(KEY_TAG, tag).commit()
        activity.recreate()
    }

    /** Context in the chosen language, for Android 12 and older. Newer versions return [base] unchanged. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = prefs(base).getString(KEY_TAG, "").orEmpty()
        if (tag.isEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }

    private fun prefs(context: Context) =
        // applicationContext is still null while the Application itself is attaching.
        (context.applicationContext ?: context).getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
