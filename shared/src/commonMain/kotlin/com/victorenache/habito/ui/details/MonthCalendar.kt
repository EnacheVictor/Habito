package com.victorenache.habito.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import com.victorenache.habito.ui.theme.HabitoShapes

/**
 * One month of the habit's history. Cells fill in proportion to how much
 * of that day's target was met, so partial days stay visible.
 */
@Composable
fun MonthCalendar(
    monthStart: LocalDate,
    today: Long,
    countByDay: Map<Long, Int>,
    targetPerDay: Int,
    color: Color,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    /** ISO weekday of the first column (1 = Monday, 7 = Sunday). */
    weekStartsOn: Int = 1
) {
    val firstEpochDay = monthStart.toEpochDays()
    val daysInMonth = monthStart.daysInMonth()
    // How many blanks before day one, counted from the first column's weekday.
    val leadingBlanks = (monthStart.dayOfWeek.isoDayNumber - weekStartsOn + 7) % 7
    val weekdayLabels = List(7) { WEEKDAY_INITIALS[(weekStartsOn - 1 + it) % 7] }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HabitoShapes.Card)
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArrowButton("‹", onPrevMonth)
            Text(
                text = "${monthStart.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${monthStart.year}",
                style = MaterialTheme.typography.titleMedium
            )
            ArrowButton("›", onNextMonth)
        }

        Spacer(Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Six rows of seven covers every possible month layout.
        var dayCounter = 0
        repeat(6) { week ->
            if (week * 7 < leadingBlanks + daysInMonth) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(7) { slot ->
                        val cellIndex = week * 7 + slot
                        if (cellIndex < leadingBlanks || dayCounter >= daysInMonth) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val dayOfMonth = dayCounter + 1
                            val epochDay = firstEpochDay + dayCounter
                            DayCell(
                                dayOfMonth = dayOfMonth,
                                epochDay = epochDay,
                                today = today,
                                count = countByDay[epochDay] ?: 0,
                                target = targetPerDay,
                                color = color,
                                onClick = { onDayClick(epochDay) },
                                modifier = Modifier.weight(1f)
                            )
                            dayCounter++
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
            }
        }

        Text(
            text = "Tap any day to fix a missed log.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DayCell(
    dayOfMonth: Int,
    epochDay: Long,
    today: Long,
    count: Int,
    target: Int,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFuture = epochDay > today
    val isToday = epochDay == today
    val fraction = if (target > 0) (count.toFloat() / target).coerceIn(0f, 1f) else 0f

    val background = when {
        isFuture -> MaterialTheme.colorScheme.background
        fraction >= 1f -> color
        fraction > 0f -> color.copy(alpha = 0.25f + fraction * 0.55f)
        else -> MaterialTheme.colorScheme.outline
    }

    val textColor = when {
        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        fraction >= 1f -> MaterialTheme.colorScheme.background
        else -> MaterialTheme.colorScheme.onBackground
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(HabitoShapes.Small)
            .background(background)
            .then(
                if (isToday && fraction < 1f)
                    Modifier.border(1.5.dp, color, HabitoShapes.Small)
                else Modifier
            )
            .clickable(enabled = !isFuture, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = dayOfMonth.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isToday && fraction < 1f) color else textColor
        )
    }
}

@Composable
private fun ArrowButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Number of days in the month that [this] date belongs to. */
private fun LocalDate.daysInMonth(): Int {
    val nextMonth = if (month.number == 12) {
        LocalDate(year + 1, 1, 1)
    } else {
        LocalDate(year, month.number + 1, 1)
    }
    return (nextMonth.toEpochDays() - LocalDate(year, month.number, 1).toEpochDays()).toInt()
}

/** Monday-first initials, indexed by ISO weekday - 1. */
private val WEEKDAY_INITIALS = listOf("M", "T", "W", "T", "F", "S", "S")
