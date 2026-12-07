package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.StreakUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MilestoneDetectorTest {

    private val detector = MilestoneDetector()

    @Test
    fun `reaching a day milestone is celebrated`() {
        val milestone = detector.reached(before = 6, after = 7, unit = StreakUnit.DAY)
        assertEquals(Milestone(7, StreakUnit.DAY), milestone)
        assertEquals("7-day streak", milestone?.title)
        assertEquals("A full week", milestone?.note)
        assertEquals("Triple digits", detector.reached(99, 100, StreakUnit.DAY)?.note)
    }

    @Test
    fun `only the check-in that reaches it counts`() {
        assertNull(detector.reached(before = 7, after = 7, unit = StreakUnit.DAY))
        assertNull(detector.reached(before = 7, after = 8, unit = StreakUnit.DAY))
        // Undoing back down onto a milestone isn't a celebration.
        assertNull(detector.reached(before = 8, after = 7, unit = StreakUnit.DAY))
    }

    @Test
    fun `weekly habits use week milestones`() {
        assertEquals("4-week streak", detector.reached(3, 4, StreakUnit.WEEK)?.title)
        assertNull(detector.reached(6, 7, StreakUnit.WEEK))
    }
}
