package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * نشانگر تذهیب و گره‌چینی ایرانی هشت‌پر به‌عنوان عنصر تزئینی ظریف در بالای صفحه و جداکننده‌های ادبی
 */
@Composable
fun ShamsaDivider(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.secondary
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = accentColor.copy(alpha = 0.35f)
        )
        ShamsaEmblem(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .size(22.dp),
            color = accentColor
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = accentColor.copy(alpha = 0.35f)
        )
    }
}

@Composable
fun ShamsaEmblem(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension / 2f
        val innerR = outerR * 0.48f
        val points = 8
        val path = Path()
        for (i in 0 until points * 2) {
            val angle = Math.toRadians((i * 360.0 / (points * 2)) - 90.0)
            val r = if (i % 2 == 0) outerR else innerR
            val x = center.x + (r * cos(angle)).toFloat()
            val y = center.y + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = color.copy(alpha = 0.22f))
        drawPath(path = path, color = color, style = Stroke(width = 1.6f))
        drawCircle(color = color, radius = outerR * 0.2f, center = center)
    }
}

/**
 * پس‌زمینه هندسی لطیف الهام‌گرفته از کاشی‌کاری ایرانی برای بخش‌های برجسته
 */
@Composable
fun SubtleTileworkBand(
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val step = 36f
        val cy = size.height / 2f
        var x = 0f
        while (x < size.width + step) {
            val path = Path().apply {
                moveTo(x, cy - 10f)
                lineTo(x + 12f, cy)
                lineTo(x, cy + 10f)
                lineTo(x - 12f, cy)
                close()
            }
            drawPath(path, lineColor, style = Stroke(width = 1.4f))
            x += step
        }
    }
}
