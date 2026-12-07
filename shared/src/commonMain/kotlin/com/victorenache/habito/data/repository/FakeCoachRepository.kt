package com.victorenache.habito.data.repository

import com.victorenache.habito.domain.model.ChatMessage
import com.victorenache.habito.domain.model.CoachContext
import com.victorenache.habito.domain.model.StreakUnit
import com.victorenache.habito.domain.repository.CoachRepository
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Stand-in for the real coach backend. Waits briefly, then answers from the
 * context alone so the chat UI has something believable to show.
 */
class FakeCoachRepository : CoachRepository {

    override suspend fun reply(
        history: List<ChatMessage>,
        context: CoachContext
    ): Result<String> {
        delay(800)
        return Result.success(answer(context))
    }

    private fun answer(context: CoachContext): String {
        if (context.habits.isEmpty()) {
            return "You don't have any habits yet. Pick one small thing you can do " +
                "in under two minutes, like reading a page, and add it on the Today tab."
        }

        val parts = mutableListOf<String>()

        val strongest = context.habits.maxBy { it.currentStreak }
        if (strongest.currentStreak >= 3) {
            val unit = if (strongest.streakUnit == StreakUnit.WEEK) "weeks" else "days"
            parts += "Nice work keeping ${strongest.name} going for " +
                "${strongest.currentStreak} $unit."
        }

        val weakest = context.habits.minBy { it.completionRate30d }
        val rate = (weakest.completionRate30d * 100).roundToInt()
        parts += if (rate >= 90) {
            "Everything is above 90% over the last 30 days, so keep doing what works."
        } else {
            "${weakest.name} needs the most attention: $rate% over the last 30 days. " +
                "Try making it smaller or tying it to something you already do every day."
        }

        val weekday = context.weakestWeekday
        if (weekday != null) {
            parts += "${CoachContext.weekdayName(weekday)}s are your toughest day, " +
                "so plan ahead for them."
        }

        return parts.joinToString(" ")
    }
}
