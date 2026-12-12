package cz.offline.prekladac.data

import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/**
 * Repozitář pro samotný překlad přes ML Kit (běží zcela offline).
 * Udržuje jednu instanci Translatoru pro aktuální jazykový pár,
 * aby se model nenačítal při každém úhozu znovu.
 */
class TranslationRepository {

    private val mutex = Mutex()
    private var translator: Translator? = null
    private var currentPair: Pair<String, String>? = null

    /**
     * Přeloží text. Oba jazykové modely musí být již stažené,
     * jinak ML Kit vyhodí výjimku.
     */
    suspend fun translate(text: String, sourceCode: String, targetCode: String): String {
        if (text.isBlank()) return ""
        if (sourceCode == targetCode) return text

        val client = mutex.withLock {
            val pair = sourceCode to targetCode
            val existing = translator
            if (existing != null && currentPair == pair) {
                existing
            } else {
                existing?.close()
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(sourceCode)
                    .setTargetLanguage(targetCode)
                    .build()
                Translation.getClient(options).also {
                    translator = it
                    currentPair = pair
                }
            }
        }
        return client.translate(text).await()
    }

    /** Uvolní nativní prostředky překladače. */
    suspend fun close() {
        mutex.withLock {
            translator?.close()
            translator = null
            currentPair = null
        }
    }
}
