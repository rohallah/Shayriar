package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.PlaybackUiState
import com.example.audio.ShahriarAudioController
import com.example.data.local.AppThemeMode
import com.example.data.local.BeitEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.PoemEntity
import com.example.data.local.ReaderFontOption
import com.example.data.local.UserPreferences
import com.example.data.repository.ShahriarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PoemSortOption(val label: String) {
    DEFAULT("مرتب‌سازی موضوعی"),
    ALPHABETICAL("حروف الفبا")
}

class ShahriarViewModel(
    private val repository: ShahriarRepository,
    val preferences: UserPreferences,
    val audioController: ShahriarAudioController
) : ViewModel() {

    val allPoems: StateFlow<List<PoemEntity>> = repository.allPoems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val featuredPoems: StateFlow<List<PoemEntity>> = repository.featuredPoems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritePoems: StateFlow<List<PoemEntity>> = repository.favoritePoems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentPoems: StateFlow<List<PoemEntity>> = repository.recentPoems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteBeits: StateFlow<List<BeitEntity>> = repository.favoriteBeits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDownloads: StateFlow<List<DownloadEntity>> = repository.allDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackState: StateFlow<PlaybackUiState> = audioController.state
    val themeMode: StateFlow<AppThemeMode> = preferences.themeMode
    val readerFont: StateFlow<ReaderFontOption> = preferences.readerFont
    val fontSizeSp: StateFlow<Float> = preferences.fontSizeSp
    val lastPoemId: StateFlow<Long> = preferences.lastPoemId

    private val _selectedCategory = MutableStateFlow("همه")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(PoemSortOption.DEFAULT)
    val sortOption: StateFlow<PoemSortOption> = _sortOption.asStateFlow()

    private val _totalStorageBytes = MutableStateFlow(0L)
    val totalStorageBytes: StateFlow<Long> = _totalStorageBytes.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val filteredPoems: StateFlow<List<PoemEntity>> = combine(
        allPoems,
        _selectedCategory,
        _searchQuery,
        _sortOption
    ) { poems, category, query, sort ->
        val trimmed = query.trim()
        val byCategory = if (category == "همه") {
            poems
        } else {
            poems.filter { poem ->
                poem.category == category ||
                    poem.language == category ||
                    poem.secondaryTags.split(",").any { it.trim() == category } ||
                    (category == "اشعار ترکی آذری" && poem.language == "ترکی آذری") ||
                    (category == "اشعار فارسی" && poem.language == "فارسی")
            }
        }
        val byQuery = if (trimmed.isEmpty()) {
            byCategory
        } else {
            byCategory.filter { poem ->
                poem.title.contains(trimmed, ignoreCase = true) ||
                    poem.fullText.contains(trimmed, ignoreCase = true) ||
                    poem.category.contains(trimmed, ignoreCase = true) ||
                    poem.secondaryTags.contains(trimmed, ignoreCase = true) ||
                    poem.language.contains(trimmed, ignoreCase = true)
            }
        }
        when (sort) {
            PoemSortOption.DEFAULT -> byQuery.sortedWith(compareBy({ it.sortOrder }, { it.id }))
            PoemSortOption.ALPHABETICAL -> byQuery.sortedBy { it.title }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.seedDatabaseIfNeeded()
            refreshStorageUsage()
        }
        audioController.initialize(
            playlistProvider = { allPoems.value },
            onPoemChanged = { nextPoemId ->
                if (nextPoemId != playbackState.value.currentPoemId) {
                    viewModelScope.launch {
                        val poem = repository.getPoemById(nextPoemId) ?: return@launch
                        val beits = repository.getBeitsForPoem(nextPoemId)
                        audioController.loadAndPlayPoem(poem, beits, autoPlay = true)
                    }
                }
            }
        )
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSortOption() {
        _sortOption.value = if (_sortOption.value == PoemSortOption.DEFAULT) {
            PoemSortOption.ALPHABETICAL
        } else {
            PoemSortOption.DEFAULT
        }
    }

    fun cycleThemeMode() {
        val next = when (themeMode.value) {
            AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
            AppThemeMode.LIGHT -> AppThemeMode.DARK
            AppThemeMode.DARK -> AppThemeMode.SYSTEM
        }
        preferences.setThemeMode(next)
    }

    fun setThemeMode(mode: AppThemeMode) = preferences.setThemeMode(mode)
    fun setReaderFont(font: ReaderFontOption) = preferences.setReaderFont(font)
    fun setFontSizeSp(size: Float) = preferences.setFontSizeSp(size)

    fun observePoem(poemId: Long) = repository.observePoem(poemId)
    fun observeBeits(poemId: Long) = repository.observeBeits(poemId)
    fun observeDownload(poemId: Long) = repository.observeDownload(poemId)

    fun onOpenPoem(poemId: Long) {
        preferences.setLastPoemId(poemId)
        viewModelScope.launch {
            repository.markPoemRead(poemId)
            val poem = repository.getPoemById(poemId)
            val beits = repository.getBeitsForPoem(poemId)
            if (poem != null) {
                audioController.updateCurrentBeits(poemId, beits)
            }
        }
    }

    fun playPoem(poemId: Long) {
        viewModelScope.launch {
            val poem = repository.getPoemById(poemId) ?: return@launch
            val beits = repository.getBeitsForPoem(poemId)
            audioController.loadAndPlayPoem(poem, beits, autoPlay = true)
        }
    }

    fun togglePoemFavorite(poem: PoemEntity) {
        viewModelScope.launch {
            repository.togglePoemFavorite(poem.id, poem.isFavorite)
        }
    }

    fun toggleBeitFavorite(beit: BeitEntity) {
        viewModelScope.launch {
            repository.toggleBeitFavorite(beit.id, beit.isFavorite)
        }
    }

    fun importLocalAudio(poemId: Long, uri: Uri) {
        viewModelScope.launch {
            _statusBanner.value = "در حال ذخیره فایل صوتی در حافظه اختصاصی برنامه..."
            val result = repository.importLocalAudioFile(poemId, uri)
            refreshStorageUsage()
            result.onSuccess {
                _statusBanner.value = "فایل صوتی واقعی با موفقیت اضافه شد و آماده پخش آفلاین است."
                playPoem(poemId)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "خطا در افزودن فایل صوتی"
            }
        }
    }

    fun downloadAudioFromUrl(poemId: Long, url: String) {
        viewModelScope.launch {
            _statusBanner.value = "شروع دانلود فایل صوتی..."
            val result = repository.downloadAudioFromUrl(poemId, url)
            refreshStorageUsage()
            result.onSuccess {
                _statusBanner.value = "دانلود کامل شد؛ اکنون بدون اینترنت قابل پخش است."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "دانلود ناموفق بود."
            }
        }
    }

    fun removeAudio(poemId: Long) {
        viewModelScope.launch {
            if (playbackState.value.currentPoemId == poemId) {
                audioController.stop()
            }
            repository.removeAudioForPoem(poemId)
            refreshStorageUsage()
            _statusBanner.value = "فایل صوتی آفلاین این شعر حذف شد."
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            audioController.stop()
            repository.clearAllDownloadedAudio()
            refreshStorageUsage()
            _statusBanner.value = "حافظه فایل‌های صوتی آفلاین پاک‌سازی شد."
        }
    }

    fun saveBeitTimestamp(poemId: Long, beitId: Long, startMs: Long, endMs: Long) {
        viewModelScope.launch {
            repository.saveCoupletTimestamp(poemId, beitId, startMs, endMs)
            val updated = repository.getBeitsForPoem(poemId)
            audioController.updateCurrentBeits(poemId, updated)
            _statusBanner.value = "زمان‌بندی بیت در پایگاه‌داده ذخیره شد."
        }
    }

    fun autoDistributeTimestamps(poemId: Long, totalDurationMs: Long) {
        viewModelScope.launch {
            repository.autoDistributeTimestamps(poemId, totalDurationMs)
            val updated = repository.getBeitsForPoem(poemId)
            audioController.updateCurrentBeits(poemId, updated)
            _statusBanner.value = "زمان‌بندی ابیات بر اساس مدت فایل صوتی توزیع شد."
        }
    }

    fun refreshStorageUsage() {
        _totalStorageBytes.value = repository.getTotalStorageBytes()
    }

    fun showMessage(message: String) {
        _statusBanner.value = message
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
    }

    class Factory(
        private val repository: ShahriarRepository,
        private val preferences: UserPreferences,
        private val audioController: ShahriarAudioController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShahriarViewModel(repository, preferences, audioController) as T
        }
    }
}
