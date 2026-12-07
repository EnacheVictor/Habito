package com.victorenache.habito.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.victorenache.habito.ui.TopLevelDestination
import com.victorenache.habito.ui.theme.Ink
import com.victorenache.habito.ui.theme.InkMuted
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.chart_column
import habito.shared.generated.resources.house
import habito.shared.generated.resources.sparkles
import org.jetbrains.compose.resources.painterResource
import com.victorenache.habito.ui.theme.HabitoShapes

@Composable
fun HabitoBottomBar(
    current: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = destination == current
            // Neutral on purpose: colour belongs to the habits.
            val tint = if (selected) Ink else InkMuted

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(HabitoShapes.Row)
                    .clickable { onSelect(destination) }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painter = painterResource(iconFor(destination)),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = destination.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tint
                )
            }
        }
    }
}

private fun iconFor(destination: TopLevelDestination) = when (destination) {
    TopLevelDestination.TODAY -> Res.drawable.house
    TopLevelDestination.COACH -> Res.drawable.sparkles
    TopLevelDestination.STATS -> Res.drawable.chart_column
}