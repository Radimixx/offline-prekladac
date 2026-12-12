package cz.offline.prekladac.data

import com.google.mlkit.nl.translate.TranslateLanguage
import java.text.Collator
import java.util.Locale

/**
 * Jazyk podporovaný ML Kit překladačem.
 * @param code BCP-47 kód používaný ML Kitem (např. "cs", "en").
 * @param displayName český název jazyka.
 */
data class Language(
    val code: String,
    val displayName: String
) {
    /** Locale pro hlasový výstup (TextToSpeech). */
    val locale: Locale get() = Locale.forLanguageTag(code)
}

/**
 * Katalog všech jazyků, které ML Kit On-Device Translation podporuje,
 * s českými názvy. Hlavní jazyky jsou vždy na začátku seznamu.
 */
object Languages {

    private val czechLocale: Locale = Locale.forLanguageTag("cs-CZ")

    /** Hlavní jazyky zobrazované nahoře v nabídkách. */
    val pinnedCodes: List<String> = listOf(
        TranslateLanguage.CZECH,
        TranslateLanguage.ENGLISH,
        TranslateLanguage.GERMAN,
        TranslateLanguage.SLOVAK,
        TranslateLanguage.POLISH,
        TranslateLanguage.SPANISH,
        TranslateLanguage.FRENCH,
        TranslateLanguage.ITALIAN,
        TranslateLanguage.UKRAINIAN,
        TranslateLanguage.RUSSIAN,
        TranslateLanguage.ARABIC
    )

    /** Ruční úpravy názvů tam, kde systémový název není ideální. */
    private val nameOverrides: Map<String, String> = mapOf(
        TranslateLanguage.ARABIC to "Arabština (spisovná)",
        TranslateLanguage.CHINESE to "Čínština",
        TranslateLanguage.TAGALOG to "Tagalština (filipínština)"
    )

    /** Všechny podporované jazyky – hlavní nahoře, ostatní abecedně dle češtiny. */
    val all: List<Language> by lazy {
        val collator = Collator.getInstance(czechLocale)
        val supported = TranslateLanguage.getAllLanguages().toSet()
        val pinned = pinnedCodes
            .filter { it in supported }
            .map { Language(it, nameFor(it)) }
        val others = supported
            .filterNot { it in pinnedCodes }
            .map { Language(it, nameFor(it)) }
            .sortedWith { a, b -> collator.compare(a.displayName, b.displayName) }
        pinned + others
    }

    val defaultSource: Language get() = byCode(TranslateLanguage.CZECH)
    val defaultTarget: Language get() = byCode(TranslateLanguage.ENGLISH)

    fun byCode(code: String): Language =
        all.firstOrNull { it.code == code } ?: Language(code, nameFor(code))

    fun nameFor(code: String): String {
        nameOverrides[code]?.let { return it }
        val name = Locale.forLanguageTag(code).getDisplayLanguage(czechLocale)
        if (name.isBlank()) return code
        return name.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(czechLocale) else char.toString()
        }
    }
}
