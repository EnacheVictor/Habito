package com.victorenache.habito.ui.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.victorenache.habito.ui.theme.Accent
import com.victorenache.habito.ui.theme.Canvas
import com.victorenache.habito.ui.theme.Hairline
import com.victorenache.habito.ui.theme.InkFaint

/** Material 3 switch in the app's tokens: Accent when on. */
@Composable
fun HabitoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Canvas,
            checkedTrackColor = Accent,
            checkedBorderColor = Accent,
            uncheckedThumbColor = InkFaint,
            uncheckedTrackColor = Canvas,
            uncheckedBorderColor = Hairline
        )
    )
}
