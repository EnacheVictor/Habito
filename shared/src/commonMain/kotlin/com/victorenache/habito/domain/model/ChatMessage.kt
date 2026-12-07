package com.victorenache.habito.domain.model

/** One message in the coach conversation. [timestamp] is epoch milliseconds. */
data class ChatMessage(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val timestamp: Long
)

enum class ChatRole { USER, COACH }
