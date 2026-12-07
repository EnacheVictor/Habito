package com.victorenache.habito.ui

import kotlinx.serialization.Serializable

/** Type-safe navigation destinations. */
@Serializable
object HomeRoute

@Serializable
data class AddHabitRoute(val habitId: Long? = null)

@Serializable
data class HabitDetailRoute(val habitId: Long)

@Serializable
object CoachRoute

@Serializable
object StatsRoute

/** Pushed from the Today header; not a tab. */
@Serializable
object SettingsRoute
