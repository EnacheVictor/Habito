package com.victorenache.habito.ui

/** Where the app should open, e.g. from a notification. */
sealed interface DeepLink {
    data object Today : DeepLink
    data class Habit(val habitId: Long) : DeepLink
}
