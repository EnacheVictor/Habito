package com.victorenache.habito.ui.platform

import androidx.compose.runtime.Composable

/** Desktop has no common reduced-motion setting to read. */
@Composable
actual fun rememberReducedMotion(): Boolean = false
