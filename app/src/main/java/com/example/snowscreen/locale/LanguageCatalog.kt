package com.hoangbinhan.snowscreen.locale

import java.util.Locale

/** A language the app is translated into. [tag] is a BCP 47 tag, [nativeName] how its speakers write it. */
data class AppLanguage(val tag: String, val nativeName: String)

/**
 * The app's translations and how a phone locale maps onto them. Plain Kotlin with no Android classes,
 * so it is covered by JVM unit tests (see LanguageCatalogTest).
 */
object LanguageCatalog {

    /**
     * Every translation shipped in res/values-*, in the order the language picker lists them: countries
     * where it snows (Snow Screen's main audience) first, then the rest by how widely they are spoken.
     * Keep in sync with res/xml/locales_config.xml (checked by tests).
     */
    val all: List<AppLanguage> = listOf(
        // Snowiest markets first: Russia and the CIS, then Central and Eastern Europe.
        AppLanguage("ru", "Русский"),
        AppLanguage("uk", "Українська"),
        AppLanguage("kk", "Қазақша"),
        AppLanguage("be", "Беларуская"),
        AppLanguage("ky", "Кыргызча"),
        AppLanguage("ro", "Română"),
        AppLanguage("pl", "Polski"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("en", "English"),

        // Nordic and Baltic countries, Czechia and Slovakia.
        AppLanguage("fi", "Suomi"),
        AppLanguage("sv", "Svenska"),
        AppLanguage("nb", "Norsk bokmål"),
        AppLanguage("da", "Dansk"),
        AppLanguage("is", "Íslenska"),
        AppLanguage("et", "Eesti"),
        AppLanguage("lv", "Latviešu"),
        AppLanguage("lt", "Lietuvių"),
        AppLanguage("cs", "Čeština"),
        AppLanguage("sk", "Slovenčina"),

        // Other places with real winters: Japan, Korea, Central Asia, the Balkans, the Caucasus, Turkey, China, Western Europe.
        AppLanguage("ja", "日本語"),
        AppLanguage("ko", "한국어"),
        AppLanguage("uz", "Oʻzbekcha"),
        AppLanguage("tg", "Тоҷикӣ"),
        AppLanguage("mn", "Монгол"),
        AppLanguage("hu", "Magyar"),
        AppLanguage("sl", "Slovenščina"),
        AppLanguage("hr", "Hrvatski"),
        AppLanguage("sr", "Српски"),
        AppLanguage("mk", "Македонски"),
        AppLanguage("bg", "Български"),
        AppLanguage("ka", "ქართული"),
        AppLanguage("hy", "Հայերեն"),
        AppLanguage("az", "Azərbaycan"),
        AppLanguage("tr", "Türkçe"),
        AppLanguage("zh-CN", "简体中文"),
        AppLanguage("zh-TW", "繁體中文"),
        AppLanguage("fr", "Français"),
        AppLanguage("it", "Italiano"),
        AppLanguage("nl", "Nederlands"),

        // Then the biggest languages elsewhere, by number of speakers.
        AppLanguage("es", "Español"),
        AppLanguage("pt-BR", "Português (Brasil)"),
        AppLanguage("pt-PT", "Português (Portugal)"),
        AppLanguage("hi", "हिन्दी"),
        AppLanguage("ar", "العربية"),
        AppLanguage("id", "Bahasa Indonesia"),
        AppLanguage("vi", "Tiếng Việt"),
        AppLanguage("th", "ไทย"),
        AppLanguage("bn", "বাংলা"),
        AppLanguage("ur", "اردو"),
        AppLanguage("fa", "فارسی"),
        AppLanguage("ms", "Bahasa Melayu"),
        AppLanguage("el", "Ελληνικά"),
        AppLanguage("he", "עברית"),
        AppLanguage("sq", "Shqip"),
        AppLanguage("ca", "Català"),
        AppLanguage("sw", "Kiswahili"),
        AppLanguage("ta", "தமிழ்")
    )

    /** Old ISO codes Java still reports for some languages. */
    private val legacyCodes = mapOf("in" to "id", "iw" to "he", "no" to "nb")

    /** The supported language closest to [locale], or null when none is close. */
    fun match(locale: Locale?): AppLanguage? {
        locale ?: return null
        val lang = legacyCodes[locale.language] ?: locale.language
        if (lang.isEmpty()) return null
        if (lang == "zh") {
            val traditional = locale.script == "Hant" ||
                locale.country in setOf("TW", "HK", "MO")
            return all.first { it.tag == if (traditional) "zh-TW" else "zh-CN" }
        }
        // An exact regional match first (pt-PT), then the language alone or its first regional variant.
        return all.firstOrNull { it.tag == "$lang-${locale.country}" }
            ?: all.firstOrNull { it.tag == lang || it.tag.substringBefore('-') == lang }
    }

    /**
     * Picker order: [all], with the phone's own language ([device], when the app has it) moved to the
     * top so most people find it without scrolling.
     */
    fun pickerOrder(device: AppLanguage?): List<AppLanguage> =
        if (device == null || device !in all) all else listOf(device) + (all - device)
}
