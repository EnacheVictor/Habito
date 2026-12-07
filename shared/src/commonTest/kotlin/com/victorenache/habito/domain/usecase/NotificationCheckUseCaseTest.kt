package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.AppSettings
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NotificationCheckUseCaseTest {

    private val calculator = StreakCalculator()
    private val useCase = NotificationCheckUseCase(RiskEvaluator(calculator), NotificationPlanner(calculator), calculator)

    // Epoch day 1000 is a Wednesday; Sunday is 997 and Monday 998.
    private val today = 1000L
    private val eightPm = 20 * 60
    private val nineAm = 9 * 60
    private val sevenPm = 19 * 60
    // Epoch day 1004 is a Sunday: the last day of a Monday-start week (998..1004).
    private val sunday = 1004L

    private fun habit(
        id: Long,
        name: String,
        type: HabitFrequencyType = HabitFrequencyType.DAILY,
        target: Int = 1
    ) = Habit(
        id = id,
        name = name,
        icon = "dot",
        colorHex = "#000000",
        frequencyType = type,
        targetCount = target,
        createdAt = 0L
    )

    private fun entries(habitId: Long, vararg days: Long) = days.map { day ->
        HabitEntry(id = day, habitId = habitId, epochDay = day, count = 1, timestamp = 0L)
    }

    private fun entries(habitId: Long, days: LongRange) = entries(habitId, *days.toList().toLongArray())

    private fun plan(
        habits: List<Habit>,
        entries: Map<Long, List<HabitEntry>> = emptyMap(),
        settings: AppSettings = AppSettings(),
        minutes: Int = eightPm,
        sent: Int = 0,
        slots: Set<CheckSlot> = setOf(CheckSlot.EVENING),
        day: Long = today,
        comebacksNotified: Map<Long, Long> = emptyMap()
    ) = useCase.plan(slots, habits, entries, settings, day, minutes, sent, comebacksNotified)

    /** Best streak 31 (900..930), current streak 30 up to yesterday (970..999). */
    private fun nearBestEntries(habitId: Long) = entries(habitId, 900L..930L) + entries(habitId, 970L..999L)

    private fun morning(habits: List<Habit>, entries: Map<Long, List<HabitEntry>>, comebacksNotified: Map<Long, Long> = emptyMap()) =
        plan(habits, entries, minutes = nineAm, slots = setOf(CheckSlot.MORNING), comebacksNotified = comebacksNotified)

    private fun recap(entries: Map<Long, List<HabitEntry>>, habits: List<Habit> = listOf(habit(1, "Read"))) =
        plan(habits, entries, minutes = sevenPm, slots = setOf(CheckSlot.RECAP), day = sunday)

    @Test
    fun `nothing is planned when alerts are off`() {
        assertNull(plan(listOf(habit(1, "Read")), settings = AppSettings(atRiskAlertsEnabled = false)))
    }

    @Test
    fun `nothing is planned when every habit is done`() {
        assertNull(plan(listOf(habit(1, "Read")), mapOf(1L to entries(1, 1000))))
    }

    @Test
    fun `undone daily habits are grouped into one notification`() {
        val result = plan(listOf(habit(1, "Read"), habit(2, "Walk"), habit(3, "Water")),
            mapOf(3L to entries(3, 1000)))
        assertNotNull(result)
        assertEquals(listOf(1L, 2L), result.habitIds)
        assertEquals("Also at risk: Walk", result.body)
    }

    @Test
    fun `archived habits are ignored`() {
        val archived = habit(1, "Read").copy(isArchived = true)
        assertNull(plan(listOf(archived)))
    }

    @Test
    fun `budget from settings is respected`() {
        val settings = AppSettings(maxNotificationsPerDay = 2)
        assertNotNull(plan(listOf(habit(1, "Read")), settings = settings, sent = 1))
        assertNull(plan(listOf(habit(1, "Read")), settings = settings, sent = 2))
    }

    @Test
    fun `quiet hours from settings are respected`() {
        val settings = AppSettings(quietHoursStart = 19 * 60, quietHoursEnd = 7 * 60)
        assertNull(plan(listOf(habit(1, "Read")), settings = settings, minutes = eightPm))
    }

    @Test
    fun `week start setting changes weekly risk`() {
        // 6 a week, checked in on Sunday 997 only.
        val gym = habit(1, "Gym", HabitFrequencyType.TIMES_PER_WEEK, target = 6)
        val gymEntries = mapOf(1L to entries(1, 997))

        // Monday start: Sunday was last week, so 6 needed in Wed..Sun.
        val monday = plan(listOf(gym), gymEntries, AppSettings(weekStartsOn = 1))
        // Sunday start: Sunday counts, so 5 needed in Wed..Sat.
        val sunday = plan(listOf(gym), gymEntries, AppSettings(weekStartsOn = 7))

        assertEquals("6 more sessions needed, 5 days left", monday?.body)
        assertEquals("5 more sessions needed, 4 days left", sunday?.body)
    }

    // Near personal best

    @Test
    fun `near personal best replaces the at-risk alert for that habit and leads`() {
        val result = plan(
            listOf(habit(1, "Walk"), habit(2, "Read")),
            mapOf(2L to nearBestEntries(2))
        )
        assertNotNull(result)
        assertEquals("Read: One more day and you match your best streak (31 days)", result.title)
        assertEquals("Also at risk: Walk", result.body)
        assertEquals(listOf(2L, 1L), result.habitIds)
    }

    @Test
    fun `with near personal best off the habit gets the at-risk alert`() {
        val result = plan(
            listOf(habit(1, "Read")),
            mapOf(1L to nearBestEntries(1)),
            AppSettings(nearBestEnabled = false)
        )
        assertEquals("Keep your 30-day streak going today", result?.body)
    }

    @Test
    fun `near personal best is sent even with at-risk alerts off`() {
        val result = plan(
            listOf(habit(1, "Read"), habit(2, "Walk")),
            mapOf(1L to nearBestEntries(1)),
            AppSettings(atRiskAlertsEnabled = false)
        )
        assertNotNull(result)
        assertEquals("Read", result.title)
        assertEquals(listOf(1L), result.habitIds)
    }

    @Test
    fun `a critical habit outranks near personal best`() {
        val result = plan(
            listOf(habit(1, "Read"), habit(2, "Gym")),
            mapOf(1L to nearBestEntries(1), 2L to entries(2, 995L..999L)),
            minutes = 21 * 60 + 30
        )
        assertNotNull(result)
        assertEquals("Gym: Your 5-day streak ends tonight", result.title)
        assertEquals("Close to a best streak: Read", result.body)
    }

    // Comeback

    @Test
    fun `comeback the morning after a streak of three or more ended`() {
        val result = morning(listOf(habit(1, "Workout")), mapOf(1L to entries(1, 995L..998L)))
        assertNotNull(result)
        assertEquals("Workout", result.title)
        assertEquals("Missed yesterday. One session today starts a new streak.", result.body)
        assertEquals(999L, result.covers.single().missedDay)
    }

    @Test
    fun `comeback is never repeated for the same broken streak`() {
        val workout = mapOf(1L to entries(1, 995L..998L))
        assertNull(morning(listOf(habit(1, "Workout")), workout, comebacksNotified = mapOf(1L to 999L)))
        // An older comeback for the habit doesn't block a new one.
        assertNotNull(morning(listOf(habit(1, "Workout")), workout, comebacksNotified = mapOf(1L to 900L)))
    }

    @Test
    fun `no comeback for short streaks, done days or when turned off`() {
        val workout = listOf(habit(1, "Workout"))
        assertNull(morning(workout, mapOf(1L to entries(1, 997L..998L))))
        assertNull(morning(workout, mapOf(1L to entries(1, 995L..998L) + entries(1, 1000))))
        assertNull(
            plan(workout, mapOf(1L to entries(1, 995L..998L)), AppSettings(comebackEnabled = false),
                minutes = nineAm, slots = setOf(CheckSlot.MORNING))
        )
    }

    @Test
    fun `several comebacks are grouped into one`() {
        val result = morning(
            listOf(habit(1, "Workout"), habit(2, "Read")),
            mapOf(1L to entries(1, 995L..998L), 2L to entries(2, 990L..998L))
        )
        assertNotNull(result)
        assertEquals("Fresh start today", result.title)
        assertEquals("You missed Workout and Read yesterday. One session today starts a new streak.", result.body)
        assertEquals(listOf(1L, 2L), result.habitIds)
    }

    @Test
    fun `comeback respects the daily budget`() {
        val result = plan(
            listOf(habit(1, "Workout")), mapOf(1L to entries(1, 995L..998L)),
            minutes = nineAm, slots = setOf(CheckSlot.MORNING), sent = 3
        )
        assertNull(result)
    }

    // Weekly recap

    @Test
    fun `a perfect week says so`() {
        assertEquals("7 of 7 check-ins. A perfect week.", recap(mapOf(1L to entries(1, 998L..1004L)))?.body)
    }

    @Test
    fun `a weak week stays neutral and looks ahead`() {
        val result = recap(mapOf(1L to entries(1, 1000, 1002)))
        assertNotNull(result)
        assertEquals("Your week", result.title)
        assertEquals("2 of 7 check-ins this week. A new week starts tomorrow.", result.body)
        assertTrue(result.isRecapOnly)
    }

    @Test
    fun `best week this month when it beats the earlier weeks`() {
        val days = entries(1, 998L..1003L) + // this week: 6
            entries(1, 991L..994L) +          // last week: 4
            entries(1, 984L..986L) +          // 3
            entries(1, 977L..978L)            // 2
        assertEquals("6 of 7 check-ins. Best week this month.", recap(mapOf(1L to days))?.body)
    }

    @Test
    fun `better than last week but not the best this month`() {
        val days = entries(1, 998L..1003L) + entries(1, 991L..994L) + entries(1, 984L..990L)
        assertEquals("6 of 7 check-ins. Up from last week.", recap(mapOf(1L to days))?.body)
    }

    @Test
    fun `no comparison when the week is not better`() {
        val days = entries(1, 998L..1002L) + entries(1, 991L..996L)
        assertEquals("5 of 7 check-ins this week.", recap(mapOf(1L to days))?.body)
    }

    @Test
    fun `the recap is dropped when a streak message is due at the same moment`() {
        val result = plan(
            listOf(habit(1, "Read")),
            settings = AppSettings(atRiskCheckMinutes = sevenPm),
            minutes = sevenPm,
            slots = setOf(CheckSlot.RECAP, CheckSlot.EVENING),
            day = sunday
        )
        assertNotNull(result)
        assertEquals("Read", result.title)
        assertTrue(result.covers.none { it.kind == NotificationKind.WEEKLY_RECAP })
    }

    // When the checks run

    @Test
    fun `checks on the last day of the week include the recap`() {
        val checks = useCase.checksOn(sunday, AppSettings())
        assertEquals(
            listOf(
                NotificationCheck(nineAm, setOf(CheckSlot.MORNING)),
                NotificationCheck(sevenPm, setOf(CheckSlot.RECAP)),
                NotificationCheck(eightPm, setOf(CheckSlot.EVENING))
            ),
            checks
        )
        assertTrue(useCase.checksOn(today, AppSettings()).none { CheckSlot.RECAP in it.slots })
    }

    @Test
    fun `the recap follows the week start`() {
        assertEquals(7, useCase.lastDayOfWeek(1))
        assertEquals(6, useCase.lastDayOfWeek(7))
        // Saturday 1003 is the last day of a Sunday-start week.
        assertTrue(useCase.checksOn(1003, AppSettings(weekStartsOn = 7)).any { CheckSlot.RECAP in it.slots })
    }

    @Test
    fun `checks at the same minute share one alarm`() {
        val checks = useCase.checksOn(sunday, AppSettings(atRiskCheckMinutes = sevenPm))
        assertEquals(NotificationCheck(sevenPm, setOf(CheckSlot.RECAP, CheckSlot.EVENING)), checks.last())
        assertEquals(2, checks.size)
    }

    @Test
    fun `the morning check moves to the end of quiet hours`() {
        assertEquals(10 * 60, useCase.morningMinute(AppSettings(quietHoursEnd = 10 * 60)))
        assertEquals(nineAm, useCase.morningMinute(AppSettings()))
    }

    @Test
    fun `next check is the first one after now`() {
        val tenAm = Instant.fromEpochSeconds(today * 86_400 + 10 * 3_600)
        val next = useCase.nextCheck(AppSettings(), tenAm, TimeZone.UTC)
        assertNotNull(next)
        assertEquals(Instant.fromEpochSeconds(today * 86_400 + 20 * 3_600), next.at)
        assertEquals(setOf(CheckSlot.EVENING), next.slots)

        val allOff = AppSettings(
            atRiskAlertsEnabled = false, nearBestEnabled = false,
            comebackEnabled = false, weeklyRecapEnabled = false
        )
        assertNull(useCase.nextCheck(allOff, tenAm, TimeZone.UTC))
    }
}
