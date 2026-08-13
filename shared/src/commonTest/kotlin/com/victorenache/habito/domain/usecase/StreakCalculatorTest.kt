package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertEquals

class StreakCalculatorTest {

    private val calculator = StreakCalculator()

    // Small helpers so each test stays readable.
    private fun habit(
        type: HabitFrequencyType,
        target: Int = 1
    ) = Habit(
        id = 1,
        name = "Test",
        icon = "✅",
        colorHex = "#000000",
        frequencyType = type,
        targetCount = target,
        createdAt = 0L
    )

    private fun entry(count: Int) = HabitEntry(
        id = 1,
        habitId = 1,
        epochDay = 100L,
        count = count,
        timestamp = 0L
    )

    private fun entryOn(day: Long, count: Int) = HabitEntry(
        id = day, habitId = 1, epochDay = day, count = count, timestamp = 0L
    )

    @Test
    fun `daily habit with no entry is not complete`() {
        val result = calculator.isDayComplete(
            habit(HabitFrequencyType.DAILY),
            entry = null
        )
        assertFalse(result)
    }

    @Test
    fun `daily habit with one completion is complete`() {
        val result = calculator.isDayComplete(
            habit(HabitFrequencyType.DAILY),
            entry(count = 1)
        )
        assertTrue(result)
    }

    @Test
    fun `times per day habit below target is not complete`() {
        val result = calculator.isDayComplete(
            habit(HabitFrequencyType.TIMES_PER_DAY, target = 4),
            entry(count = 2)
        )
        assertFalse(result)
    }

    @Test
    fun `times per day habit at target is complete`() {
        val result = calculator.isDayComplete(
            habit(HabitFrequencyType.TIMES_PER_DAY, target = 4),
            entry(count = 4)
        )
        assertTrue(result)
    }

    @Test
    fun `times per day habit above target is complete`() {
        val result = calculator.isDayComplete(
            habit(HabitFrequencyType.TIMES_PER_DAY, target = 4),
            entry(count = 6)
        )
        assertTrue(result)
    }

    @Test
    fun `daily streak counts consecutive complete days`() {
        val entries = listOf(
            entryOn(day = 98, count = 1),
            entryOn(day = 99, count = 1),
            entryOn(day = 100, count = 1)
        )
        val result = calculator.currentDailyStreak(
            habit(HabitFrequencyType.DAILY), entries, today = 100
        )
        assertEquals(3, result)
    }

    @Test
    fun `daily streak stops at a missed day`() {
        val entries = listOf(
            entryOn(day = 97, count = 1),
            // day 98 missed
            entryOn(day = 99, count = 1),
            entryOn(day = 100, count = 1)
        )
        val result = calculator.currentDailyStreak(
            habit(HabitFrequencyType.DAILY), entries, today = 100
        )
        assertEquals(2, result)
    }

    @Test
    fun `streak survives when today is not done yet`() {
        val entries = listOf(
            entryOn(day = 98, count = 1),
            entryOn(day = 99, count = 1)
            // today (100) not done yet
        )
        val result = calculator.currentDailyStreak(
            habit(HabitFrequencyType.DAILY), entries, today = 100
        )
        assertEquals(2, result)
    }

    @Test
    fun `no entries means no streak`() {
        val result = calculator.currentDailyStreak(
            habit(HabitFrequencyType.DAILY), emptyList(), today = 100
        )
        assertEquals(0, result)
    }
}