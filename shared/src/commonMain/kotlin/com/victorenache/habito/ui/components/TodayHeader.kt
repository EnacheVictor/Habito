package com.victorenache.habito.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.victorenache.habito.ui.home.HabitWithStats
import com.victorenache.habito.ui.theme.parseHexColor

/**
 * Date, today's completion count, and one segment per habit.
 */
@Composable
fun TodayHeader(
    dateLabel: String,
    habits: List<HabitWithStats>,
    modifier: Modifier = Modifier
) {
    val done = habits.count { it.stats.isCompletedToday }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Text(
                text = done.toString(),
                style = MaterialTheme.typography.displaySmall
            )
            Text(
                text = "of ${habits.size} done today",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }

        if (habits.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                habits.forEach { item ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(
                                color = if (item.stats.isCompletedToday)
                                    parseHexColor(item.habit.colorHex)
                                else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
        }
    }
}