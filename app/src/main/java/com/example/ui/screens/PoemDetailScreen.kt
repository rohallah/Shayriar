package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.audio.RepeatModeOption
import com.example.data.local.BeitEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadStatus
import com.example.data.local.PoemEntity
import com.example.data.local.ReaderFontOption
import com.example.ui.components.ShamsaDivider
import com.example.ui.components.formatTimeMs
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.HighlightCoupletBorderDark
import com.example.ui.theme.HighlightCoupletBorderLight
import com.example.ui.theme.HighlightCoupletDark
import com.example.ui.theme.HighlightCoupletLight
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoemDetailScreen(
    poem: PoemEntity?,
    beits: List<BeitEntity>,
    downloadState: DownloadEntity?,
    playbackState: PlaybackUiState,
    readerFont: ReaderFontOption,
    fontSizeSp: Float,
    onBack: () -> Unit,
    onTogglePoemFavorite: (PoemEntity) -> Unit,
    onToggleBeitFavorite: (BeitEntity) -> Unit,
    onFontSelected: (ReaderFontOption) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onPlayThisPoem: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onSeekToBeit: (Int) -> Unit,
    onPrevBeit: () -> Unit,
    onNextBeit: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    onImportLocalAudio: (Long, android.net.Uri) -> Unit,
    onDownloadAudioUrl: (Long, String) -> Unit,
    onSaveTimestamp: (Long, Long, Long, Long) -> Unit,
    onAutoDistributeTimestamps: (Long, Long) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var showFontSheet by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showTimestampSheet by remember { mutableStateOf(false) }
    var autoScrollReading by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && poem != null) {
            onImportLocalAudio(poem.id, uri)
        }
    }

    val isCurrentPoemLoaded = poem != null && playbackState.currentPoemId == poem.id
    val hasPlayableAudio = poem != null && (
        (!poem.audioPath.isNullOrBlank() && File(poem.audioPath).exists()) ||
            !poem.remoteAudioUrl.isNullOrBlank()
        )
    val activeBeitIdx = if (isCurrentPoemLoaded) playbackState.activeBeitIndex else -1

    // Automatic scroll to the currently recited couplet when audio plays
    LaunchedEffect(activeBeitIdx, isCurrentPoemLoaded, playbackState.isPlaying) {
        if (isCurrentPoemLoaded && activeBeitIdx in beits.indices) {
            listState.animateScrollToItem(index = activeBeitIdx + 1)
        }
    }

    // Optional gentle auto-scroll reading mode (works even without audio!)
    LaunchedEffect(autoScrollReading, beits.size) {
        while (autoScrollReading) {
            delay(38L)
            if (listState.canScrollForward) {
                listState.scroll { scrollBy(2.2f) }
            } else {
                autoScrollReading = false
            }
        }
    }

    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val highlightBg = if (isDark) HighlightCoupletDark else HighlightCoupletLight
    val highlightBorder = if (isDark) HighlightCoupletBorderDark else HighlightCoupletBorderLight

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Top App Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = poem?.title ?: "در حال بارگذاری...",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (poem != null) {
                        Text(
                            text = "${poem.category} • ${poem.language}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = { showFontSheet = true },
                    modifier = Modifier.testTag("reader_font_button")
                ) {
                    Icon(Icons.Default.TextFields, contentDescription = "تنظیم فونت و اندازه")
                }
                IconButton(
                    onClick = { autoScrollReading = !autoScrollReading },
                    modifier = Modifier.testTag("reader_autoscroll_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.UnfoldMore,
                        contentDescription = "اسکرول خودکار مطالعه",
                        tint = if (autoScrollReading) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (poem != null) {
                    IconButton(
                        onClick = { showTimestampSheet = true },
                        modifier = Modifier.testTag("reader_timestamp_button")
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = "ویرایش زمان‌بندی ابیات")
                    }
                    IconButton(
                        onClick = { onTogglePoemFavorite(poem) },
                        modifier = Modifier.testTag("reader_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (poem.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (poem.isFavorite) "حذف از علاقه‌مندی" else "افزودن به علاقه‌مندی",
                            tint = if (poem.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (poem == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("شعر یافت نشد.", style = MaterialTheme.typography.bodyLarge)
            }
            return@Column
        }

        // Scrollable Couplets List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Literary header card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = poem.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hasPlayableAudio) {
                            "برای رفتن به هر بیت روی آن لمس کنید • هماهنگی هوشمند صوت فعال است"
                        } else {
                            "بدون فایل صوتی • مطالعه آرام یا اتصال فایل صوتی واقعی استاد شهریار"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (poem.isSampleTiming) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "زمان‌بندی ابیات: مقدار نمونه (قابل تنظیم دقیق)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    ShamsaDivider(modifier = Modifier.padding(horizontal = 32.dp, vertical = 6.dp))
                }
            }

            // Couplets (ابيات)
            itemsIndexed(beits, key = { _, beit -> beit.id }) { index, beit ->
                val isActive = index == activeBeitIdx
                val bgColor by animateColorAsState(
                    targetValue = if (isActive) highlightBg else MaterialTheme.colorScheme.surface,
                    animationSpec = tween(260),
                    label = "coupletBg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isActive) highlightBorder else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    animationSpec = tween(260),
                    label = "coupletBorder"
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("couplet_card_${beit.coupletNumber}")
                        .clickable {
                            if (isCurrentPoemLoaded) {
                                onSeekToBeit(index)
                            } else if (hasPlayableAudio) {
                                onPlayThisPoem(poem.id)
                            }
                        },
                    shape = RoundedCornerShape(18.dp),
                    color = bgColor,
                    tonalElevation = if (isActive) 4.dp else 1.dp,
                    border = BorderStroke(if (isActive) 1.8.dp else 1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isActive) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = beit.coupletNumber.toPersianDigits(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) MaterialTheme.colorScheme.onSecondary
                                        else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                if (isActive) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "در حال خوانش",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Text(
                                text = "${formatTimeMs(beit.startTimeMs)} - ${formatTimeMs(beit.endTimeMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = beit.firstHemistich,
                            fontFamily = readerFont.toFontFamily(),
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.85f).sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = beit.secondHemistich,
                            fontFamily = readerFont.toFontFamily(),
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.85f).sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(
                                onClick = {
                                    val text = "${beit.firstHemistich}\n${beit.secondHemistich}\n— استاد شهریار (${poem.title})"
                                    copyToClipboard(context, text)
                                    onMessage("بیت در حافظه کپی شد.")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "کپی بیت",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val text = "${beit.firstHemistich}\n${beit.secondHemistich}\n— استاد شهریار (${poem.title})"
                                    shareText(context, text)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "اشتراک‌گذاری بیت",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onToggleBeitFavorite(beit) }) {
                                Icon(
                                    imageVector = if (beit.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "ذخیره بیت در علاقه‌مندی‌ها",
                                    tint = if (beit.isFavorite) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Download Progress Strip if downloading
        if (downloadState?.status == DownloadStatus.DOWNLOADING.name) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "در حال دانلود فایل صوتی: ${downloadState.progressPercent.toPersianDigits()}٪",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { downloadState.progressPercent / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Synchronized Audio Dock (or Graceful Empty-Audio Action Bar)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (hasPlayableAudio) {
                    val dur = if (isCurrentPoemLoaded) playbackState.durationMs else 0L
                    val pos = if (isCurrentPoemLoaded) playbackState.positionMs else 0L
                    val remaining = (dur - pos).coerceAtLeast(0L)

                    Slider(
                        value = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { fraction ->
                            if (dur > 0L) onSeekTo((fraction * dur).toLong())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("reader_audio_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatTimeMs(pos), style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = if (isCurrentPoemLoaded) "باقی‌مانده: ${formatTimeMs(remaining)}" else "آماده پخش",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = {
                            val nextSpeed = when {
                                playbackState.playbackSpeed < 0.9f -> 1.0f
                                playbackState.playbackSpeed < 1.15f -> 1.25f
                                playbackState.playbackSpeed < 1.4f -> 1.5f
                                else -> 0.75f
                            }
                            onSpeedChange(nextSpeed)
                        }) {
                            Text("${playbackState.playbackSpeed}x".toPersianDigits())
                        }
                        IconButton(onClick = onPrevBeit) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "بیت قبلی")
                        }
                        IconButton(onClick = { onSeekRelative(-10_000L) }) {
                            Icon(Icons.Default.Replay10, contentDescription = "۱۰ ثانیه عقب")
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("reader_play_pause_button")
                                .clickable {
                                    if (isCurrentPoemLoaded) onTogglePlayPause() else onPlayThisPoem(poem.id)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isCurrentPoemLoaded && playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "پخش یا توقف",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onSeekRelative(10_000L) }) {
                            Icon(Icons.Default.Forward10, contentDescription = "۱۰ ثانیه جلو")
                        }
                        IconButton(onClick = onNextBeit) {
                            Icon(Icons.Default.SkipNext, contentDescription = "بیت بعدی")
                        }
                        IconButton(onClick = onOpenFullPlayer) {
                            Icon(Icons.Default.OpenInFull, contentDescription = "باز کردن مدیاپلیر کامل")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (playbackState.repeatMode) {
                                RepeatModeOption.OFF -> "تکرار: خاموش"
                                RepeatModeOption.COUPLET -> "تکرار: بیت جاری"
                                RepeatModeOption.POEM -> "تکرار: کل شعر"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCycleRepeat() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        Text(
                            text = "تغییر فایل صوتی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAudioDialog = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    // Graceful No-Audio Dock
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "متن کامل شعر آماده مطالعه است",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "برای شنیدن و هایلایت هماهنگ، فایل صوتی واقعی را متصل کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { showAudioDialog = true },
                            modifier = Modifier.testTag("reader_attach_audio_button")
                        ) {
                            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("افزودن صوت")
                        }
                    }
                }
            }
        }
    }

    // Font & Reader Display Settings Sheet
    if (showFontSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFontSheet = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding()
            ) {
                Text("تنظیمات خوانش و قلم فارسی", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(14.dp))
                Text("انتخاب قلم شعر", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderFontOption.entries.forEach { option ->
                        FilterChip(
                            selected = readerFont == option,
                            onClick = { onFontSelected(option) },
                            label = { Text(option.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "اندازه قلم: ${fontSizeSp.toInt().toPersianDigits()} واحد",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = fontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 14f..30f
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "نمونه نمایش: آمدی جانم به قربانت ولی حالا چرا",
                    fontFamily = readerFont.toFontFamily(),
                    fontSize = fontSizeSp.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Attach Real Audio Dialog (Local Picker OR Direct HTTPS Download)
    if (showAudioDialog && poem != null) {
        AlertDialog(
            onDismissRequest = { showAudioDialog = false },
            title = { Text("افزودن فایل صوتی واقعی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.audio_notice_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            showAudioDialog = false
                            audioPicker.launch(arrayOf("audio/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AudioFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("انتخاب فایل صوتی از حافظه دستگاه")
                    }
                    HorizontalDivider()
                    Text("یا دانلود مستقیم از نشانی اینترنتی:", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = { Text("https://example.com/shahriar.mp3") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (urlInput.isNotBlank()) {
                            onDownloadAudioUrl(poem.id, urlInput)
                            showAudioDialog = false
                            urlInput = ""
                        }
                    },
                    enabled = urlInput.isNotBlank()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("دانلود و ذخیره")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAudioDialog = false }) {
                    Text("بستن")
                }
            }
        )
    }

    // Interactive Couplet Timestamp Sync Sheet
    if (showTimestampSheet && poem != null) {
        ModalBottomSheet(
            onDismissRequest = { showTimestampSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("زمان‌بندی دقیق ابیات (Timestamp)", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "حین پخش صدا، برای ثبت زمان شروع هر بیت دکمه «ثبت زمان» را لمس کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isCurrentPoemLoaded && playbackState.durationMs > 0L) {
                        IconButton(
                            onClick = {
                                onAutoDistributeTimestamps(poem.id, playbackState.durationMs)
                            }
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = "توزیع خودکار")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(beits, key = { _, b -> "ts_${b.id}" }) { idx, beit ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "بیت ${beit.coupletNumber.toPersianDigits()}: ${beit.firstHemistich}",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "شروع: ${formatTimeMs(beit.startTimeMs)}  •  پایان: ${formatTimeMs(beit.endTimeMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(
                                        onClick = {
                                            val captured = if (isCurrentPoemLoaded && playbackState.hasAudioLoaded) {
                                                playbackState.positionMs
                                            } else {
                                                idx * 8_000L
                                            }
                                            val nextStart = beits.getOrNull(idx + 1)?.startTimeMs
                                                ?.takeIf { it > captured + 500L }
                                                ?: (captured + 8_000L)
                                            onSaveTimestamp(poem.id, beit.id, captured, nextStart)
                                        }
                                    ) {
                                        Text(
                                            if (isCurrentPoemLoaded && playbackState.hasAudioLoaded) "ثبت زمان فعلی" else "پیش‌فرض (+۸ثانیه)"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("بیت استاد شهریار", text))
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری شعر"))
}
