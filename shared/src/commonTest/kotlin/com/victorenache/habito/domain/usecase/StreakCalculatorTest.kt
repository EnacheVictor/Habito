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
        icon = "target",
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
    @Test
    fun `start of week returns Monday by default`() {
        // Epoch day 0 is Thursday 1970-01-01, so its week starts on day -3.
        assertEquals(-3L, calculator.startOfWeek(0))
        // Day 4 is Monday 1970-01-05.
        assertEquals(4L, calculator.startOfWeek(4))
        assertEquals(4L, calculator.startOfWeek(10)) // Sunday of the same week
    }

    @Test
    fun `weekly streak counts weeks that met the target`() {
        val entries = listOf(
            // Week starting day 4: four completions.
            entryOn(4, 1), entryOn(5, 1), entryOn(7, 1), entryOn(9, 1),
            // Week starting day 11: four completions.
            entryOn(11, 1), entryOn(12, 1), entryOn(14, 1), entryOn(16, 1)
        )
        val result = calculator.currentWeeklyStreak(
            habit(HabitFrequencyType.TIMES_PER_WEEK, target = 4),
            entries,
            today = 17 // still in the week starting day 11
        )
        assertEquals(2, result)
    }

    @Test
    fun `weekly streak breaks on a week below target`() {
        val entries = listOf(
            entryOn(4, 1), entryOn(5, 1), entryOn(7, 1), entryOn(9, 1), // 4 -> met
            entryOn(11, 1), entryOn(12, 1),                              // 2 -> missed
            entryOn(18, 1), entryOn(19, 1), entryOn(21, 1), entryOn(23, 1) // 4 -> met
        )
        val result = calculator.currentWeeklyStreak(
            habit(HabitFrequencyType.TIMES_PER_WEEK, target = 4),
            entries,
            today = 24
        )
        assertEquals(1, result) // only the most recent week counts
    }

    @Test
    fun `current week in progress does not break weekly streak`() {
        val entries = listOf(
            entryOn(4, 1), entryOn(5, 1), entryOn(7, 1), entryOn(9, 1), // last week met
            entryOn(11, 1)                                               // this week: 1 of 4
        )
        val result = calculator.currentWeeklyStreak(
            habit(HabitFrequencyType.TIMES_PER_WEEK, target = 4),
            entries,
            today = 12
        )
        assertEquals(1, result)
    }

    @Test
    fun `scheduled streak skips days that are not scheduled`() {
        // Monday=1, Wednesday=3, Friday=5. Day 4 is a Monday.
        val monWedFri = habit(HabitFrequencyType.SPECIFIC_DAYS)
            .copy(targetDays = listOf(1, 3, 5))
        val entries = listOf(
            entryOn(4, 1),  // Monday
            entryOn(6, 1),  // Wednesday
            entryOn(8, 1)   // Friday
        )
        val result = calculator.currentScheduledStreak(monWedFri, entries, today = 8)
        assertEquals(3, result)
    }

    @Test
    fun `scheduled streak breaks on a missed scheduled day`() {
        val monWedFri = habit(HabitFrequencyType.SPECIFIC_DAYS)
            .copy(targetDays = listOf(1, 3, 5))
        val entries = listOf(
            entryOn(4, 1),  // Monday, done
            // Wednesday (6) missed
            entryOn(8, 1)   // Friday, done
        )
        val result = calculator.currentScheduledStreak(monWedFri, entries, today = 8)
        assertEquals(1, result)
    }

    @Test
    fun `longest streak finds the best run in history`() {
        val entries = listOf(
            entryOn(1, 1), entryOn(2, 1),                    // run of 2
            entryOn(5, 1), entryOn(6, 1), entryOn(7, 1),     // run of 3
            entryOn(10, 1)                                    // run of 1
        )
        val result = calculator.longestDailyStreak(
            habit(HabitFrequencyType.DAILY), entries
        )
        assertEquals(3, result)
    }

    @Test
    fun `longest streak is zero without entries`() {
        val result = calculator.longestDailyStreak(
            habit(HabitFrequencyType.DAILY), emptyList()
        )
        assertEquals(0, result)
    }

    @Test
    fun `calculate returns daily stats`() {
        val entries = listOf(entryOn(99, 1), entryOn(100, 1))
        val stats = calculator.calculate(
            habit(HabitFrequencyType.DAILY), entries, today = 100
        )
        assertEquals(2, stats.currentStreak)
        assertTrue(stats.isCompletedToday)
        assertEquals(1, stats.currentProgress)
        assertEquals(1, stats.targetProgress)
    }

    @Test
    fun `calculate reports partial progress for times per day`() {
        val entries = listOf(entryOn(100, 2))
        val stats = calculator.calculate(
            habit(HabitFrequencyType.TIMES_PER_DAY, target = 4),
            entries,
            today = 100
        )
        assertEquals(2, stats.currentProgress)
        assertEquals(4, stats.targetProgress)
        assertFalse(stats.isCompletedToday)
    }

    @Test
    fun `calculate reports weekly progress`() {
        // Week starting day 4 (Monday); today is day 7.
        val entries = listOf(entryOn(4, 1), entryOn(5, 1), entryOn(6, 1))
        val stats = calculator.calculate(
            habit(HabitFrequencyType.TIMES_PER_WEEK, target = 4),
            entries,
            today = 7
        )
        assertEquals(3, stats.currentProgress)
        assertEquals(4, stats.targetProgress)
    }

    @Test
    fun `completion rate is the share of complete days`() {
        // Days 1 to 4, two of them complete.
        val entries = listOf(entryOn(1, 1), entryOn(3, 1))
        val rate = calculator.completionRate(
            habit(HabitFrequencyType.DAILY), entries, today = 4
        )
        assertEquals(0.5f, rate)
    }
}