package mk.ukim.finki.blizu.feature.voiceassistant

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import mk.ukim.finki.blizu.core.designsystem.FinkiDimens
import mk.ukim.finki.blizu.core.designsystem.FinkiOutlinedButton
import mk.ukim.finki.blizu.core.designsystem.FinkiSosButton
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme

/**
 * Главен екран на гласовниот асистент. Без состојба (stateless): сè доаѓа од [state],
 * а акциите излегуваат преку callback-ови, за лесно да се тестира и да се прегледува.
 */
@Composable
fun VoiceAssistantScreen(
    state: VoiceAssistantUiState,
    onMicClick: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onSosClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onFallbackClick: () -> Unit = {},
    onStopClick: () -> Unit = {},
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            TopBar(onBack)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (state.messages.isEmpty() && state.partialTranscript.isBlank()) {
                    EmptyState(state.suggestions, onSuggestionClick)
                } else {
                    Conversation(state)
                }
            }
            ControlPanel(state.phase, onMicClick, onSosClick, onFallbackClick, onStopClick)
        }
    }
}

@Composable
private fun TopBar(onBack: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FinkiDimens.Space2, vertical = FinkiDimens.Space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(FinkiDimens.TargetMin)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    modifier = Modifier.size(FinkiDimens.IconMd),
                )
            }
        } else {
            Box(Modifier.size(FinkiDimens.Space2))
        }
        Text(
            "Гласовен асистент",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .padding(start = FinkiDimens.Space2)
                .semantics { heading() },
        )
    }
}

@Composable
private fun EmptyState(
    suggestions: List<String>,
    onSuggestionClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FinkiDimens.Space5, vertical = FinkiDimens.Space4),
        verticalArrangement = Arrangement.spacedBy(FinkiDimens.Space3),
    ) {
        Text("Здраво!", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Допрете на копчето и кажете што ви треба.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "На пример:",
            style = MaterialTheme.typography.bodySmall,
            color = FinkiTheme.extra.inkMuted,
            modifier = Modifier.padding(top = FinkiDimens.Space2),
        )
        suggestions.forEach { suggestion ->
            FinkiOutlinedButton(
                text = suggestion,
                onClick = { onSuggestionClick(suggestion) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Conversation(state: VoiceAssistantUiState) {
    val listState = rememberLazyListState()
    val hasPartial = state.partialTranscript.isNotBlank()
    val count = state.messages.size + if (hasPartial) 1 else 0

    LaunchedEffect(count, state.partialTranscript) {
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(FinkiDimens.Space4),
        verticalArrangement = Arrangement.spacedBy(FinkiDimens.Space3),
    ) {
        items(state.messages, key = { it.id }) { MessageBubble(it) }
        if (hasPartial) {
            item(key = "partial") {
                MessageBubble(ChatMessage(id = -1, text = state.partialTranscript, fromUser = true))
            }
        }
    }
}

@Composable
private fun ControlPanel(
    phase: AssistantPhase,
    onMicClick: () -> Unit,
    onSosClick: () -> Unit,
    onFallbackClick: () -> Unit,
    onStopClick: () -> Unit,
) {
    val x = FinkiTheme.extra
    val status = when (phase) {
        AssistantPhase.Idle -> "Допрете и зборувајте"
        AssistantPhase.Listening -> "Слушам…"
        AssistantPhase.Thinking -> "Размислувам…"
        AssistantPhase.Speaking -> "Одговарам…"
        AssistantPhase.Error -> "Не ве разбрав. Обидете се повторно."
    }
    Column {
        HorizontalDivider(color = x.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(x.surfaceSunken)
                .padding(horizontal = FinkiDimens.Space5, vertical = FinkiDimens.Space4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(FinkiDimens.Space2),
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.titleMedium,
                color = if (phase == AssistantPhase.Error) x.danger else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            MicButton(phase = phase, onClick = onMicClick)
            if (phase == AssistantPhase.Thinking || phase == AssistantPhase.Speaking) {
                FinkiOutlinedButton(
                    text = "Стоп / Откажи",
                    onClick = onStopClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            FinkiOutlinedButton(
                text = "Користи без микрофон",
                onClick = onFallbackClick,
                modifier = Modifier.fillMaxWidth(),
            )
            FinkiSosButton(
                text = "Повикај помош",
                onClick = onSosClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ───────────────────────── Прегледи (Android Studio) ─────────────────────────

private val PreviewChat = listOf(
    ChatMessage(1, "Кога е следниот лек?", fromUser = true),
    ChatMessage(2, "Следниот лек е закажан за 14:00.", fromUser = false),
)

@Preview(name = "Мирување", widthDp = 360, heightDp = 740)
@Preview(name = "Мирување – темна", widthDp = 360, heightDp = 740, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun IdlePreview() = FinkiTheme {
    VoiceAssistantScreen(VoiceAssistantUiState(), {}, {}, {}, onBack = {})
}

@Preview(name = "Слуша", widthDp = 360, heightDp = 740)
@Preview(name = "Слуша – темна", widthDp = 360, heightDp = 740, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ListeningPreview() = FinkiTheme {
    VoiceAssistantScreen(
        VoiceAssistantUiState(phase = AssistantPhase.Listening, partialTranscript = "Кога е следниот"),
        {}, {}, {}, onBack = {},
    )
}

@Preview(name = "Одговара", widthDp = 360, heightDp = 740)
@Composable
private fun SpeakingPreview() = FinkiTheme {
    VoiceAssistantScreen(
        VoiceAssistantUiState(phase = AssistantPhase.Speaking, messages = PreviewChat),
        {}, {}, {}, onBack = {},
    )
}

@Preview(name = "Грешка", widthDp = 360, heightDp = 740)
@Composable
private fun ErrorPreview() = FinkiTheme {
    VoiceAssistantScreen(VoiceAssistantUiState(phase = AssistantPhase.Error), {}, {}, {}, onBack = {})
}

@Preview(name = "Фонт 200%", widthDp = 360, heightDp = 740, fontScale = 2f)
@Composable
private fun LargeFontPreview() = FinkiTheme {
    VoiceAssistantScreen(
        VoiceAssistantUiState(phase = AssistantPhase.Speaking, messages = PreviewChat),
        {}, {}, {}, onBack = {},
    )
}
