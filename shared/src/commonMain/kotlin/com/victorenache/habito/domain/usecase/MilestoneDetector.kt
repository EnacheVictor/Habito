package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.StreakUnit

/** A streak length worth celebrating in the app. Never a notification. */
data class Milestone(val count: Int, val unit: StreakUnit) {

    /** e.g. "7-day streak" or "4-week streak". */
    val title: String
        get() = "$count-${if (unit == StreakUnit.WEEK) "week" else "day"} streak"

    /** A short, specific line to go with the title. */
    val note: String
        get() = when (unit) {
            StreakUnit.DAY -> when (count) {
                7 -> "A full week"
                14 -> "Two weeks straight"
                30 -> "A full month"
                100 -> "Triple digits"
                365 -> "A full year"
                else -> "$count days in a row"
            }
            StreakUnit.WEEK -> when (count) {
                4 -> "A full month of weeks"
                52 -> "A full year"
                else -> "$count weeks in a row"
            }
        }
}

/** Spots the check-in that takes a streak onto a milestone. Pure logic. */
class MilestoneDetector {

    /** The milestone reached when a streak goes from [before] to [after], or null. */
    fun reached(before: Int, after: Int, unit: StreakUnit): Milestone? {
        if (after <= before) return null
        val milestones = if (unit == StreakUnit.WEEK) WEEK_MILESTONES else DAY_MILESTONES
        return if (after in milestones) Milestone(after, unit) else null
    }

    companion object {
        val DAY_MILESTONES = listOf(7, 14, 30, 50, 100, 200, 365, 500, 1000)
        val WEEK_MILESTONES = listOf(4, 8, 12, 26, 52, 104)
    }
}
