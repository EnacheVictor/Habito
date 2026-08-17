package com.victorenache.habito.ui

/**
 * The four tabs shown in the bottom bar.
 * [route] is the navigation target; [label] is what the user reads.
 */
enum class TopLevelDestination(val label: String) {
    TODAY("Home"),
    STATS("Stats"),
    ACHIEVEMENTS("Awards"),
    SETTINGS("Settings")
}