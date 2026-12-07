package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.StreakUnit
import com.victorenache.habito.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BuildCoachContextUseCaseTest {

    private val calculator = StreakCalculator()
    private val useCase = BuildCoachContextUseCase(EmptyHabitRepository, calculator, FakeSettingsRepository())

    // Epoch day 1000 is a Wednesday; its week starts on Monday, day 998.
    private val today = 1000L

    private fun habit(
        id: Long = 1,
        name: String = "Read",
        type: HabitFrequencyType = HabitFrequencyType.DAILY,
        target: Int = 1,
        createdDay: Long
    ) = Habit(
        id = id,
        name = name,
        icon = "book",
        colorHex = "#000000",
        frequencyType = type,
        targetCount = target,
        createdAt = createdDay * 86_400_000L
    )

    private fun entries(habitId: Long, days: Iterable<Long>) = days.map { day ->
        HabitEntry(id = day, habitId = habitId, epochDay = day, count = 1, timestamp = 0L)
    }

    @Test
    fun `empty state has no habits and no weakest weekday`() {
        val context = useCase.build(emptyList(), emptyMap(), today)

        assertEquals(0, context.totalHabits)
        assertEquals(0, context.doneToday)
        assertTrue(context.habits.isEmpty())
        assertNull(context.weakestWeekday)
        assertEquals("Habits: 0 active, 0 done today.", context.toPromptText())
    }

    @Test
    fun `daily habit is summarised in day units`() {
        val habit = habit(createdDay = 990)
        val context = useCase.build(
            listOf(habit),
            mapOf(1L to entries(1, 995L..1000L)),
            today
        )

        val summary = context.habits.single()
        assertEquals("every day", summary.frequencyDescription)
        assertEquals(6, summary.currentStreak)
        assertEquals(6, summary.bestStreak)
        assertEquals(StreakUnit.DAY, summary.streakUnit)
        // Window starts at creation (day 990): 11 days, 6 completed.
        assertEquals(6f / 11f, summary.completionRate30d)
        // Monday to Wednesday, all done.
        assertEquals(3, summary.weekProgress)
        assertEquals(3, summary.weekTarget)
        assertTrue(summary.isDoneToday)
        assertEquals(1, context.doneToday)

        val text = context.toPromptText()
        assertTrue("- Read: every day; streak 6 days (best 6)" in text, text)
        assertTrue("this week 3/3; done today." in text, text)
    }

    @Test
    fun `weekly habit uses week units`() {
        val habit = habit(type = HabitFrequencyType.TIMES_PER_WEEK, target = 3, createdDay = 970)
        // Two full weeks (starting 984 and 991), then one check-in this week.
        val days = listOf(984L, 985L, 986L, 991L, 992L, 993L, 998L)
        val context = useCase.build(listOf(habit), mapOf(1L to entries(1, days)), today)

        val summary = context.habits.single()
        assertEquals("3 times a week", summary.frequencyDescription)
        assertEquals(StreakUnit.WEEK, summary.streakUnit)
        assertEquals(2, summary.currentStreak)
        assertEquals(2, summary.bestStreak)
        assertEquals(1, summary.weekProgress)
        assertEquals(3, summary.weekTarget)

        val text = context.toPromptText()
        assertTrue("streak 2 weeks (best 2)" in text, text)
        assertTrue("this week 1/3." in text, text)
    }

    @Test
    fun `weakest weekday is reported with enough data`() {
        // Done every day for four weeks except Sundays (days where day mod 7 == 3).
        val days = (972L..999L).filterNot { it.mod(7L) == 3L }
        val context = useCase.build(
            listOf(habit(createdDay = 972)),
            mapOf(1L to entries(1, days)),
            today
        )

        assertEquals(7, context.weakestWeekday)
        assertEquals(0f, context.weakestWeekdayRate)
        assertTrue("Weakest weekday: Sunday (0% completion)." in context.toPromptText())
    }

    @Test
    fun `weakest weekday is omitted with under 14 days of data`() {
        // Same pattern, but only ten days of history.
        val days = (990L..999L).filterNot { it.mod(7L) == 3L }
        val context = useCase.build(
            listOf(habit(createdDay = 990)),
            mapOf(1L to entries(1, days)),
            today
        )

        assertNull(context.weakestWeekday)
        assertNull(context.weakestWeekdayRate)
    }

    /** [BuildCoachContextUseCase.build] never touches the repository. */
    private object EmptyHabitRepository : HabitRepository {
        override fun observeHabits(): Flow<List<Habit>> = flowOf(emptyList())
        override fun observeHabit(habitId: Long): Flow<Habit?> = flowOf(null)
        override suspend fun createHabit(habit: Habit): Long = 0
        override suspend fun updateHabit(habit: Habit) = Unit
        override suspend fun deleteHabit(habit: Habit) = Unit
        override fun observeEntries(habitId: Long): Flow<List<HabitEntry>> = flowOf(emptyList())
        override suspend fun checkInToday(habitId: Long, epochDay: Long, timestamp: Long) = Unit
        override suspend fun undoToday(habitId: Long, epochDay: Long) = Unit
        override fun observeArchivedHabits(): Flow<List<Habit>> = flowOf(emptyList())
        override suspend fun setArchived(habit: Habit, archived: Boolean) = Unit
        override suspend fun setCount(habitId: Long, epochDay: Long, count: Int, timestamp: Long) = Unit
        override suspend fun deleteAll() = Unit
    }
}
