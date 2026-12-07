package com.victorenache.habito.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victorenache.habito.ui.theme.Ink
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.theme.asNumbers
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.settings
import org.jetbrains.compose.resources.painterResource

/**
 * The date with the settings gear, today's count ("2 / 5", the total dimmed)
 * and one short sentence about where the day stands.
 */
@Composable
fun TodayHeader(
    dateLabel: String,
    done: Int,
    total: Int,
    headline: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(Res.drawable.settings),
                    contentDescription = "Settings",
                    tint = InkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // No count before the first habit: "0 / 0" says nothing.
        if (total > 0) {
            Text(
                text = buildAnnotatedString {
                    append(done.toString())
                    withStyle(SpanStyle(color = InkMuted)) { append(" / $total") }
                },
                style = MaterialTheme.typography.displaySmall.asNumbers()
                    .copy(fontSize = 44.sp, lineHeight = 50.sp),
                color = Ink
            )
        }

        Text(
            text = headline,
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
            modifier = Modifier.padding(top = if (total > 0) 2.dp else 8.dp)
        )
    }
}
