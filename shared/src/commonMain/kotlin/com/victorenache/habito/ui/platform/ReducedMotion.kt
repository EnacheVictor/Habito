package com.victorenache.habito.ui.platform

import androidx.compose.runtime.Composable

/** True when the user asked the system for less motion: skip decorative animation. */
@Composable
expect fun rememberReducedMotion(): Boolean
