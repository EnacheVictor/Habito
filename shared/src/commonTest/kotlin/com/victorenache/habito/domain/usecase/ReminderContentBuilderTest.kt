package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ReminderContentBuilderTest {

    private val builder = ReminderContentBuilder(StreakCalculator())

    // Epoch day 1000 is a Wednesday (ISO 3); its week starts on Monday 998.
    private val today = 1000L

    private fun habit(
        type: HabitFrequencyType = HabitFrequencyType.DAILY,
        target: Int = 1,
        targetDays: List<Int> = emptyList(),
        reminderEnabled: Boolean = true,
        archived: Boolean = false
    ) = Habit(
        id = 1,
        name = "Read",
        icon = "book",
        colorHex = "#000000",
        frequencyType = type,
        targetCount = target,
        targetDays = targetDays,
        reminderEnabled = reminderEnabled,
        isArchived = archived,
        createdAt = 0L
    )

    private fun entries(vararg days: Long, count: Int = 1) = days.map { day ->
        HabitEntry(id = day, habitId = 1, epochDay = day, count = count, timestamp = 0L)
    }

    @Test
    fun `deleted habit is skipped`() {
        assertNull(builder.build(null, emptyList(), today))
    }

    @Test
    fun `archived habit is skipped`() {
        assertNull(builder.build(habit(archived = true), emptyList(), today))
    }

    @Test
    fun `habit with reminders turned off is skipped`() {
        assertNull(builder.build(habit(reminderEnabled = false), emptyList(), today))
    }

    @Test
    fun `habit already done today is skipped`() {
        assertNull(builder.build(habit(), entries(1000), today))
    }

    @Test
    fun `specific days habit on an unscheduled day is skipped`() {
        val mondays = habit(HabitFrequencyType.SPECIFIC_DAYS, targetDays = listOf(1))
        assertNull(builder.build(mondays, emptyList(), today))
    }

    @Test
    fun `weekly habit with the target met is skipped`() {
        val weekly = habit(HabitFrequencyType.TIMES_PER_WEEK, target = 2)
        assertNull(builder.build(weekly, entries(998, 999), today))
    }

    @Test
    fun `title includes the streak when there is one`() {
        val content = builder.build(habit(), entries(997, 998, 999), today)
        assertNotNull(content)
        assertEquals("Read · 3-day streak", content.title)
        assertEquals("Time for today's session", content.body)
    }

    @Test
    fun `title is just the name without a streak`() {
        val content = builder.build(habit(), emptyList(), today)
        assertNotNull(content)
        assertEquals("Read", content.title)
    }

    @Test
    fun `weekly habit shows progress this week`() {
        val weekly = habit(HabitFrequencyType.TIMES_PER_WEEK, target = 3)
        val content = builder.build(weekly, entries(998), today)
        assertNotNull(content)
        assertEquals("1 of 3 this week", content.body)
    }

    @Test
    fun `times per day habit shows progress today`() {
        val water = habit(HabitFrequencyType.TIMES_PER_DAY, target = 8)
        val content = builder.build(water, entries(1000, count = 2), today)
        assertNotNull(content)
        assertEquals("2 of 8 done today", content.body)
    }

    @Test
    fun `weekly progress follows the week start setting`() {
        // Sunday 997 and Monday 998. A Sunday-start week includes both.
        val weekly = habit(HabitFrequencyType.TIMES_PER_WEEK, target = 3)
        val mondayStart = builder.build(weekly, entries(997, 998), today, weekStartsOn = 1)
        val sundayStart = builder.build(weekly, entries(997, 998), today, weekStartsOn = 7)
        assertEquals("1 of 3 this week", mondayStart?.body)
        assertEquals("2 of 3 this week", sundayStart?.body)
    }

    @Test
    fun `done text reflects the new streak`() {
        val content = builder.buildDone(habit(), entries(998, 999, 1000), today)
        assertEquals("Read · 3-day streak", content.title)
        assertEquals("Done for today", content.body)
    }
}
