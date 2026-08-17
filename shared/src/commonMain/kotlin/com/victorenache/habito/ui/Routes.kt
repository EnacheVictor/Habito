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
object StatsRoute

@Serializable
object AchievementsRoute

@Serializable
object SettingsRoute