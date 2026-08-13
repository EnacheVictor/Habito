package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
}