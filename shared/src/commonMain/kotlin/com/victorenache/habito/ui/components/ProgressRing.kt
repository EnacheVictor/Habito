package com.victorenache.habito.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.victorenache.habito.ui.theme.Canvas

@Composable
fun ProgressRing(
    progress: Int,
    target: Int,
    color: Color,
    isDone: Boolean,
    onClick: () -> Unit
) {
    val fraction = if (target > 0) (progress.toFloat() / target).coerceIn(0f, 1f) else 0f
    val trackColor = MaterialTheme.colorScheme.outline

    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(enabled = !isDone, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isDone) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(color, CircleShape)
            )
            Text(
                text = "✓",
                color = Canvas,
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(30.dp)) {
                val stroke = 2.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke)
                )

                if (fraction > 0f) {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            if (fraction == 0f) {
                Text(
                    text = "+",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}