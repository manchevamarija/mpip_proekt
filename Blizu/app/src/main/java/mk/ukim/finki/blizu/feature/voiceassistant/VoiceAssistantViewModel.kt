package mk.ukim.finki.blizu.feature.voiceassistant

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import mk.ukim.finki.blizu.core.designsystem.FallbackContent
import java.util.Locale

@Composable
fun VoiceAssistantRoute(
    viewModel: VoiceAssistantViewModel,
    onSos: () -> Unit,
    onFallbackCommand: (String) -> Unit,
    onMicRequest: () -> Unit = viewModel::onMicClick,
    onLogout: () -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var useFallback by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    if (showLogoutDialog) AlertDialog(
        onDismissRequest = { showLogoutDialog = false },
        title = { Text("Одјава") },
        text = { Text("Дали сакате да се одјавите?") },
        confirmButton = { TextButton(onClick = { showLogoutDialog = false; viewModel.cancelInteraction(); onLogout() }) { Text("Одјави се") } },
        dismissButton = { TextButton(onClick = { showLogoutDialog = false }) { Text("Откажи") } }
    )
    BackHandler(enabled = useFallback) { useFallback = false }
    if (useFallback) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            FallbackContent(
                onVoiceMode = { useFallback = false },
                onCommand = { viewModel.onSuggestionClick(it) },
                modifier = Modifier.systemBarsPadding().imePadding()
            )
        }
    } else {
        Column {
        TextButton(onClick = { showLogoutDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Одјави се") }
        VoiceAssistantScreen(
            state = state,
            modifier = Modifier.weight(1f),
            onMicClick = onMicRequest,
            onSuggestionClick = viewModel::onSuggestionClick,
            onSosClick = onSos,
            onBack = onBack,
            onFallbackClick = { viewModel.cancelInteraction(); useFallback = true },
            onStopClick = viewModel::cancelInteraction,
        )
        }
    }
}

class VoiceAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(VoiceAssistantUiState())
    val state: StateFlow<VoiceAssistantUiState> = _state.asStateFlow()
    private val recorder = WavRecorder()
    private val api = BlizuApi()
    private var job: Job? = null
    private var nextId = 1L
    private var lastReply = ""
    @Volatile private var ttsReady = false
    private var tts: TextToSpeech? = null
    init { tts = TextToSpeech(application) { status ->
        if (status == TextToSpeech.SUCCESS) {
            // A missing Macedonian voice must not silently switch to another language.
            ttsReady = (tts?.setLanguage(Locale.forLanguageTag("mk-MK")) ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
        }
    } }

    fun onPermissionDenied() = fail("Потребна е дозвола за микрофон. Можеш да користиш текст.")
    fun onMicClick() {
        when (_state.value.phase) {
            AssistantPhase.Idle, AssistantPhase.Error -> {
                tts?.stop()
                try { recorder.start(); _state.update { it.copy(phase = AssistantPhase.Listening, partialTranscript = "Снимам… допри повторно за крај") } }
                catch (_: Exception) { fail("Не може да се стартува микрофонот.") }
            }
            AssistantPhase.Listening -> {
                val wav = try { recorder.stop() } catch (_: Exception) { fail("Грешка при снимање."); return }
                _state.update { it.copy(phase = AssistantPhase.Thinking, partialTranscript = "") }
                job?.cancel()
                job = viewModelScope.launch {
                    try {
                        val transcript = withContext(Dispatchers.IO) { api.transcribe(wav) }
                        if (transcript.isBlank()) { fail("Не е препознаен говор."); return@launch }
                        submit(transcript, cancelPrevious = false)
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { fail("Moonshine серверот не е достапен. Користи текст.") }
                }
            }
            AssistantPhase.Speaking -> { tts?.stop(); _state.update { it.copy(phase = AssistantPhase.Idle) } }
            AssistantPhase.Thinking -> cancelInteraction()
        }
    }
    fun onSuggestionClick(text: String) { if (text.isNotBlank()) submit(text) }
    private fun submit(text: String, cancelPrevious: Boolean = true) {
        if (cancelPrevious) job?.cancel()
        recorder.abort()
        tts?.stop()
        _state.update { it.copy(phase = AssistantPhase.Thinking, partialTranscript = "", messages = it.messages + ChatMessage(nextId++, text, true)) }
        job = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { api.command(text) }
                when (result.first) {
                    "STOP" -> { tts?.stop(); _state.update { it.copy(phase = AssistantPhase.Idle) } }
                    "REPEAT" -> respond(lastReply.ifBlank { "Нема претходна порака за повторување." })
                    else -> respond(result.second)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { fail("Не може да се поврзе со серверот. Провери ја адресата и најавата.") }
        }
    }
    private fun respond(reply: String) {
        lastReply = reply
        _state.update { it.copy(phase = AssistantPhase.Speaking, messages = it.messages + ChatMessage(nextId++, reply, false)) }
        if (ttsReady) {
            tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "blizu-${nextId}")
            // No guaranteed utterance callback here: reset UI after a bounded delay.
            job = viewModelScope.launch { delay(8000); _state.update { if (it.phase == AssistantPhase.Speaking) it.copy(phase = AssistantPhase.Idle) else it } }
        } else _state.update { it.copy(phase = AssistantPhase.Idle) }
    }
    private fun fail(message: String) {
        _state.update { it.copy(phase = AssistantPhase.Error, partialTranscript = "", messages = it.messages + ChatMessage(nextId++, message, false)) }
    }
    fun cancelInteraction() {
        job?.cancel(); job = null; recorder.abort(); tts?.stop()
        _state.update { it.copy(phase = AssistantPhase.Idle, partialTranscript = "") }
    }
    override fun onCleared() { cancelInteraction(); tts?.shutdown(); super.onCleared() }
}
