package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "poems",
    indices = [
        Index(value = ["category"]),
        Index(value = ["language"]),
        Index(value = ["is_favorite"])
    ]
)
data class PoemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    @ColumnInfo(name = "full_text") val fullText: String,
    val language: String,
    val category: String,
    @ColumnInfo(name = "secondary_tags") val secondaryTags: String = "",
    @ColumnInfo(name = "audio_path") val audioPath: String? = null,
    @ColumnInfo(name = "remote_audio_url") val remoteAudioUrl: String? = null,
    @ColumnInfo(name = "audio_attribution") val audioAttribution: String = "",
    @ColumnInfo(name = "image_res_name") val imageResName: String = "img_poem_cover",
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean = false,
    @ColumnInfo(name = "is_featured") val isFeatured: Boolean = false,
    @ColumnInfo(name = "is_sample_timing") val isSampleTiming: Boolean = true,
    @ColumnInfo(name = "last_read_at") val lastReadAt: Long = 0L,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0
)

@Entity(
    tableName = "beits",
    foreignKeys = [
        ForeignKey(
            entity = PoemEntity::class,
            parentColumns = ["id"],
            childColumns = ["poem_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["poem_id"]),
        Index(value = ["poem_id", "start_time_ms", "end_time_ms"])
    ]
)
data class BeitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "poem_id") val poemId: Long,
    @ColumnInfo(name = "couplet_number") val coupletNumber: Int,
    @ColumnInfo(name = "first_hemistich") val firstHemistich: String,
    @ColumnInfo(name = "second_hemistich") val secondHemistich: String,
    @ColumnInfo(name = "start_time_ms") val startTimeMs: Long = 0L,
    @ColumnInfo(name = "end_time_ms") val endTimeMs: Long = 0L,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean = false
)

enum class DownloadStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED,
    LOCAL_IMPORTED,
    FAILED
}

@Entity(
    tableName = "downloads",
    foreignKeys = [
        ForeignKey(
            entity = PoemEntity::class,
            parentColumns = ["id"],
            childColumns = ["poem_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["poem_id"], unique = true),
        Index(value = ["status"])
    ]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "poem_id") val poemId: Long,
    @ColumnInfo(name = "file_path") val filePath: String = "",
    @ColumnInfo(name = "source_url") val sourceUrl: String = "",
    @ColumnInfo(name = "file_size_bytes") val fileSizeBytes: Long = 0L,
    @ColumnInfo(name = "duration_ms") val durationMs: Long = 0L,
    val status: String = DownloadStatus.NOT_DOWNLOADED.name,
    @ColumnInfo(name = "progress_percent") val progressPercent: Int = 0,
    @ColumnInfo(name = "error_message") val errorMessage: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L
)
