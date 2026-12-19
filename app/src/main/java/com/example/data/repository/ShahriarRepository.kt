package com.example.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.local.BeitEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadStatus
import com.example.data.local.PoemCatalogSeed
import com.example.data.local.PoemEntity
import com.example.data.local.ShahriarDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class ShahriarRepository(
    private val context: Context,
    private val database: ShahriarDatabase
) {
    private val poemDao = database.poemDao()
    private val beitDao = database.beitDao()
    private val downloadDao = database.downloadDao()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val audioDir: File
        get() = File(context.filesDir, "audio").apply { if (!exists()) mkdirs() }

    val allPoems: Flow<List<PoemEntity>> = poemDao.observeAllPoems()
    val featuredPoems: Flow<List<PoemEntity>> = poemDao.observeFeaturedPoems()
    val favoritePoems: Flow<List<PoemEntity>> = poemDao.observeFavoritePoems()
    val recentPoems: Flow<List<PoemEntity>> = poemDao.observeRecentPoems()
    val favoriteBeits: Flow<List<BeitEntity>> = beitDao.observeFavoriteBeits()
    val allDownloads: Flow<List<DownloadEntity>> = downloadDao.observeAllDownloads()

    fun observePoem(poemId: Long): Flow<PoemEntity?> = poemDao.observePoemById(poemId)
    fun observeBeits(poemId: Long): Flow<List<BeitEntity>> = beitDao.observeBeitsForPoem(poemId)
    fun observeDownload(poemId: Long): Flow<DownloadEntity?> = downloadDao.observeDownloadForPoem(poemId)
    fun searchPoems(query: String): Flow<List<PoemEntity>> = poemDao.searchPoems(query)
    fun searchBeits(query: String): Flow<List<BeitEntity>> = beitDao.searchBeits(query)

    suspend fun getPoemById(poemId: Long): PoemEntity? = poemDao.getPoemById(poemId)
    suspend fun getAllPoemsOnce(): List<PoemEntity> = poemDao.getAllPoemsOnce()
    suspend fun getBeitsForPoem(poemId: Long): List<BeitEntity> = beitDao.getBeitsForPoem(poemId)

    suspend fun seedDatabaseIfNeeded() = withContext(Dispatchers.IO) {
        if (poemDao.countPoems() > 0) return@withContext

        PoemCatalogSeed.poems.forEach { seed ->
            val fullText = seed.couplets.joinToString("\n") { (first, second) ->
                "$first\n$second"
            }
            val poemId = poemDao.insertPoem(
                PoemEntity(
                    title = seed.title,
                    fullText = fullText,
                    language = seed.language,
                    category = seed.category,
                    secondaryTags = seed.secondaryTags,
                    audioPath = null,
                    remoteAudioUrl = null,
                    audioAttribution = seed.audioAttribution,
                    imageResName = seed.imageResName,
                    isFavorite = seed.isFeatured && seed.sortOrder <= 2,
                    isFeatured = seed.isFeatured,
                    isSampleTiming = true,
                    lastReadAt = 0L,
                    sortOrder = seed.sortOrder
                )
            )
            // Sample timing evenly spaced (9s per couplet) — clearly marked editable until real audio is attached
            val beits = seed.couplets.mapIndexed { idx, (first, second) ->
                val startMs = idx * 9_000L
                val endMs = startMs + 9_000L
                BeitEntity(
                    poemId = poemId,
                    coupletNumber = idx + 1,
                    firstHemistich = first,
                    secondHemistich = second,
                    startTimeMs = startMs,
                    endTimeMs = endMs,
                    isFavorite = false
                )
            }
            beitDao.insertBeits(beits)
        }
    }

    suspend fun togglePoemFavorite(poemId: Long, current: Boolean) = withContext(Dispatchers.IO) {
        poemDao.setFavorite(poemId, !current)
    }

    suspend fun toggleBeitFavorite(beitId: Long, current: Boolean) = withContext(Dispatchers.IO) {
        beitDao.setFavorite(beitId, !current)
    }

    suspend fun markPoemRead(poemId: Long) = withContext(Dispatchers.IO) {
        poemDao.updateLastRead(poemId, System.currentTimeMillis())
    }

    suspend fun saveCoupletTimestamp(poemId: Long, beitId: Long, startMs: Long, endMs: Long) =
        withContext(Dispatchers.IO) {
            val safeStart = startMs.coerceAtLeast(0L)
            val safeEnd = endMs.coerceAtLeast(safeStart + 500L)
            beitDao.updateTimestamps(beitId, safeStart, safeEnd)
            poemDao.setSampleTiming(poemId, false)
        }

    suspend fun saveBatchTimestamps(poemId: Long, updates: List<Triple<Long, Long, Long>>) =
        withContext(Dispatchers.IO) {
            beitDao.saveAllTimestamps(updates)
            poemDao.setSampleTiming(poemId, false)
        }

    suspend fun autoDistributeTimestamps(poemId: Long, totalDurationMs: Long) =
        withContext(Dispatchers.IO) {
            val beits = beitDao.getBeitsForPoem(poemId)
            if (beits.isEmpty() || totalDurationMs <= 0L) return@withContext
            val perCouplet = (totalDurationMs / beits.size).coerceAtLeast(1000L)
            val updates = beits.mapIndexed { idx, beit ->
                val start = idx * perCouplet
                val end = if (idx == beits.lastIndex) totalDurationMs else (idx + 1) * perCouplet
                Triple(beit.id, start, end)
            }
            beitDao.saveAllTimestamps(updates)
            poemDao.setSampleTiming(poemId, false)
        }

    /**
     * وارد کردن فایل صوتی واقعی از حافظه دستگاه بدون نیاز به مجوزهای سنگین ذخیره‌سازی
     * فایل به حافظه اختصاصی برنامه (filesDir/audio) کپی و در جدول downloads ثبت می‌شود.
     */
    suspend fun importLocalAudioFile(
        poemId: Long,
        uri: Uri,
        attribution: String = "فایل صوتی واردشده از حافظه دستگاه"
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val targetFile = File(audioDir, "poem_${poemId}_local.m4a")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("دسترسی به فایل صوتی ممکن نشد")

            if (!targetFile.exists() || targetFile.length() == 0L) {
                error("فایل صوتی خالی یا نامعتبر است")
            }

            val durationMs = extractAudioDurationMs(targetFile.absolutePath)
            poemDao.updateAudioSource(
                poemId = poemId,
                audioPath = targetFile.absolutePath,
                remoteUrl = null,
                attribution = attribution
            )
            downloadDao.upsertDownload(
                DownloadEntity(
                    poemId = poemId,
                    filePath = targetFile.absolutePath,
                    sourceUrl = uri.toString(),
                    fileSizeBytes = targetFile.length(),
                    durationMs = durationMs,
                    status = DownloadStatus.LOCAL_IMPORTED.name,
                    progressPercent = 100,
                    errorMessage = null,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (durationMs > 0L) {
                val poem = poemDao.getPoemById(poemId)
                if (poem?.isSampleTiming == true) {
                    autoDistributeTimestamps(poemId, durationMs)
                }
            }
            targetFile
        }
    }

    /**
     * دانلود واقعی فایل صوتی از نشانی مستقیم HTTPS/HTTP در حافظه اختصاصی برنامه با گزارش پیشرفت
     */
    suspend fun downloadAudioFromUrl(
        poemId: Long,
        url: String,
        attribution: String = "فایل صوتی دانلودشده برای پخش آفلاین"
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("نشانی باید با http یا https آغاز شود"))
        }

        downloadDao.upsertDownload(
            DownloadEntity(
                poemId = poemId,
                filePath = "",
                sourceUrl = cleanUrl,
                fileSizeBytes = 0L,
                status = DownloadStatus.DOWNLOADING.name,
                progressPercent = 0,
                errorMessage = null,
                updatedAt = System.currentTimeMillis()
            )
        )

        val result = runCatching {
            val request = Request.Builder().url(cleanUrl).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("خطا در دریافت فایل (کد ${response.code})")
                }
                val body = response.body ?: error("پاسخ سرور خالی بود")
                val totalBytes = body.contentLength()
                val extension = when {
                    cleanUrl.endsWith(".m4a", ignoreCase = true) -> "m4a"
                    cleanUrl.endsWith(".ogg", ignoreCase = true) -> "ogg"
                    cleanUrl.endsWith(".wav", ignoreCase = true) -> "wav"
                    else -> "mp3"
                }
                val targetFile = File(audioDir, "poem_${poemId}.$extension")
                var bytesReadTotal = 0L
                var lastProgress = -1

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            bytesReadTotal += read
                            val progress = if (totalBytes > 0L) {
                                ((bytesReadTotal * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            } else {
                                50
                            }
                            if (progress != lastProgress) {
                                lastProgress = progress
                                downloadDao.upsertDownload(
                                    DownloadEntity(
                                        poemId = poemId,
                                        filePath = targetFile.absolutePath,
                                        sourceUrl = cleanUrl,
                                        fileSizeBytes = bytesReadTotal,
                                        status = DownloadStatus.DOWNLOADING.name,
                                        progressPercent = progress,
                                        updatedAt = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    }
                }

                val durationMs = extractAudioDurationMs(targetFile.absolutePath)
                poemDao.updateAudioSource(
                    poemId = poemId,
                    audioPath = targetFile.absolutePath,
                    remoteUrl = cleanUrl,
                    attribution = attribution
                )
                downloadDao.upsertDownload(
                    DownloadEntity(
                        poemId = poemId,
                        filePath = targetFile.absolutePath,
                        sourceUrl = cleanUrl,
                        fileSizeBytes = targetFile.length(),
                        durationMs = durationMs,
                        status = DownloadStatus.DOWNLOADED.name,
                        progressPercent = 100,
                        errorMessage = null,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                if (durationMs > 0L) {
                    val poem = poemDao.getPoemById(poemId)
                    if (poem?.isSampleTiming == true) {
                        autoDistributeTimestamps(poemId, durationMs)
                    }
                }
                targetFile
            }
        }

        result.onFailure { err ->
            downloadDao.upsertDownload(
                DownloadEntity(
                    poemId = poemId,
                    sourceUrl = cleanUrl,
                    status = DownloadStatus.FAILED.name,
                    progressPercent = 0,
                    errorMessage = err.localizedMessage ?: "خطا در دانلود فایل صوتی",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

        result
    }

    suspend fun removeAudioForPoem(poemId: Long) = withContext(Dispatchers.IO) {
        val download = downloadDao.getDownloadForPoem(poemId)
        val poem = poemDao.getPoemById(poemId)
        listOfNotNull(download?.filePath, poem?.audioPath)
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { path ->
                val f = File(path)
                if (f.exists() && f.parentFile?.absolutePath == audioDir.absolutePath) {
                    f.delete()
                }
            }
        downloadDao.deleteByPoemId(poemId)
        poemDao.updateAudioSource(
            poemId = poemId,
            audioPath = null,
            remoteUrl = null,
            attribution = "بدون فایل صوتی — آماده اتصال فایل صوتی واقعی استاد شهریار"
        )
    }

    suspend fun clearAllDownloadedAudio() = withContext(Dispatchers.IO) {
        audioDir.listFiles()?.forEach { it.delete() }
        poemDao.getAllPoemsOnce().forEach { poem ->
            if (poem.audioPath != null) {
                poemDao.updateAudioSource(
                    poemId = poem.id,
                    audioPath = null,
                    remoteUrl = poem.remoteAudioUrl,
                    attribution = "بدون فایل صوتی — آماده اتصال فایل صوتی واقعی استاد شهریار"
                )
            }
            downloadDao.deleteByPoemId(poem.id)
        }
    }

    fun getTotalStorageBytes(): Long {
        return audioDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun extractAudioDurationMs(path: String): Long {
        return runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(path)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            retriever.release()
            durationStr?.toLongOrNull() ?: 0L
        }.getOrDefault(0L)
    }
}
