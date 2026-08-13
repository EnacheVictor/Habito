package com.victorenache.habito.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private const val MAX_RIBBON_DAYS = 14

/**
 * The habit's history so far, one segment per day since it was created,
 * capped at [MAX_RIBBON_DAYS]. Grows with the habit instead of showing
 * empty slots from day one.
 */
@Composable
fun ConsistencyRibbon(
    completedDays: Set<Long>,
    today: Long,
    createdEpochDay: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    val daysAlive = (today - createdEpochDay + 1).coerceIn(1, MAX_RIBBON_DAYS.toLong()).toInt()
    val firstDay = today - (daysAlive - 1)
    val isFull = daysAlive == MAX_RIBBON_DAYS

    Row(
        modifier = if (isFull) modifier.fillMaxWidth() else modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (day in firstDay..today) {
            val isDone = day in completedDays
            val isToday = day == today

            Box(
                modifier = Modifier
                    .then(if (isFull) Modifier.weight(1f) else Modifier.width(18.dp))
                    .height(14.dp)
                    .then(
                        when {
                            isDone -> Modifier.background(color, RoundedCornerShape(3.dp))
                            isToday -> Modifier.border(1.dp, color, RoundedCornerShape(3.dp))
                            else -> Modifier.background(
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(3.dp)
                            )
                        }
                    )
            )
        }
    }
}