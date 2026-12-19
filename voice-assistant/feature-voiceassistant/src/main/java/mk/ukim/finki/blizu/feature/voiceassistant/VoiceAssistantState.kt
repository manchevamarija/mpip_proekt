package mk.ukim.finki.blizu.feature.voiceassistant

/** Во која фаза е асистентот. Екранот го менува изгледот само според ова. */
enum class AssistantPhase { Idle, Listening, Thinking, Speaking, Error }

data class ChatMessage(
    val id: Long,
    val text: String,
    val fromUser: Boolean,
)

data class VoiceAssistantUiState(
    val phase: AssistantPhase = AssistantPhase.Idle,
    val messages: List<ChatMessage> = emptyList(),
    /** Делумен текст додека корисникот зборува (од SpeechRecognizer). */
    val partialTranscript: String = "",
    val suggestions: List<String> = DefaultSuggestions,
)

val DefaultSuggestions = listOf(
    "Кога е следниот лек?",
    "Колку е часот?",
)
