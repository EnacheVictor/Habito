package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.AppSettings
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.HabitRisk
import com.victorenache.habito.domain.model.RiskLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationPlannerTest {

    private val planner = NotificationPlanner()

    private fun risk(id: Long, name: String, level: RiskLevel, reason: String = "Not done yet today") =
        HabitRisk(
            habit = Habit(
                id = id,
                name = name,
                icon = "dot",
                colorHex = "#000000",
                frequencyType = HabitFrequencyType.DAILY,
                targetCount = 1,
                createdAt = 0L
            ),
            level = level,
            reason = reason
        )

    private fun at(hour: Int, minute: Int = 0) = hour * 60 + minute

    @Test
    fun `nothing at risk plans nothing`() {
        val risks = listOf(risk(1, "Read", RiskLevel.COMPLETED), risk(2, "Gym", RiskLevel.NONE))
        assertNull(planner.plan(risks, at(19), sentToday = 0))
    }

    @Test
    fun `single at risk habit uses its name and reason`() {
        val plan = planner.plan(
            listOf(risk(1, "Read", RiskLevel.AT_RISK, "Your 12-day streak ends tonight")),
            at(19),
            sentToday = 0
        )
        assertNotNull(plan)
        assertEquals("Read", plan.title)
        assertEquals("Your 12-day streak ends tonight", plan.body)
        assertEquals(listOf(1L), plan.habitIds)
    }

    @Test
    fun `several habits are grouped with the most critical in the title`() {
        val risks = listOf(
            risk(1, "Gym", RiskLevel.AT_RISK),
            risk(2, "Read", RiskLevel.CRITICAL, "Your 12-day streak ends tonight"),
            risk(3, "Water", RiskLevel.COMPLETED),
            risk(4, "Walk", RiskLevel.AT_RISK)
        )
        val plan = planner.plan(risks, at(21, 15), sentToday = 1)

        assertNotNull(plan)
        assertEquals("Read: Your 12-day streak ends tonight", plan.title)
        assertEquals("Also at risk: Gym, Walk", plan.body)
        assertEquals(listOf(2L, 1L, 4L), plan.habitIds)
    }

    @Test
    fun `quiet hours suppress notifications including past midnight`() {
        val risks = listOf(risk(1, "Read", RiskLevel.CRITICAL))
        // Default quiet hours: 22:30 to 07:30.
        assertNull(planner.plan(risks, at(22, 30), sentToday = 0))
        assertNull(planner.plan(risks, at(7, 29), sentToday = 0))
        assertNotNull(planner.plan(risks, at(7, 30), sentToday = 0))
        assertNotNull(planner.plan(risks, at(22, 29), sentToday = 0))
    }

    @Test
    fun `custom quiet hours are respected`() {
        val risks = listOf(risk(1, "Read", RiskLevel.AT_RISK))
        val evenings = QuietHours(startMinute = at(18), endMinute = at(20))
        assertNull(planner.plan(risks, at(19), sentToday = 0, quietHours = evenings))
        assertNotNull(planner.plan(risks, at(20), sentToday = 0, quietHours = evenings))
    }

    @Test
    fun `budget stops notifications once used up`() {
        val risks = listOf(risk(1, "Read", RiskLevel.CRITICAL))
        assertNotNull(planner.plan(risks, at(19), sentToday = 2))
        assertNull(planner.plan(risks, at(19), sentToday = 3))
        assertNull(planner.plan(risks, at(19), sentToday = 1, maxPerDay = 1))
    }

    @Test
    fun `default quiet hours match the settings defaults`() {
        val defaults = AppSettings()
        assertEquals(QuietHours(defaults.quietHoursStart, defaults.quietHoursEnd), QuietHours.Default)
    }

    @Test
    fun `equal start and end means no quiet hours`() {
        val none = QuietHours(startMinute = 0, endMinute = 0)
        assertFalse(none.contains(at(3)))
        assertTrue(QuietHours.Default.contains(at(23)))
    }

    // Priority and grouping across message types

    private fun habit(id: Long, name: String, type: HabitFrequencyType = HabitFrequencyType.DAILY) = Habit(
        id = id, name = name, icon = "dot", colorHex = "#000000",
        frequencyType = type, targetCount = 1, createdAt = 0L
    )

    private fun candidate(kind: NotificationKind, id: Long, name: String, body: String = "body") =
        NotificationCandidate(kind, habit(id, name), name, body)

    private val recap = NotificationCandidate(NotificationKind.WEEKLY_RECAP, null, "Your week", "5 of 7 check-ins this week.")

    @Test
    fun `messages are ordered critical, near best, at risk, comeback`() {
        val plan = planner.planMessages(
            listOf(
                candidate(NotificationKind.COMEBACK, 1, "Walk"),
                candidate(NotificationKind.AT_RISK, 2, "Gym"),
                candidate(NotificationKind.NEAR_BEST, 3, "Read"),
                candidate(NotificationKind.CRITICAL_RISK, 4, "Water", "Your 9-day streak ends tonight"),
                recap
            ),
            at(19),
            sentToday = 0
        )
        assertNotNull(plan)
        assertEquals("Water: Your 9-day streak ends tonight", plan.title)
        assertEquals("Close to a best streak: Read\nAlso at risk: Gym\nFresh start today: Walk", plan.body)
        assertEquals(listOf(4L, 3L, 2L, 1L), plan.habitIds)
        // The recap is only ever sent on its own.
        assertTrue(plan.covers.none { it.kind == NotificationKind.WEEKLY_RECAP })
    }

    @Test
    fun `one message per habit, its most important`() {
        val plan = planner.planMessages(
            listOf(
                candidate(NotificationKind.AT_RISK, 1, "Read", "Not done yet today"),
                candidate(NotificationKind.NEAR_BEST, 1, "Read", "One more day")
            ),
            at(20),
            sentToday = 0
        )
        assertEquals("One more day", plan?.body)
        assertEquals(listOf(1L), plan?.habitIds)
    }

    @Test
    fun `the recap alone is sent as is`() {
        val plan = planner.planMessages(listOf(recap), at(19), sentToday = 0)
        assertNotNull(plan)
        assertEquals("Your week", plan.title)
        assertEquals("5 of 7 check-ins this week.", plan.body)
        assertTrue(plan.isRecapOnly)
        assertTrue(plan.habitIds.isEmpty())
    }

    @Test
    fun `new message types respect quiet hours and the budget`() {
        assertNull(planner.planMessages(listOf(recap), at(23), sentToday = 0))
        assertNull(planner.planMessages(listOf(candidate(NotificationKind.COMEBACK, 1, "Walk")), at(9), sentToday = 3))
    }

    // Near personal best detection

    private fun days(habitId: Long, range: LongRange) = range.map {
        HabitEntry(id = it, habitId = habitId, epochDay = it, count = 1, timestamp = 0L)
    }

    @Test
    fun `near best needs a best of at least seven`() {
        // Best 6 (900..905), current 5 (995..999).
        val entries = days(1, 900L..905L) + days(1, 995L..999L)
        assertNull(planner.nearPersonalBest(habit(1, "Read"), entries, today = 1000))
    }

    @Test
    fun `near best is exact, skips done days and weekly habits`() {
        val read = habit(1, "Read")
        // Best 7 (900..906), current 6 (994..999).
        val nearBest = days(1, 900L..906L) + days(1, 994L..999L)
        assertEquals(
            "One more day and you match your best streak (7 days)",
            planner.nearPersonalBest(read, nearBest, today = 1000)?.body
        )
        // Current 5: not one short.
        assertNull(planner.nearPersonalBest(read, days(1, 900L..906L) + days(1, 995L..999L), today = 1000))
        // Already done today.
        assertNull(planner.nearPersonalBest(read, nearBest + days(1, 1000L..1000L), today = 1000))
        // Weekly habits count weeks, not days.
        assertNull(planner.nearPersonalBest(habit(1, "Gym", HabitFrequencyType.TIMES_PER_WEEK), nearBest, today = 1000))
    }

    @Test
    fun `comeback for scheduled habits waits for a scheduled miss`() {
        // Mon/Wed/Fri habit. 1000 is Wednesday, 999 Tuesday (not scheduled).
        val mwf = habit(1, "Run", HabitFrequencyType.SPECIFIC_DAYS).copy(targetDays = listOf(1, 3, 5))
        assertNull(planner.comeback(mwf, days(1, 990L..998L), today = 1000))

        // 1001 is Thursday. Wednesday 1000 was missed after Mon 991, Wed 993, Fri 995 and Mon 998.
        val scheduledDone = listOf(991L, 993L, 995L, 998L).flatMap { days(1, it..it) }
        val result = planner.comeback(mwf, scheduledDone, today = 1001)
        assertNotNull(result)
        // Thursday isn't scheduled, so the copy doesn't say "today".
        assertEquals("Missed yesterday. Your next session starts a new streak.", result.body)
        assertEquals(1000L, result.missedDay)
    }
}
