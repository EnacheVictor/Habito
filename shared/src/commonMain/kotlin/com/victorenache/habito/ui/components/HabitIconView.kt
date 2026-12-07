package com.victorenache.habito.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.victorenache.habito.ui.theme.HabitIcon
import org.jetbrains.compose.resources.painterResource

/** A habit's line icon, tinted with the habit colour. No background. */
@Composable
fun HabitIconView(
    key: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 21.dp
) {
    Icon(
        painter = painterResource(HabitIcon.drawable(key)),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}
