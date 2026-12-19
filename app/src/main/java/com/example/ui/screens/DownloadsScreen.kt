package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadStatus
import com.example.data.local.PoemEntity
import com.example.ui.components.formatStorageSize
import com.example.ui.components.formatTimeMs
import com.example.ui.components.toPersianDigits
import java.io.File

@Composable
fun DownloadsScreen(
    allPoems: List<PoemEntity>,
    downloads: List<DownloadEntity>,
    totalStorageBytes: Long,
    onImportLocalAudio: (Long, Uri) -> Unit,
    onDownloadFromUrl: (Long, String) -> Unit,
    onDeleteAudio: (Long) -> Unit,
    onClearAll: () -> Unit,
    onOpenAndPlayPoem: (Long) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var pendingImportPoemId by remember { mutableStateOf<Long?>(null) }
    var urlDialogPoem by remember { mutableStateOf<PoemEntity?>(null) }
    var urlInput by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val downloadMap = remember(downloads) { downloads.associateBy { it.poemId } }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val poemId = pendingImportPoemId
        if (uri != null && poemId != null) {
            onImportLocalAudio(poemId, uri)
        }
        pendingImportPoemId = null
    }

    val offlineCount = allPoems.count { !it.audioPath.isNullOrBlank() && File(it.audioPath).exists() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "مدیریت صوت و پخش آفلاین",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "ذخیره فایل‌های صوتی واقعی در حافظه اختصاصی برنامه بدون نیاز به اینترنت",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Storage Summary Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "حافظه مصرف‌شده: ${formatStorageSize(totalStorageBytes)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${offlineCount.toPersianDigits()} شعر دارای صوت آفلاین آماده",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
                if (totalStorageBytes > 0L) {
                    TextButton(onClick = { showClearConfirm = true }) {
                        Text("پاک‌سازی")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(allPoems, key = { "dl_${it.id}" }) { poem ->
                val dl = downloadMap[poem.id]
                val hasFile = !poem.audioPath.isNullOrBlank() && File(poem.audioPath).exists()
                val isDownloading = dl?.status == DownloadStatus.DOWNLOADING.name

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = poem.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        isDownloading -> "در حال دانلود (${dl.progressPercent.toPersianDigits()}٪)..."
                                        hasFile -> {
                                            val sizeLabel = formatStorageSize(dl?.fileSizeBytes ?: File(poem.audioPath!!).length())
                                            val durLabel = if ((dl?.durationMs ?: 0L) > 0L) " • ${formatTimeMs(dl!!.durationMs)}" else ""
                                            "آفلاین آماده • $sizeLabel$durLabel"
                                        }
                                        dl?.status == DownloadStatus.FAILED.name -> dl.errorMessage ?: "خطا در دانلود"
                                        else -> "بدون فایل صوتی محلی"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        hasFile -> MaterialTheme.colorScheme.primary
                                        dl?.status == DownloadStatus.FAILED.name -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (hasFile) {
                                Icon(
                                    imageVector = Icons.Default.OfflinePin,
                                    contentDescription = "آماده پخش آفلاین",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (isDownloading) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (dl.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasFile) {
                                Button(
                                    onClick = { onOpenAndPlayPoem(poem.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("پخش آفلاین")
                                }
                                IconButton(onClick = { onDeleteAudio(poem.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "حذف فایل صوتی",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        pendingImportPoemId = poem.id
                                        audioPicker.launch(arrayOf("audio/*"))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("از دستگاه")
                                }
                                OutlinedButton(
                                    onClick = { urlDialogPoem = poem },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("از نشانی وب")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (urlDialogPoem != null) {
        val target = urlDialogPoem!!
        AlertDialog(
            onDismissRequest = { urlDialogPoem = null },
            title = { Text("دانلود صوت برای «${target.title}»") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("https://example.com/audio.mp3") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDownloadFromUrl(target.id, urlInput)
                        urlInput = ""
                        urlDialogPoem = null
                    },
                    enabled = urlInput.isNotBlank()
                ) {
                    Text("شروع دانلود")
                }
            },
            dismissButton = {
                TextButton(onClick = { urlDialogPoem = null }) { Text("انصراف") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("پاک‌سازی حافظه آفلاین") },
            text = { Text("آیا مطمئن هستید که می‌خواهید تمام فایل‌های صوتی ذخیره‌شده در حافظه برنامه حذف شوند؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll()
                        showClearConfirm = false
                    }
                ) { Text("حذف همه") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("انصراف") }
            }
        )
    }
}
