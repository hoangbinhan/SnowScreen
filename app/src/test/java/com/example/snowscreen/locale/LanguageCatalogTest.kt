package com.hoangbinhan.snowscreen.locale

import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageCatalogTest {

    // Gradle runs unit tests from the module folder (app/).
    private val moduleDir = File(".").let { if (File(it, "src/main/res").isDirectory) it else File("app") }
    private val resDir = File(moduleDir, "src/main/res")

    @Test
    fun phoneLocalesMapToTheirTranslation() {
        assertEquals("vi", LanguageCatalog.match(Locale.forLanguageTag("vi-VN"))?.tag)
        assertEquals("ru", LanguageCatalog.match(Locale.forLanguageTag("ru-KZ"))?.tag)
        assertEquals("ro", LanguageCatalog.match(Locale.forLanguageTag("ro-MD"))?.tag)
        assertEquals("pt-PT", LanguageCatalog.match(Locale.forLanguageTag("pt-PT"))?.tag)
        assertEquals("pt-BR", LanguageCatalog.match(Locale.forLanguageTag("pt-BR"))?.tag)
        assertEquals("pt-BR", LanguageCatalog.match(Locale.forLanguageTag("pt-AO"))?.tag)
        assertEquals("he", LanguageCatalog.match(Locale("iw", "IL"))?.tag)
        assertEquals("nb", LanguageCatalog.match(Locale("no", "NO"))?.tag)
        assertEquals("fi", LanguageCatalog.match(Locale.forLanguageTag("fi-FI"))?.tag)
        assertEquals("sv", LanguageCatalog.match(Locale.forLanguageTag("sv-FI"))?.tag)
        assertEquals("sw", LanguageCatalog.match(Locale.forLanguageTag("sw-KE"))?.tag)
        assertEquals("id", LanguageCatalog.match(Locale("in", "ID"))?.tag)
        assertEquals("zh-TW", LanguageCatalog.match(Locale.forLanguageTag("zh-Hant-HK"))?.tag)
        assertEquals("zh-TW", LanguageCatalog.match(Locale.forLanguageTag("zh-TW"))?.tag)
        assertEquals("zh-CN", LanguageCatalog.match(Locale.forLanguageTag("zh-Hans-SG"))?.tag)
        assertNull(LanguageCatalog.match(Locale.forLanguageTag("yo-NG")))
        assertNull(LanguageCatalog.match(null))
    }

    @Test
    fun everyChoiceMatchesItself() {
        LanguageCatalog.all.forEach {
            assertEquals(it.tag, LanguageCatalog.match(Locale.forLanguageTag(it.tag))?.tag)
        }
    }

    @Test
    fun snowyMarketsComeFirst() {
        val tags = LanguageCatalog.all.map { it.tag }
        assertEquals(listOf("ru", "uk", "kk", "be", "ky"), tags.take(5))
        assertEquals(tags.size, tags.toSet().size)
        // Every snowy-country language sits above the big languages of warm places.
        val lastSnowy = listOf("fi", "sv", "nb", "is", "et", "ja", "ko", "mn").maxOf { tags.indexOf(it) }
        val firstWarm = listOf("es", "pt-BR", "hi", "ar", "id", "vi", "th").minOf { tags.indexOf(it) }
        assertTrue(lastSnowy < firstWarm)
    }

    @Test
    fun pickerPutsThePhoneLanguageFirst() {
        val vietnamese = LanguageCatalog.match(Locale.forLanguageTag("vi-VN"))
        val order = LanguageCatalog.pickerOrder(vietnamese)
        assertEquals("vi", order.first().tag)
        assertEquals(LanguageCatalog.all.size, order.size)
        assertEquals(LanguageCatalog.all.toSet(), order.toSet())
        assertEquals(LanguageCatalog.all, LanguageCatalog.pickerOrder(null))
        assertEquals(LanguageCatalog.all, LanguageCatalog.pickerOrder(LanguageCatalog.all.first()))
    }

    @Test
    fun everyTranslationHasEveryString() {
        val english = stringNames(File(resDir, "values"))
        LanguageCatalog.all.filter { it.tag != "en" }.forEach { language ->
            val folder = File(resDir, "values-" + resourceQualifier(language.tag))
            val missing = english - stringNames(folder)
            assertTrue("${folder.name} is missing $missing", missing.isEmpty())
        }
    }

    @Test
    fun everyChoiceShipsATranslation() {
        LanguageCatalog.all.filter { it.tag != "en" }.forEach { language ->
            val folder = File(resDir, "values-" + resourceQualifier(language.tag))
            assertTrue("Missing ${folder.name} for ${language.tag}", folder.isDirectory)
        }
    }

    @Test
    fun localeConfigListsExactlyTheChoices() {
        val config = File(resDir, "xml/locales_config.xml").readText()
        val listed = Regex("""<locale\s+android:name="([^"]+)"""").findAll(config).map { it.groupValues[1] }.toSet()
        assertEquals(LanguageCatalog.all.map { it.tag }.toSet(), listed)
    }

    @Test
    fun playKeepsEveryTranslationOnThePhone() {
        // Language splits make Google Play install only the phone's own languages; the in-app picker
        // then has nothing to switch to. See specs/007-language-switch-fix.
        val gradle = File(moduleDir, "build.gradle.kts").readText()
        assertTrue(Regex("""language\s*\{\s*enableSplit\s*=\s*false""").containsMatchIn(gradle))
    }

    private fun stringNames(folder: File): Set<String> =
        folder.listFiles { f -> f.name.endsWith(".xml") }.orEmpty().flatMap { file ->
            Regex("""<string\s+name="([^"]+)"""").findAll(file.readText()).map { it.groupValues[1] }.toList()
        }.toSet()

    /** "pt-BR" -> "pt-rBR"; Android still names the Indonesian folder "in" and the Hebrew one "iw". */
    private fun resourceQualifier(tag: String): String {
        val parts = tag.split('-')
        val lang = when (parts[0]) { "id" -> "in"; "he" -> "iw"; else -> parts[0] }
        return if (parts.size > 1) "$lang-r${parts[1]}" else lang
    }
}
