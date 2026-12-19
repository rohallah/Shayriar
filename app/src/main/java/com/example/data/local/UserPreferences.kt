package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode { SYSTEM, LIGHT, DARK }
enum class ReaderFontOption(val displayName: String) {
    VAZIRMATN("وزیرمتن (مدرن)"),
    NOTO_NASKH("نسخ ادبی"),
    AMIRI("امیری (کلاسیک)")
}

class UserPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("shahriar_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        runCatching {
            AppThemeMode.valueOf(prefs.getString("theme_mode", AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name)
        }.getOrDefault(AppThemeMode.SYSTEM)
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _readerFont = MutableStateFlow(
        runCatching {
            ReaderFontOption.valueOf(
                prefs.getString("reader_font", ReaderFontOption.NOTO_NASKH.name)
                    ?: ReaderFontOption.NOTO_NASKH.name
            )
        }.getOrDefault(ReaderFontOption.NOTO_NASKH)
    )
    val readerFont: StateFlow<ReaderFontOption> = _readerFont.asStateFlow()

    private val _fontSizeSp = MutableStateFlow(prefs.getFloat("font_size_sp", 19f))
    val fontSizeSp: StateFlow<Float> = _fontSizeSp.asStateFlow()

    private val _lastPoemId = MutableStateFlow(prefs.getLong("last_poem_id", -1L))
    val lastPoemId: StateFlow<Long> = _lastPoemId.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun setReaderFont(font: ReaderFontOption) {
        _readerFont.value = font
        prefs.edit().putString("reader_font", font.name).apply()
    }

    fun setFontSizeSp(size: Float) {
        val clamped = size.coerceIn(14f, 30f)
        _fontSizeSp.value = clamped
        prefs.edit().putFloat("font_size_sp", clamped).apply()
    }

    fun setLastPoemId(poemId: Long) {
        _lastPoemId.value = poemId
        prefs.edit().putLong("last_poem_id", poemId).apply()
    }
}
