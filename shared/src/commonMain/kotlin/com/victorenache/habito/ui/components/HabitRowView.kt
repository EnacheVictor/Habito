package com.victorenache.habito.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.victorenache.habito.ui.theme.HabitoShapes
import com.victorenache.habito.ui.theme.Ink
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.theme.SurfaceRow
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.check
import habito.shared.generated.resources.plus
import org.jetbrains.compose.resources.painterResource

/**
 * The habit row, the one place it's drawn: Today and the form preview.
 *
 * A [HabitoShapes.Row] surface on [SurfaceRow] whose background fills from the
 * left with [color] at 20%, [fraction] wide. Done today shows a check; otherwise
 * a 34dp plus circle at 16% that calls [onCheckIn]. Without [onClick] the row is
 * a static preview: nothing reacts to touch.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitRowView(
    iconKey: String,
    name: String,
    subtitle: String,
    color: Color,
    fraction: Float,
    doneToday: Boolean,
    /** The period's goal is met: the subtitle (the streak) takes the habit colour. */
    goalMet: Boolean,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onCheckIn: (() -> Unit)? = null
) {
    val fill by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "rowFill"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(HabitoShapes.Row)
            .background(SurfaceRow)
            .then(
                if (onClick != null) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                else Modifier
            )
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fill)
                    .background(color.copy(alpha = 0.20f))
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HabitIconView(key = iconKey, tint = color)

            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = MaterialTheme.typography.titleMedium, color = Ink)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (goalMet) color else InkMuted
                )
            }

            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                if (doneToday) {
                    Icon(
                        painter = painterResource(Res.drawable.check),
                        contentDescription = "Done today",
                        tint = color,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.16f))
                            .then(if (onCheckIn != null) Modifier.clickable(onClick = onCheckIn) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.plus),
                            contentDescription = if (onCheckIn != null) "Check in $name" else null,
                            tint = color,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
