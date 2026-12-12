package cz.offline.prekladac.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationDao {

    @Query("SELECT * FROM translations ORDER BY timestamp DESC LIMIT :limit")
    fun observeHistory(limit: Int): Flow<List<TranslationEntity>>

    @Query("SELECT * FROM translations WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun observeFavorites(): Flow<List<TranslationEntity>>

    @Query(
        "SELECT * FROM translations WHERE sourceLang = :sourceLang AND targetLang = :targetLang " +
            "AND sourceText = :sourceText LIMIT 1"
    )
    fun observeEntry(sourceLang: String, targetLang: String, sourceText: String): Flow<TranslationEntity?>

    @Query(
        "SELECT * FROM translations WHERE sourceLang = :sourceLang AND targetLang = :targetLang " +
            "AND sourceText = :sourceText LIMIT 1"
    )
    suspend fun find(sourceLang: String, targetLang: String, sourceText: String): TranslationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: TranslationEntity): Long

    @Update
    suspend fun update(entity: TranslationEntity)

    @Query("UPDATE translations SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM translations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM translations WHERE isFavorite = 0")
    suspend fun clearNonFavorites()

    /** Ponechá jen posledních [keep] položek historie (oblíbené se nemažou nikdy). */
    @Query(
        "DELETE FROM translations WHERE isFavorite = 0 AND id NOT IN " +
            "(SELECT id FROM translations ORDER BY timestamp DESC LIMIT :keep)"
    )
    suspend fun trimHistory(keep: Int)
}
