package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PoemDao {
    @Query("SELECT * FROM poems ORDER BY sort_order ASC, id ASC")
    fun observeAllPoems(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE id = :poemId LIMIT 1")
    fun observePoemById(poemId: Long): Flow<PoemEntity?>

    @Query("SELECT * FROM poems WHERE id = :poemId LIMIT 1")
    suspend fun getPoemById(poemId: Long): PoemEntity?

    @Query("SELECT * FROM poems ORDER BY sort_order ASC, id ASC")
    suspend fun getAllPoemsOnce(): List<PoemEntity>

    @Query("SELECT * FROM poems WHERE is_featured = 1 ORDER BY sort_order ASC")
    fun observeFeaturedPoems(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE is_favorite = 1 ORDER BY title ASC")
    fun observeFavoritePoems(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE last_read_at > 0 ORDER BY last_read_at DESC LIMIT 6")
    fun observeRecentPoems(): Flow<List<PoemEntity>>

    @Query("SELECT COUNT(*) FROM poems")
    suspend fun countPoems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoem(poem: PoemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoems(poems: List<PoemEntity>): List<Long>

    @Update
    suspend fun updatePoem(poem: PoemEntity)

    @Query("UPDATE poems SET is_favorite = :favorite WHERE id = :poemId")
    suspend fun setFavorite(poemId: Long, favorite: Boolean)

    @Query("UPDATE poems SET last_read_at = :timestamp WHERE id = :poemId")
    suspend fun updateLastRead(poemId: Long, timestamp: Long)

    @Query("UPDATE poems SET audio_path = :audioPath, remote_audio_url = :remoteUrl, audio_attribution = :attribution WHERE id = :poemId")
    suspend fun updateAudioSource(
        poemId: Long,
        audioPath: String?,
        remoteUrl: String?,
        attribution: String
    )

    @Query("UPDATE poems SET is_sample_timing = :isSample WHERE id = :poemId")
    suspend fun setSampleTiming(poemId: Long, isSample: Boolean)

    @Query(
        """
        SELECT DISTINCT p.* FROM poems p
        LEFT JOIN beits b ON b.poem_id = p.id
        WHERE p.title LIKE '%' || :query || '%'
           OR p.full_text LIKE '%' || :query || '%'
           OR p.category LIKE '%' || :query || '%'
           OR p.secondary_tags LIKE '%' || :query || '%'
           OR p.language LIKE '%' || :query || '%'
           OR b.first_hemistich LIKE '%' || :query || '%'
           OR b.second_hemistich LIKE '%' || :query || '%'
        ORDER BY p.sort_order ASC
        """
    )
    fun searchPoems(query: String): Flow<List<PoemEntity>>
}

@Dao
interface BeitDao {
    @Query("SELECT * FROM beits WHERE poem_id = :poemId ORDER BY couplet_number ASC")
    fun observeBeitsForPoem(poemId: Long): Flow<List<BeitEntity>>

    @Query("SELECT * FROM beits WHERE poem_id = :poemId ORDER BY couplet_number ASC")
    suspend fun getBeitsForPoem(poemId: Long): List<BeitEntity>

    @Query("SELECT * FROM beits WHERE is_favorite = 1 ORDER BY poem_id ASC, couplet_number ASC")
    fun observeFavoriteBeits(): Flow<List<BeitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeits(beits: List<BeitEntity>)

    @Query("UPDATE beits SET is_favorite = :favorite WHERE id = :beitId")
    suspend fun setFavorite(beitId: Long, favorite: Boolean)

    @Query("UPDATE beits SET start_time_ms = :startMs, end_time_ms = :endMs WHERE id = :beitId")
    suspend fun updateTimestamps(beitId: Long, startMs: Long, endMs: Long)

    @Transaction
    suspend fun saveAllTimestamps(updates: List<Triple<Long, Long, Long>>) {
        updates.forEach { (beitId, startMs, endMs) ->
            updateTimestamps(beitId, startMs, endMs)
        }
    }

    @Query(
        """
        SELECT * FROM beits
        WHERE first_hemistich LIKE '%' || :query || '%'
           OR second_hemistich LIKE '%' || :query || '%'
        ORDER BY poem_id ASC, couplet_number ASC
        LIMIT 40
        """
    )
    fun searchBeits(query: String): Flow<List<BeitEntity>>
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY updated_at DESC")
    fun observeAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE poem_id = :poemId LIMIT 1")
    fun observeDownloadForPoem(poemId: Long): Flow<DownloadEntity?>

    @Query("SELECT * FROM downloads WHERE poem_id = :poemId LIMIT 1")
    suspend fun getDownloadForPoem(poemId: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE poem_id = :poemId")
    suspend fun deleteByPoemId(poemId: Long)
}
