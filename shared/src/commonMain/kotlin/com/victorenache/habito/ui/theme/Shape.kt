package com.victorenache.habito.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * The only corner radii in the app. Never write `RoundedCornerShape(n.dp)`
 * in a component: pick the role.
 */
object HabitoShapes {
    /** 16dp: cards, dialogs, chat bubbles, the coach input. */
    val Card = RoundedCornerShape(16.dp)

    /** 14dp: habit rows (Today and the form preview), Settings rows, full-width buttons. */
    val Row = RoundedCornerShape(14.dp)

    /** 10dp: tappable rows and options inside a card. */
    val Control = RoundedCornerShape(10.dp)

    /** 8dp: inline text buttons ("Fix", "Try again") and calendar days. */
    val Small = RoundedCornerShape(8.dp)

    /** Fully rounded: chips and choice pills. */
    val Pill = RoundedCornerShape(50)
}
