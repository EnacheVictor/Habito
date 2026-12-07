package com.victorenache.habito.ui.home

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.HabitStats
import com.victorenache.habito.domain.model.StreakUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TodayPresenterTest {

    private fun habit(
        name: String,
        type: HabitFrequencyType = HabitFrequencyType.DAILY,
        target: Int = 1,
        reminders: List<Int> = emptyList(),
        id: Long = name.hashCode().toLong()
    ) = Habit(
        id = id, name = name, icon = "target", colorHex = "#000000",
        frequencyType = type, targetCount = target,
        reminderEnabled = reminders.isNotEmpty(), reminderTimes = reminders,
        createdAt = 0L
    )

    private fun stats(progress: Int, target: Int, done: Boolean = false, streak: Int = 0, unit: StreakUnit = StreakUnit.DAY) =
        HabitStats(
            currentStreak = streak, longestStreak = streak, isCompletedToday = done,
            currentProgress = progress, targetProgress = target, completionRate = 0f, streakUnit = unit
        )

    private fun row(habit: Habit, stats: HabitStats) = HabitWithStats(
        habit = habit, stats = stats,
        fraction = TodayPresenter.fraction(habit, stats),
        section = TodayPresenter.sectionOf(habit)
    )

    // Subtitles

    @Test
    fun `counted habits use the unit from the name when obvious`() {
        val water = habit("Water", HabitFrequencyType.TIMES_PER_DAY, target = 8)
        assertEquals("5 of 8 glasses", TodayPresenter.subtitle(water, stats(5, 8), minutesIntoDay = 600))
        val pages = habit("Read 20 pages", HabitFrequencyType.TIMES_PER_DAY, target = 20)
        assertEquals("3 of 20 pages", TodayPresenter.subtitle(pages, stats(3, 20), 600))
        val stretch = habit("Stretch", HabitFrequencyType.TIMES_PER_DAY, target = 3)
        assertEquals("1 of 3", TodayPresenter.subtitle(stretch, stats(1, 3), 600))
    }

    @Test
    fun `weekly progress and the next reminder`() {
        val gym = habit("Gym", HabitFrequencyType.TIMES_PER_WEEK, target = 4, reminders = listOf(9 * 60, 18 * 60 + 30))
        assertEquals("1 of 4 this week · 18:30", TodayPresenter.subtitle(gym, stats(1, 4), minutesIntoDay = 12 * 60))
        // Every reminder has passed: no time.
        assertEquals("1 of 4 this week", TodayPresenter.subtitle(gym, stats(1, 4), minutesIntoDay = 20 * 60))
    }

    @Test
    fun `completed habits show the streak`() {
        val read = habit("Read")
        assertEquals("13 days", TodayPresenter.subtitle(read, stats(1, 1, done = true, streak = 13), 600))
        assertEquals("1 day", TodayPresenter.subtitle(read, stats(1, 1, done = true, streak = 1), 600))
        val gym = habit("Gym", HabitFrequencyType.TIMES_PER_WEEK, target = 2)
        assertEquals("3 weeks", TodayPresenter.subtitle(gym, stats(2, 2, done = true, streak = 3, unit = StreakUnit.WEEK), 600))
    }

    // Fill

    @Test
    fun `weekly habits fill by the week, others by the day`() {
        val gym = habit("Gym", HabitFrequencyType.TIMES_PER_WEEK, target = 4)
        assertEquals(0.25f, TodayPresenter.fraction(gym, stats(1, 4, done = true)))
        assertFalse(TodayPresenter.isGoalMet(gym, stats(1, 4, done = true)))
        assertEquals(1f, TodayPresenter.fraction(habit("Read"), stats(1, 1, done = true)))
        assertEquals(0.5f, TodayPresenter.fraction(habit("Water", HabitFrequencyType.TIMES_PER_DAY, 8), stats(4, 8)))
    }

    @Test
    fun `the check-in that reaches the target completes`() {
        assertTrue(TodayPresenter.checkInCompletes(stats(7, 8)))
        assertFalse(TodayPresenter.checkInCompletes(stats(6, 8)))
    }

    // Sections

    @Test
    fun `sections follow the earliest reminder`() {
        assertEquals(DaySection.MORNING, TodayPresenter.sectionOf(habit("A", reminders = listOf(20 * 60, 7 * 60))))
        assertEquals(DaySection.AFTERNOON, TodayPresenter.sectionOf(habit("B", reminders = listOf(12 * 60))))
        assertEquals(DaySection.EVENING, TodayPresenter.sectionOf(habit("C", reminders = listOf(17 * 60))))
        assertEquals(DaySection.THROUGH_THE_DAY, TodayPresenter.sectionOf(habit("D")))
        // Reminders switched off: no time of day.
        assertEquals(DaySection.THROUGH_THE_DAY, TodayPresenter.sectionOf(habit("E", reminders = listOf(8 * 60)).copy(reminderEnabled = false)))
    }

    @Test
    fun `empty sections are hidden and unfinished habits come first`() {
        val done = row(habit("Read", reminders = listOf(8 * 60)), stats(1, 1, done = true))
        val open = row(habit("Walk", reminders = listOf(9 * 60)), stats(0, 1))
        val anytime = row(habit("Water", HabitFrequencyType.TIMES_PER_DAY, 8), stats(2, 8))

        val sections = TodayPresenter.group(listOf(done, open, anytime))
        assertEquals(listOf(DaySection.MORNING, DaySection.THROUGH_THE_DAY), sections.map { it.section })
        assertEquals(listOf("Walk", "Read"), sections.first().habits.map { it.habit.name })
    }

    // Headline

    @Test
    fun `headline follows the state of the day`() {
        assertEquals("Start with one habit you want to keep.", TodayPresenter.headline(emptyList()))

        val read = row(habit("Read"), stats(1, 1, done = true))
        assertEquals("All done for today.", TodayPresenter.headline(listOf(read)))

        val water = row(habit("Water", HabitFrequencyType.TIMES_PER_DAY, 8), stats(5, 8))
        val walk = row(habit("Walk"), stats(0, 1))
        val gym = row(habit("Gym", HabitFrequencyType.TIMES_PER_WEEK, 4), stats(1, 4))
        assertEquals("Three left. Water is closest.", TodayPresenter.headline(listOf(read, walk, water, gym)))

        assertEquals("One left: Walk.", TodayPresenter.headline(listOf(read, walk)))
        // Nothing started yet: point at the first one.
        val stretch = row(habit("Stretch"), stats(0, 1))
        assertEquals("Two left. Start with Walk.", TodayPresenter.headline(listOf(walk, stretch)))
    }

    @Test
    fun `no unit when nothing fits`() {
        assertNull(TodayPresenter.unitFor("Meditate", 2))
        assertEquals("cup", TodayPresenter.unitFor("One cup of tea", 1))
    }
}
