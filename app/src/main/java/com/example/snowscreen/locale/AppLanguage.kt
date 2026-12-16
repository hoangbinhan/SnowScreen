package com.hoangbinhan.snowscreen.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * In-app language choice.
 *
 * Android 13+ keeps the choice itself (per-app language, also shown in the system Settings), so the whole
 * app, its notification and its tile follow it. Older versions keep it in our own preferences and every
 * entry point wraps its context with [wrap].
 */
object AppLanguages {

    /** Every translation shipped in res/values-*. */
    val all: List<AppLanguage> get() = LanguageCatalog.all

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

    /**
     * The supported language closest to the phone's own language, or null when none is close.
     * Reads the system's locales: the app's default locale already follows the in-app choice.
     */
    fun deviceLanguage(): AppLanguage? = match(systemLocales()[0])

    private fun match(locale: Locale?): AppLanguage? = LanguageCatalog.match(locale)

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

    /**
     * Context in the chosen language, for Android 12 and older. Newer versions return [base] unchanged.
     * "" (phone's language) switches back to the system's locales, so a context that was wrapped in an
     * earlier choice, or the app's default locale, doesn't keep the old language.
     */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = prefs(base).getString(KEY_TAG, "").orEmpty()
        val locales = if (tag.isEmpty()) systemLocales() else LocaleList.forLanguageTags(tag)
        Locale.setDefault(locales[0])
        if (base.resources.configuration.locales == locales) return base
        val config = Configuration(base.resources.configuration)
        config.setLocales(locales)
        return base.createConfigurationContext(config)
    }

    /**
     * [context] in the language chosen right now. Long-lived components (the snow service) use it to
     * rebuild their text after a change, since their own context was fixed when they started.
     */
    fun localized(context: Context): Context = wrap(context)

    /** The phone's own languages, whatever the app has chosen. */
    private fun systemLocales(): LocaleList = Resources.getSystem().configuration.locales

    private fun prefs(context: Context) =
        // applicationContext is still null while the Application itself is attaching.
        (context.applicationContext ?: context).getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
