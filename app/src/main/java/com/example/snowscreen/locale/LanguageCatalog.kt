package com.hoangbinhan.snowscreen.locale

import java.util.Locale

/** A language the app is translated into. [tag] is a BCP 47 tag, [nativeName] how its speakers write it. */
data class AppLanguage(val tag: String, val nativeName: String)

/**
 * The app's translations and how a phone locale maps onto them. Plain Kotlin with no Android classes,
 * so it is covered by JVM unit tests (see LanguageCatalogTest).
 */
object LanguageCatalog {

    /** Every translation shipped in res/values-*. Keep in sync with res/xml/locales_config.xml (checked by tests). */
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

    /** The supported language closest to [locale], or null when none is close. */
    fun match(locale: Locale?): AppLanguage? {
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
}
