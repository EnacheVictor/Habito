package com.victorenache.habito.domain.repository

import com.victorenache.habito.domain.model.ChatMessage
import com.victorenache.habito.domain.model.CoachContext

/** Produces the coach's next reply. Implementations may call a remote model. */
interface CoachRepository {
    suspend fun reply(history: List<ChatMessage>, context: CoachContext): Result<String>
}
