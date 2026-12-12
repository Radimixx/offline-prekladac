package cz.offline.prekladac.data

import androidx.room.withTransaction
import cz.offline.prekladac.data.db.AppDatabase
import cz.offline.prekladac.data.db.TranslationEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repozitář pro historii překladů a frázovník (oblíbené) uložené v Room.
 */
class HistoryRepository(
    private val database: AppDatabase
) {
    private val dao = database.translationDao()

    fun observeHistory(): Flow<List<TranslationEntity>> = dao.observeHistory(MAX_HISTORY)

    fun observeFavorites(): Flow<List<TranslationEntity>> = dao.observeFavorites()

    fun observeEntry(sourceLang: String, targetLang: String, sourceText: String): Flow<TranslationEntity?> =
        dao.observeEntry(sourceLang, targetLang, sourceText)

    /**
     * Uloží nebo aktualizuje překlad. Stejný text se stejným jazykovým párem
     * se neduplikuje – pouze se aktualizuje čas a výsledek.
     * @param favorite null = zachovat stávající stav oblíbenosti.
     */
    suspend fun save(
        sourceLang: String,
        targetLang: String,
        sourceText: String,
        translatedText: String,
        favorite: Boolean?
    ) {
        if (sourceText.isBlank() || translatedText.isBlank()) return
        database.withTransaction {
            val now = System.currentTimeMillis()
            val existing = dao.find(sourceLang, targetLang, sourceText)
            if (existing != null) {
                dao.update(
                    existing.copy(
                        translatedText = translatedText,
                        timestamp = now,
                        isFavorite = favorite ?: existing.isFavorite
                    )
                )
            } else {
                dao.insert(
                    TranslationEntity(
                        sourceLang = sourceLang,
                        targetLang = targetLang,
                        sourceText = sourceText,
                        translatedText = translatedText,
                        isFavorite = favorite ?: false,
                        timestamp = now
                    )
                )
            }
            dao.trimHistory(MAX_HISTORY)
        }
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)

    suspend fun delete(id: Long) = dao.deleteById(id)

    /** Smaže historii, ale ponechá oblíbené položky (frázovník). */
    suspend fun clearHistory() = dao.clearNonFavorites()

    companion object {
        const val MAX_HISTORY = 300
    }
}
