package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.BeitEntity
import com.example.data.local.PoemEntity
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

enum class RepeatModeOption(val label: String) {
    OFF("بدون تکرار"),
    COUPLET("تکرار بیت"),
    POEM("تکرار شعر")
}

data class PlaybackUiState(
    val currentPoemId: Long? = null,
    val currentPoemTitle: String = "",
    val currentPoemImage: String = "img_poem_cover",
    val currentPoemCategory: String = "",
    val currentPoemAudioSource: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasAudioLoaded: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val activeBeitIndex: Int = -1,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val shuffleEnabled: Boolean = false,
    val volume: Float = 1.0f,
    val errorMessage: String? = null
)

class ShahriarAudioController(private val context: Context) {

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var currentBeits: List<BeitEntity> = emptyList()
    private var playlistProvider: (() -> List<PoemEntity>)? = null
    private var onPoemChangedCallback: ((Long) -> Unit)? = null

    private val handler = Handler(Looper.getMainLooper())
    private val progressRunnable = object : Runnable {
        override fun run() {
            val ctrl = controller
            if (ctrl != null && _state.value.hasAudioLoaded) {
                val pos = ctrl.currentPosition.coerceAtLeast(0L)
                val dur = ctrl.duration.takeIf { it > 0L } ?: _state.value.durationMs
                val activeIdx = findActiveBeitIndex(pos)

                // تکرار خودکار بیت جاری در حالت RepeatModeOption.COUPLET
                if (_state.value.repeatMode == RepeatModeOption.COUPLET &&
                    ctrl.isPlaying &&
                    _state.value.activeBeitIndex in currentBeits.indices
                ) {
                    val lockedBeit = currentBeits[_state.value.activeBeitIndex]
                    if (lockedBeit.endTimeMs > lockedBeit.startTimeMs && pos >= lockedBeit.endTimeMs) {
                        ctrl.seekTo(lockedBeit.startTimeMs)
                    }
                }

                val effectiveIdx = if (_state.value.repeatMode == RepeatModeOption.COUPLET &&
                    _state.value.activeBeitIndex in currentBeits.indices
                ) {
                    _state.value.activeBeitIndex
                } else {
                    activeIdx
                }

                _state.update {
                    it.copy(
                        positionMs = pos,
                        durationMs = dur,
                        activeBeitIndex = effectiveIdx,
                        isPlaying = ctrl.isPlaying,
                        isBuffering = ctrl.playbackState == Player.STATE_BUFFERING
                    )
                }
            }
            handler.postDelayed(this, 160L)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = controller?.duration?.takeIf { d -> d > 0L } ?: it.durationMs
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                when (_state.value.repeatMode) {
                    RepeatModeOption.POEM -> {
                        controller?.seekTo(0L)
                        controller?.play()
                    }
                    RepeatModeOption.COUPLET -> {
                        val idx = _state.value.activeBeitIndex
                        val target = currentBeits.getOrNull(idx)?.startTimeMs ?: 0L
                        controller?.seekTo(target)
                        controller?.play()
                    }
                    RepeatModeOption.OFF -> {
                        playNextPoemIfAvailable()
                    }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "خطا در پخش فایل صوتی: فایل در دسترس نیست یا قالب آن پشتیبانی نمی‌شود."
                )
            }
        }
    }

    fun initialize(
        playlistProvider: () -> List<PoemEntity>,
        onPoemChanged: (Long) -> Unit
    ) {
        this.playlistProvider = playlistProvider
        this.onPoemChangedCallback = onPoemChanged
        if (controllerFuture != null) return

        val token = SessionToken(context, ComponentName(context, ShahriarAudioService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync().also { future ->
            future.addListener(
                {
                    runCatching {
                        val ctrl = future.get()
                        controller = ctrl
                        ctrl.addListener(playerListener)
                        ctrl.volume = _state.value.volume
                        ctrl.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
                        handler.post(progressRunnable)
                    }
                },
                ContextCompat.getMainExecutor(context)
            )
        }
    }

    fun updateCurrentBeits(poemId: Long, beits: List<BeitEntity>) {
        if (_state.value.currentPoemId == poemId || currentBeits.isEmpty()) {
            currentBeits = beits
        }
    }

    fun loadAndPlayPoem(poem: PoemEntity, beits: List<BeitEntity>, autoPlay: Boolean = true) {
        currentBeits = beits
        val localFile = poem.audioPath?.takeIf { it.isNotBlank() }?.let { File(it) }
        val playableUri: Uri? = when {
            localFile != null && localFile.exists() -> Uri.fromFile(localFile)
            !poem.remoteAudioUrl.isNullOrBlank() -> Uri.parse(poem.remoteAudioUrl)
            else -> null
        }

        if (playableUri == null) {
            _state.update {
                it.copy(
                    currentPoemId = poem.id,
                    currentPoemTitle = poem.title,
                    currentPoemImage = poem.imageResName,
                    currentPoemCategory = poem.category,
                    currentPoemAudioSource = "",
                    hasAudioLoaded = false,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L,
                    activeBeitIndex = -1,
                    errorMessage = "برای این شعر هنوز فایل صوتی واقعی ثبت نشده است."
                )
            }
            return
        }

        val ctrl = controller
        val metadata = MediaMetadata.Builder()
            .setTitle(poem.title)
            .setArtist("استاد شهریار")
            .setAlbumTitle(poem.category)
            .build()

        val mediaItem = MediaItem.Builder()
            .setMediaId(poem.id.toString())
            .setUri(playableUri)
            .setMediaMetadata(metadata)
            .build()

        _state.update {
            it.copy(
                currentPoemId = poem.id,
                currentPoemTitle = poem.title,
                currentPoemImage = poem.imageResName,
                currentPoemCategory = poem.category,
                currentPoemAudioSource = playableUri.toString(),
                hasAudioLoaded = true,
                positionMs = 0L,
                activeBeitIndex = if (beits.isNotEmpty()) 0 else -1,
                errorMessage = null
            )
        }

        if (ctrl != null) {
            ctrl.setMediaItem(mediaItem)
            ctrl.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
            ctrl.volume = _state.value.volume
            ctrl.prepare()
            if (autoPlay) ctrl.play()
        } else {
            _state.update {
                it.copy(errorMessage = "سرویس پخش صوت در حال راه‌اندازی است؛ چند لحظه بعد دوباره تلاش کنید.")
            }
        }
        onPoemChangedCallback?.invoke(poem.id)
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (!_state.value.hasAudioLoaded) return
        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            if (ctrl.playbackState == Player.STATE_ENDED) {
                ctrl.seekTo(0L)
            }
            ctrl.play()
        }
    }

    fun stop() {
        controller?.stop()
        controller?.seekTo(0L)
        _state.update {
            it.copy(
                isPlaying = false,
                positionMs = 0L,
                activeBeitIndex = -1
            )
        }
    }

    fun seekTo(positionMs: Long) {
        val ctrl = controller ?: return
        val maxDur = _state.value.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = positionMs.coerceIn(0L, maxDur)
        ctrl.seekTo(target)
        _state.update {
            it.copy(
                positionMs = target,
                activeBeitIndex = findActiveBeitIndex(target)
            )
        }
    }

    fun seekRelative(deltaMs: Long) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun seekToBeit(index: Int, playIfPaused: Boolean = false) {
        val beit = currentBeits.getOrNull(index) ?: return
        _state.update { it.copy(activeBeitIndex = index) }
        if (_state.value.hasAudioLoaded) {
            seekTo(beit.startTimeMs)
            if (playIfPaused && controller?.isPlaying == false) {
                controller?.play()
            }
        }
    }

    fun skipToNextBeit() {
        if (currentBeits.isEmpty()) return
        val next = (_state.value.activeBeitIndex + 1).coerceAtMost(currentBeits.lastIndex)
        seekToBeit(next)
    }

    fun skipToPreviousBeit() {
        if (currentBeits.isEmpty()) return
        val prev = (_state.value.activeBeitIndex - 1).coerceAtLeast(0)
        seekToBeit(prev)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        controller?.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.COUPLET
            RepeatModeOption.COUPLET -> RepeatModeOption.POEM
            RepeatModeOption.POEM -> RepeatModeOption.OFF
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        controller?.volume = clamped
        _state.update { it.copy(volume = clamped) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun playNextPoemIfAvailable() {
        val playable = playlistProvider?.invoke().orEmpty().filter {
            (!it.audioPath.isNullOrBlank() && File(it.audioPath).exists()) || !it.remoteAudioUrl.isNullOrBlank()
        }
        if (playable.isEmpty()) return
        val currentId = _state.value.currentPoemId
        val nextPoem = if (_state.value.shuffleEnabled && playable.size > 1) {
            playable.filter { it.id != currentId }.random()
        } else {
            val idx = playable.indexOfFirst { it.id == currentId }
            if (idx == -1) playable.first() else playable[(idx + 1) % playable.size]
        }
        onPoemChangedCallback?.invoke(nextPoem.id)
    }

    fun playPreviousPoemIfAvailable() {
        val playable = playlistProvider?.invoke().orEmpty().filter {
            (!it.audioPath.isNullOrBlank() && File(it.audioPath).exists()) || !it.remoteAudioUrl.isNullOrBlank()
        }
        if (playable.isEmpty()) return
        val currentId = _state.value.currentPoemId
        val idx = playable.indexOfFirst { it.id == currentId }
        val prevPoem = if (idx <= 0) playable.last() else playable[idx - 1]
        onPoemChangedCallback?.invoke(prevPoem.id)
    }

    private fun findActiveBeitIndex(positionMs: Long): Int {
        if (currentBeits.isEmpty()) return -1
        val exact = currentBeits.indexOfFirst { positionMs >= it.startTimeMs && positionMs < it.endTimeMs }
        if (exact != -1) return exact
        // Fallback: latest couplet whose start time has passed
        return currentBeits.indexOfLast { positionMs >= it.startTimeMs }.coerceAtLeast(0)
    }

    fun release() {
        handler.removeCallbacks(progressRunnable)
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
