package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.RiskLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class RiskEvaluatorTest {

    private val evaluator = RiskEvaluator(StreakCalculator())

    // Epoch day 1000 is a Wednesday (ISO 3); its week runs Monday 998 to Sunday 1004.
    private val today = 1000L

    private fun habit(
        type: HabitFrequencyType = HabitFrequencyType.DAILY,
        target: Int = 1,
        targetDays: List<Int> = emptyList()
    ) = Habit(
        id = 1,
        name = "Read",
        icon = "book",
        colorHex = "#000000",
        frequencyType = type,
        targetCount = target,
        targetDays = targetDays,
        createdAt = 0L
    )

    private fun entries(vararg days: Long) = days.map { day ->
        HabitEntry(id = day, habitId = 1, epochDay = day, count = 1, timestamp = 0L)
    }

    private fun at(hour: Int, minute: Int = 0) = hour * 60 + minute

    // Daily

    @Test
    fun `daily habit not done before 18_00 is not at risk`() {
        val risk = evaluator.evaluate(habit(), emptyList(), today, at(17, 59))
        assertEquals(RiskLevel.NONE, risk.level)
    }

    @Test
    fun `daily habit not done from 18_00 is at risk`() {
        val risk = evaluator.evaluate(habit(), entries(995, 996, 997, 998, 999), today, at(18))
        assertEquals(RiskLevel.AT_RISK, risk.level)
        assertEquals("Keep your 5-day streak going today", risk.reason)
    }

    @Test
    fun `daily habit not done from 21_00 is critical`() {
        val risk = evaluator.evaluate(habit(), entries(995, 996, 997, 998, 999), today, at(21))
        assertEquals(RiskLevel.CRITICAL, risk.level)
        assertEquals("Your 5-day streak ends tonight", risk.reason)
    }

    @Test
    fun `reason skips the streak when there is none`() {
        val risk = evaluator.evaluate(habit(), emptyList(), today, at(21, 30))
        assertEquals(RiskLevel.CRITICAL, risk.level)
        assertEquals("Not done yet today", risk.reason)
        assertFalse("streak" in risk.reason)
    }

    @Test
    fun `daily habit done today is completed even late`() {
        val risk = evaluator.evaluate(habit(), entries(1000), today, at(22))
        assertEquals(RiskLevel.COMPLETED, risk.level)
    }

    @Test
    fun `times per day habit below target counts what is left`() {
        val habit = habit(type = HabitFrequencyType.TIMES_PER_DAY, target = 4)
        val partial = listOf(HabitEntry(1, 1, today, count = 1, timestamp = 0L))
        val risk = evaluator.evaluate(habit, partial, today, at(19))
        assertEquals(RiskLevel.AT_RISK, risk.level)
        assertEquals("3 more to go today", risk.reason)
    }

    // Specific days

    @Test
    fun `scheduled days habit on an unscheduled day is none`() {
        val mondaysOnly = habit(type = HabitFrequencyType.SPECIFIC_DAYS, targetDays = listOf(1))
        val risk = evaluator.evaluate(mondaysOnly, emptyList(), today, at(23))
        assertEquals(RiskLevel.NONE, risk.level)
    }

    @Test
    fun `scheduled days habit on a scheduled day follows the evening thresholds`() {
        val wednesdays = habit(type = HabitFrequencyType.SPECIFIC_DAYS, targetDays = listOf(3))
        assertEquals(
            RiskLevel.CRITICAL,
            evaluator.evaluate(wednesdays, emptyList(), today, at(21, 30)).level
        )
    }

    // Weekly

    @Test
    fun `weekly habit with target met is completed`() {
        val habit = habit(type = HabitFrequencyType.TIMES_PER_WEEK, target = 3)
        val risk = evaluator.evaluate(habit, entries(998, 999, 1000), today, at(9))
        assertEquals(RiskLevel.COMPLETED, risk.level)
    }

    @Test
    fun `weekly habit with exactly enough days left is at risk`() {
        // 5 needed, Wednesday to Sunday is 5 days.
        val habit = habit(type = HabitFrequencyType.TIMES_PER_WEEK, target = 5)
        val risk = evaluator.evaluate(habit, emptyList(), today, at(9))
        assertEquals(RiskLevel.AT_RISK, risk.level)
        assertEquals("5 more sessions needed, 5 days left", risk.reason)
    }

    @Test
    fun `weekly habit already checked in today cannot use today again`() {
        // 2 done, 4 needed; today is used up, so Thursday to Sunday is 4 days.
        val habit = habit(type = HabitFrequencyType.TIMES_PER_WEEK, target = 6)
        val risk = evaluator.evaluate(habit, entries(998, 1000), today, at(9))
        assertEquals(RiskLevel.AT_RISK, risk.level)
        assertEquals("4 more sessions needed, 4 days left", risk.reason)
    }

    @Test
    fun `weekly habit that can no longer be met is critical`() {
        val habit = habit(type = HabitFrequencyType.TIMES_PER_WEEK, target = 6)
        val risk = evaluator.evaluate(habit, emptyList(), today, at(9))
        assertEquals(RiskLevel.CRITICAL, risk.level)
        assertEquals("6 more sessions needed, 5 days left", risk.reason)
    }

    @Test
    fun `weekly habit with spare days is not at risk`() {
        val habit = habit(type = HabitFrequencyType.TIMES_PER_WEEK, target = 3)
        val risk = evaluator.evaluate(habit, entries(998), today, at(20))
        assertEquals(RiskLevel.NONE, risk.level)
    }
}
