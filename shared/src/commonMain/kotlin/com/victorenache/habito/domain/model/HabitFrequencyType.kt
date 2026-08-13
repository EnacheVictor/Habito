package com.victorenache.habito.domain.model

/**
 * How often a habit should be performed.
 * - DAILY: once every day
 * - WEEKLY: a target number of times per week (e.g. gym 3x/week)
 * - MULTIPLE_PER_DAY: a target number of times per day (e.g. drink water 8x)
 * - SPECIFIC_DAYS: on chosen weekdays only (e.g. Mon/Wed/Fri)
 */

enum class HabitFrequencyType {
    DAILY,
    WEEKLY,
    MULTIPLE_PER_DAY,
    SPECIFIC_DAYS
}