package com.victorenache.habito.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private const val RIBBON_DAYS = 14

/**
 * The habit's recent history as a strip of day segments.
 * Filled where the day was completed, hollow for today while it's still open.
 */
@Composable
fun ConsistencyRibbon(
    completedDays: Set<Long>,
    today: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    val firstDay = today - (RIBBON_DAYS - 1)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (day in firstDay..today) {
            val isDone = day in completedDays
            val isToday = day == today

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .then(
                        when {
                            isDone -> Modifier.background(
                                color = color,
                                shape = RoundedCornerShape(2.dp)
                            )
                            isToday -> Modifier.border(
                                width = 1.dp,
                                color = color,
                                shape = RoundedCornerShape(2.dp)
                            )
                            else -> Modifier.background(
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(2.dp)
                            )
                        }
                    )
            )
        }
    }
}