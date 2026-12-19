package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import java.util.Locale

private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun Int.toPersianDigits(): String = this.toString().toPersianDigits()

fun Long.toPersianDigits(): String = this.toString().toPersianDigits()

fun String.toPersianDigits(): String = buildString(length) {
    for (ch in this@toPersianDigits) {
        if (ch in '0'..'9') append(persianDigits[ch - '0']) else append(ch)
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds).toPersianDigits()
}

fun formatStorageSize(bytes: Long): String {
    return when {
        bytes <= 0L -> "۰ بایت"
        bytes < 1024L -> "${bytes.toPersianDigits()} بایت"
        bytes < 1024L * 1024L -> {
            val kb = bytes / 1024.0
            String.format(Locale.US, "%.1f کیلوبایت", kb).toPersianDigits()
        }
        else -> {
            val mb = bytes / (1024.0 * 1024.0)
            String.format(Locale.US, "%.2f مگابایت", mb).toPersianDigits()
        }
    }
}

@DrawableRes
fun resolvePoemDrawable(resName: String): Int = when (resName) {
    "img_heydarbaba" -> R.drawable.img_heydarbaba
    "img_persian_banner" -> R.drawable.img_persian_banner
    "img_shahriar_portrait" -> R.drawable.img_shahriar_portrait
    else -> R.drawable.img_poem_cover
}
