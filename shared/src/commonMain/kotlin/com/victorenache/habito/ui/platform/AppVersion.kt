package com.victorenache.habito.ui.platform

import androidx.compose.runtime.Composable

/** The user-facing version name, e.g. "1.0". */
@Composable
expect fun rememberAppVersion(): String
