package com.victorenache.habito.ui.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.victorenache.habito.domain.model.ChatMessage
import com.victorenache.habito.domain.model.ChatRole
import com.victorenache.habito.domain.repository.CoachRepository
import com.victorenache.habito.domain.usecase.BuildCoachContextUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * Holds the coach conversation in memory. Persisting it comes later.
 */
class CoachViewModel(
    private val coachRepository: CoachRepository,
    private val buildCoachContext: BuildCoachContextUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CoachUiState())
    val uiState: StateFlow<CoachUiState> = _uiState.asStateFlow()

    private var nextId = 0L

    fun onInputChange(text: String) {
        _uiState.update { it.copy(input = text) }
    }

    fun onSend() {
        val state = _uiState.value
        if (!state.canSend) return
        send(state.input.trim())
    }

    fun onSuggestion(text: String) {
        if (_uiState.value.isWaiting) return
        send(text)
    }

    /** Asks again with the same history; the last message is still the user's. */
    fun onRetry() {
        if (_uiState.value.isWaiting) return
        requestReply()
    }

    private fun send(text: String) {
        _uiState.update {
            it.copy(
                messages = it.messages + message(ChatRole.USER, text),
                input = ""
            )
        }
        requestReply()
    }

    private fun requestReply() {
        _uiState.update { it.copy(isWaiting = true, error = null) }

        viewModelScope.launch {
            val result = try {
                val context = buildCoachContext(todayEpochDay())
                coachRepository.reply(_uiState.value.messages, context)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            result.fold(
                onSuccess = { answer ->
                    _uiState.update {
                        it.copy(
                            messages = it.messages + message(ChatRole.COACH, answer),
                            isWaiting = false
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(isWaiting = false, error = "Your coach couldn't answer.")
                    }
                }
            )
        }
    }

    private fun message(role: ChatRole, text: String) = ChatMessage(
        id = nextId++,
        role = role,
        text = text,
        timestamp = Clock.System.now().toEpochMilliseconds()
    )

    private fun todayEpochDay(): Long =
        Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays()
}
