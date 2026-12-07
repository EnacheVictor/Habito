package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitFrequencyType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReminderTimeCalculatorTest {

    private val calculator = ReminderTimeCalculator(StreakCalculator())
    private val zone = TimeZone.UTC

    // 2026-12-02 is a Wednesday (ISO 3).
    private val wednesday = LocalDate(2026, 12, 2)

    private fun habit(
        type: HabitFrequencyType = HabitFrequencyType.DAILY,
        targetDays: List<Int> = emptyList()
    ) = Habit(
        id = 1,
        name = "Read",
        icon = "book",
        colorHex = "#000000",
        frequencyType = type,
        targetCount = 1,
        targetDays = targetDays,
        reminderEnabled = true,
        createdAt = 0L
    )

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        LocalDateTime(date, LocalTime(hour, minute)).toInstant(zone)

    private fun day(offset: Int) = LocalDate.fromEpochDays(wednesday.toEpochDays() + offset)

    @Test
    fun `time later today fires today`() {
        val next = calculator.nextOccurrence(habit(), 20 * 60, at(wednesday, 9), zone)
        assertEquals(at(wednesday, 20), next)
    }

    @Test
    fun `time already passed fires tomorrow`() {
        val next = calculator.nextOccurrence(habit(), 8 * 60, at(wednesday, 9), zone)
        assertEquals(at(day(1), 8), next)
    }

    @Test
    fun `time exactly now fires tomorrow`() {
        val next = calculator.nextOccurrence(habit(), 9 * 60, at(wednesday, 9), zone)
        assertEquals(at(day(1), 9), next)
    }

    @Test
    fun `specific days habit skips to the next scheduled weekday`() {
        // Mondays (1) and Fridays (5): from Wednesday, the next is Friday.
        val habit = habit(HabitFrequencyType.SPECIFIC_DAYS, targetDays = listOf(1, 5))
        val next = calculator.nextOccurrence(habit, 8 * 60, at(wednesday, 9), zone)
        assertEquals(at(day(2), 8), next)
    }

    @Test
    fun `specific days habit passed today waits a full week`() {
        val wednesdays = habit(HabitFrequencyType.SPECIFIC_DAYS, targetDays = listOf(3))
        val next = calculator.nextOccurrence(wednesdays, 8 * 60, at(wednesday, 9), zone)
        assertEquals(at(day(7), 8), next)
    }

    @Test
    fun `specific days habit with no days never fires`() {
        val none = habit(HabitFrequencyType.SPECIFIC_DAYS, targetDays = emptyList())
        assertNull(calculator.nextOccurrence(none, 8 * 60, at(wednesday, 9), zone))
    }
}
