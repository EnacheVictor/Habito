package com.victorenache.habito.ui.coach

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.model.ChatMessage
import com.victorenache.habito.domain.model.ChatRole
import com.victorenache.habito.ui.theme.Accent
import com.victorenache.habito.ui.theme.HabitoShapes
import com.victorenache.habito.ui.theme.Hairline
import com.victorenache.habito.ui.theme.Ink
import com.victorenache.habito.ui.theme.InkFaint
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.theme.SurfaceLow
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.sparkles
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import com.victorenache.habito.ui.theme.Canvas as CanvasColor

private val Suggestions = listOf(
    "How am I doing this week?",
    "Which habit is slipping?",
    "What should I focus on today?"
)

@Composable
fun CoachScreen(viewModel: CoachViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    CoachContent(
        state = state,
        onInputChange = viewModel::onInputChange,
        onSend = viewModel::onSend,
        onSuggestion = viewModel::onSuggestion,
        onRetry = viewModel::onRetry
    )
}

@Composable
private fun CoachContent(
    state: CoachUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onSuggestion: (String) -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        Text(
            text = "Coach",
            style = MaterialTheme.typography.titleLarge,
            color = Ink,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (state.messages.isEmpty() && !state.isWaiting) {
                EmptyState(enabled = !state.isWaiting, onSuggestion = onSuggestion)
            } else {
                Conversation(state = state, onRetry = onRetry)
            }
        }

        InputBar(
            value = state.input,
            canSend = state.canSend,
            onValueChange = onInputChange,
            onSend = onSend
        )
    }
}

@Composable
private fun Conversation(state: CoachUiState, onRetry: () -> Unit) {
    val listState = rememberLazyListState()
    val itemCount = state.messages.size +
        (if (state.isWaiting) 1 else 0) +
        (if (state.error != null) 1 else 0)

    // Keep the newest message, typing indicator or error in view.
    LaunchedEffect(itemCount) {
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(state.messages, key = { it.id }) { message ->
            when (message.role) {
                ChatRole.USER -> UserMessage(message)
                ChatRole.COACH -> CoachMessage(message)
            }
        }
        if (state.isWaiting) {
            item(key = "typing") { TypingIndicator() }
        }
        state.error?.let { error ->
            item(key = "error") { ErrorRow(error, onRetry) }
        }
    }
}

@Composable
private fun UserMessage(message: ChatMessage) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            modifier = Modifier
                .clip(HabitoShapes.Card)
                .background(SurfaceLow)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun CoachMessage(message: ChatMessage) {
    CoachRow {
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink
        )
    }
}

/** Sparkles mark followed by coach content, aligned to the first line of text. */
@Composable
private fun CoachRow(content: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(end = 32.dp)) {
        Icon(
            painter = painterResource(Res.drawable.sparkles),
            contentDescription = null,
            tint = InkMuted, // The coach mark is chrome: neutral.
            modifier = Modifier.padding(top = 3.dp).size(16.dp)
        )
        Spacer(Modifier.width(10.dp))
        content()
    }
}

@Composable
private fun TypingIndicator() {
    val transition = rememberInfiniteTransition(label = "typing")

    CoachRow {
        Row(
            modifier = Modifier.height(22.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val alpha by transition.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 500),
                        repeatMode = RepeatMode.Reverse,
                        initialStartOffset = StartOffset(index * 160)
                    ),
                    label = "dot$index"
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .alpha(alpha)
                        .background(InkMuted, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun ErrorRow(error: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 26.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = error,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )
        Text(
            text = "Try again",
            style = MaterialTheme.typography.bodySmall,
            color = Accent,
            modifier = Modifier
                .clip(HabitoShapes.Small)
                .clickable(onClick = onRetry)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun EmptyState(enabled: Boolean, onSuggestion: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Ask about your habits, streaks or what to focus on",
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Suggestions.forEach { suggestion ->
                Text(
                    text = suggestion,
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink,
                    modifier = Modifier
                        .clip(HabitoShapes.Pill)
                        .background(SurfaceLow)
                        .clickable(enabled = enabled) { onSuggestion(suggestion) }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun InputBar(
    value: String,
    canSend: Boolean,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(HabitoShapes.Card)
                .background(SurfaceLow)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
                cursorBrush = SolidColor(Accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text(
                            text = "Ask your coach",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                    inner()
                }
            )
        }
        Spacer(Modifier.width(8.dp))
        SendButton(enabled = canSend, onClick = onSend)
    }
}

@Composable
private fun SendButton(enabled: Boolean, onClick: () -> Unit) {
    val arrow = if (enabled) CanvasColor else InkFaint

    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(if (enabled) Accent else Hairline)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // An upward arrow: shaft plus two head strokes.
        Canvas(Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val stroke = 2.dp.toPx()
            val top = Offset(w / 2, h * 0.12f)
            drawLine(arrow, Offset(w / 2, h * 0.88f), top, stroke, StrokeCap.Round)
            drawLine(arrow, Offset(w * 0.18f, h * 0.44f), top, stroke, StrokeCap.Round)
            drawLine(arrow, Offset(w * 0.82f, h * 0.44f), top, stroke, StrokeCap.Round)
        }
    }
}
