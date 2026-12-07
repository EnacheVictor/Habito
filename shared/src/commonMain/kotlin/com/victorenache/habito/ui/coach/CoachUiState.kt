package com.victorenache.habito.ui.coach

import com.victorenache.habito.domain.model.ChatMessage

data class CoachUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    /** True while the coach is preparing a reply. */
    val isWaiting: Boolean = false,
    /** Shown under the last message when a reply fails; null when there is none. */
    val error: String? = null
) {
    val canSend: Boolean get() = input.isNotBlank() && !isWaiting
}
