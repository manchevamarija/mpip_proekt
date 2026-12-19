package mk.ukim.finki.blizu.feature.voiceassistant

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Влез за навигацијата: `composable("voice") { VoiceAssistantRoute(onBack = …, onSos = …) }` */
@Composable
fun VoiceAssistantRoute(
    onBack: () -> Unit,
    onSos: () -> Unit,
    viewModel: VoiceAssistantViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    VoiceAssistantScreen(
        state = state,
        onMicClick = viewModel::onMicClick,
        onSuggestionClick = viewModel::onSuggestionClick,
        onSosClick = onSos,
        onBack = onBack,
    )
}

/**
 * Состојбата на екранот. Јавните `on…Result/Reply` методи се точките каде што се закачува
 * вистинското препознавање говор (SpeechRecognizer) и одговорот на асистентот (TTS / бекенд).
 * Додека не се закачат, [DEMO_MODE] симулира разговор за да се гледа како работи екранот.
 */
class VoiceAssistantViewModel : ViewModel() {

    private val _state = MutableStateFlow(VoiceAssistantUiState())
    val state: StateFlow<VoiceAssistantUiState> = _state.asStateFlow()

    private var nextId = 1L
    private var job: Job? = null

    fun onMicClick() {
        when (_state.value.phase) {
            AssistantPhase.Idle, AssistantPhase.Error -> startListening()
            AssistantPhase.Listening -> finishListening()
            AssistantPhase.Speaking -> stopSpeaking()
            AssistantPhase.Thinking -> Unit
        }
    }

    fun onSuggestionClick(text: String) = submit(text)

    // ── Точки за интеграција ──────────────────────────────────────────────

    fun onPartialResult(text: String) = _state.update { it.copy(partialTranscript = text) }

    fun onFinalResult(text: String) = submit(text)

    fun onRecognitionError() = _state.update {
        it.copy(phase = AssistantPhase.Error, partialTranscript = "")
    }

    fun onReply(text: String) = _state.update {
        it.copy(
            phase = AssistantPhase.Speaking,
            messages = it.messages + ChatMessage(nextId++, text, fromUser = false),
        )
    }

    fun onSpeechDone() = _state.update {
        if (it.phase == AssistantPhase.Speaking) it.copy(phase = AssistantPhase.Idle) else it
    }

    // ── Внатрешна логика ──────────────────────────────────────────────────

    private fun startListening() {
        job?.cancel()
        _state.update { it.copy(phase = AssistantPhase.Listening, partialTranscript = "") }
        // TODO: стартувај SpeechRecognizer; резултатите праќај ги на onPartialResult / onFinalResult.
        if (DEMO_MODE) {
            job = viewModelScope.launch {
                delay(900)
                onPartialResult("Кога е следниот лек?")
            }
        }
    }

    private fun finishListening() {
        // TODO: запри го SpeechRecognizer.
        job?.cancel()
        val heard = _state.value.partialTranscript
        if (heard.isBlank()) onRecognitionError() else submit(heard)
    }

    private fun submit(text: String) {
        job?.cancel()
        _state.update {
            it.copy(
                phase = AssistantPhase.Thinking,
                partialTranscript = "",
                messages = it.messages + ChatMessage(nextId++, text, fromUser = true),
            )
        }
        // TODO: прати го текстот на асистентот; одговорот врати го преку onReply(text).
        if (DEMO_MODE) {
            job = viewModelScope.launch {
                delay(1200)
                onReply("Следниот лек е закажан за 14:00.")
                delay(2500)
                onSpeechDone()
            }
        }
    }

    private fun stopSpeaking() {
        // TODO: запри го TextToSpeech.
        job?.cancel()
        _state.update { it.copy(phase = AssistantPhase.Idle) }
    }

    private companion object {
        const val DEMO_MODE = true
    }
}
