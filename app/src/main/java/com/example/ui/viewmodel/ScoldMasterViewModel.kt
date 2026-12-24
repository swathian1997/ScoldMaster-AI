package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ScoldAiClient
import com.example.data.ai.ScoldAiService
import com.example.data.local.AppDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.FavoriteRoastEntity
import com.example.data.repository.ChatRepository
import com.example.model.ComedyMode
import com.example.model.SlashCommand
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ScoldMasterViewModel"

sealed interface AiTurnState {
    data object Idle : AiTurnState
    data object Loading : AiTurnState
    data class Streaming(val partialText: String) : AiTurnState
    data class Error(val message: String, val failedPrompt: String) : AiTurnState
}

data class RoastCardPreviewData(
    val userPrompt: String,
    val roastResponse: String,
    val mode: ComedyMode
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScoldMasterViewModel internal constructor(
    application: Application,
    repositoryOverride: ChatRepository?,
    aiClientOverride: ScoldAiClient?
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        repositoryOverride = null,
        aiClientOverride = null
    )

    private val repository: ChatRepository by lazy {
        repositoryOverride ?: run {
            val dao = AppDatabase.getInstance(application).scoldMasterDao()
            ChatRepository(dao)
        }
    }

    private val aiService: ScoldAiClient by lazy {
        aiClientOverride ?: ScoldAiService()
    }

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    val sessions: StateFlow<List<ChatSessionEntity>> = repository.sessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteRoastEntity>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<ChatSessionEntity?> = _activeSessionId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeSession(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val messages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiTurnState = MutableStateFlow<AiTurnState>(AiTurnState.Idle)
    val aiTurnState: StateFlow<AiTurnState> = _aiTurnState.asStateFlow()

    private val _roastCardPreview = MutableStateFlow<RoastCardPreviewData?>(null)
    val roastCardPreview: StateFlow<RoastCardPreviewData?> = _roastCardPreview.asStateFlow()

    init {
        viewModelScope.launch {
            val initialId = repository.getOrCreateInitialSession()
            _activeSessionId.value = initialId
        }
    }

    fun selectSession(sessionId: Long) {
        _activeSessionId.value = sessionId
        _aiTurnState.value = AiTurnState.Idle
    }

    fun startNewSession(mode: ComedyMode = ComedyMode.AUTO) {
        viewModelScope.launch {
            val newId = repository.createNewSession(mode = mode)
            _activeSessionId.value = newId
            _aiTurnState.value = AiTurnState.Idle
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            val wasActive = _activeSessionId.value == sessionId
            repository.deleteSession(sessionId)
            if (wasActive) {
                val nextId = repository.getOrCreateInitialSession()
                _activeSessionId.value = nextId
            }
        }
    }

    fun setComedyMode(mode: ComedyMode) {
        val sessionId = _activeSessionId.value ?: return
        viewModelScope.launch {
            repository.updateSessionMode(sessionId, mode)
        }
    }

    fun dismissError() {
        _aiTurnState.value = AiTurnState.Idle
    }

    fun retryFailedPrompt() {
        val errorState = _aiTurnState.value as? AiTurnState.Error ?: return
        val sessionId = _activeSessionId.value ?: return
        val currentMode = ComedyMode.fromName(activeSession.value?.activeModeName)
        runAiCompletion(
            sessionId = sessionId,
            promptToSend = errorState.failedPrompt,
            mode = currentMode,
            saveUserMessage = false
        )
    }

    fun sendUserInput(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        if (_aiTurnState.value is AiTurnState.Loading || _aiTurnState.value is AiTurnState.Streaming) {
            return
        }
        val sessionId = _activeSessionId.value ?: return
        val currentMode = ComedyMode.fromName(activeSession.value?.activeModeName)

        // Handle slash commands
        val lower = trimmed.lowercase()
        when {
            lower == SlashCommand.HELP.command -> {
                viewModelScope.launch {
                    repository.addMessage(sessionId, "user", trimmed, currentMode)
                    repository.addMessage(sessionId, "model", HELP_GUIDE_TEXT, currentMode)
                }
                return
            }

            lower.startsWith(SlashCommand.SAVAGE.command) -> {
                handleModeCommand(sessionId, trimmed, SlashCommand.SAVAGE.command, ComedyMode.SAVAGE,
                    "🔥 SAVAGE MODE ACTIVATED! Hope your self-esteem has health insurance, because I am not holding back now! Drop your question!")
                return
            }

            lower.startsWith(SlashCommand.KANNADA.command) -> {
                handleModeCommand(sessionId, trimmed, SlashCommand.KANNADA.command, ComedyMode.KANNADA,
                    "AYYOO MACHA! Kannada Friend Mode ON guru! En samachara? Swalpa adjust maadi, kelri nimma question! 😂")
                return
            }

            lower.startsWith(SlashCommand.PARENT_MODE.command) -> {
                handleModeCommand(sessionId, trimmed, SlashCommand.PARENT_MODE.command, ComedyMode.PARENTS,
                    "Sharmaji's son already finished his PhD and you are still chatting with an app?! 🙄 Fine, tell me what you want now, beta!")
                return
            }

            lower.startsWith(SlashCommand.NORMAL.command) -> {
                handleModeCommand(sessionId, trimmed, SlashCommand.NORMAL.command, ComedyMode.NORMAL,
                    "Okay, okay, deep breath... Normal Mode activated! No roasting for now. Ask me anything and I will answer politely.")
                return
            }

            lower == SlashCommand.ROAST_ME.command -> {
                runAiCompletion(
                    sessionId = sessionId,
                    promptToSend = trimmed,
                    aiOverridePrompt = "The user ran /roastme! Give them a hilarious, creative, good-natured roast with Indian best-friend humor and finish with a funny mic-drop.",
                    mode = if (currentMode == ComedyMode.NORMAL) ComedyMode.SAVAGE else currentMode,
                    saveUserMessage = true
                )
                return
            }

            lower == SlashCommand.MOTIVATE.command -> {
                runAiCompletion(
                    sessionId = sessionId,
                    promptToSend = trimmed,
                    aiOverridePrompt = "The user ran /motivate! Tease their procrastination playfully first, then give genuinely inspiring, punchy motivational advice.",
                    mode = ComedyMode.MOTIVATIONAL,
                    saveUserMessage = true
                )
                return
            }

            lower == SlashCommand.JOKE.command -> {
                runAiCompletion(
                    sessionId = sessionId,
                    promptToSend = trimmed,
                    aiOverridePrompt = "The user ran /joke! Roast them briefly for needing an AI to entertain them, then deliver a genuinely hilarious, clever joke.",
                    mode = if (currentMode == ComedyMode.NORMAL) ComedyMode.AUTO else currentMode,
                    saveUserMessage = true
                )
                return
            }
        }

        runAiCompletion(
            sessionId = sessionId,
            promptToSend = trimmed,
            mode = currentMode,
            saveUserMessage = true
        )
    }

    private fun handleModeCommand(
        sessionId: Long,
        rawInput: String,
        command: String,
        newMode: ComedyMode,
        switchConfirmation: String
    ) {
        val remainder = rawInput.drop(command.length).trim()
        viewModelScope.launch {
            repository.updateSessionMode(sessionId, newMode)
            if (remainder.isBlank()) {
                repository.addMessage(sessionId, "user", rawInput, newMode)
                repository.addMessage(sessionId, "model", switchConfirmation, newMode)
            } else {
                runAiCompletion(
                    sessionId = sessionId,
                    promptToSend = rawInput,
                    aiOverridePrompt = remainder,
                    mode = newMode,
                    saveUserMessage = true
                )
            }
        }
    }

    private fun runAiCompletion(
        sessionId: Long,
        promptToSend: String,
        aiOverridePrompt: String = promptToSend,
        mode: ComedyMode,
        saveUserMessage: Boolean
    ) {
        viewModelScope.launch {
            try {
                val historyBefore = repository.getMessagesSnapshot(sessionId)
                if (saveUserMessage) {
                    repository.addMessage(sessionId, "user", promptToSend, mode)
                    repository.updateSessionTitleIfDefault(sessionId, promptToSend)
                }

                _aiTurnState.value = AiTurnState.Loading
                val replyText = aiService.streamReply(
                    historyMessages = historyBefore,
                    userInput = aiOverridePrompt,
                    activeMode = mode,
                    onChunk = { accumulated ->
                        if (accumulated.isNotEmpty()) {
                            _aiTurnState.value = AiTurnState.Streaming(accumulated)
                        }
                    }
                )

                if (replyText.isNotBlank()) {
                    repository.addMessage(sessionId, "model", replyText, mode)
                    _aiTurnState.value = AiTurnState.Idle
                } else {
                    _aiTurnState.value = AiTurnState.Error(
                        message = "Scold Master went speechless! Model returned an empty response.",
                        failedPrompt = aiOverridePrompt
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _aiTurnState.value = AiTurnState.Error(
                    message = "Generation timed out. Check your connection and hit Retry!",
                    failedPrompt = aiOverridePrompt
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _aiTurnState.value = AiTurnState.Error(
                    message = e.localizedMessage ?: "Something went wrong talking to Gemini.",
                    failedPrompt = aiOverridePrompt
                )
            }
        }
    }

    fun toggleBookmark(message: ChatMessageEntity) {
        val currentMessages = messages.value
        val index = currentMessages.indexOfFirst { it.id == message.id }
        val precedingUserPrompt = if (index > 0) {
            currentMessages.take(index).lastOrNull { it.role == "user" }?.text.orEmpty()
        } else {
            ""
        }
        viewModelScope.launch {
            repository.toggleBookmark(message, precedingUserPrompt)
        }
    }

    fun removeFavorite(favorite: FavoriteRoastEntity) {
        viewModelScope.launch {
            repository.removeFavorite(favorite)
        }
    }

    fun openRoastCardForMessage(message: ChatMessageEntity) {
        val currentMessages = messages.value
        val index = currentMessages.indexOfFirst { it.id == message.id }
        val prompt = if (index > 0) {
            currentMessages.take(index).lastOrNull { it.role == "user" }?.text
                ?: "Hey Scold Master AI!"
        } else {
            "Hey Scold Master AI!"
        }
        _roastCardPreview.value = RoastCardPreviewData(
            userPrompt = prompt,
            roastResponse = message.text,
            mode = ComedyMode.fromName(message.modeName)
        )
    }

    fun openRoastCardForFavorite(favorite: FavoriteRoastEntity) {
        _roastCardPreview.value = RoastCardPreviewData(
            userPrompt = favorite.userPrompt,
            roastResponse = favorite.roastResponse,
            mode = ComedyMode.fromName(favorite.modeName)
        )
    }

    fun dismissRoastCardPreview() {
        _roastCardPreview.value = null
    }

    companion object {
        private val HELP_GUIDE_TEXT = """
            📜 SCOLD MASTER AI — COMMAND MANUAL!
            
            Oh, so you actually read instructions? Impressive! Here are your powers:
            
            • /roastme — Instant custom roast on demand 🔥
            • /motivate — Tough-love motivation with comedy 💪
            • /joke — Get teased, then get a hilarious joke 😂
            • /savage — Extra sharp Savage Mode 😈
            • /kannada — Switch to Bengaluru Kannada-English comedy 🛺
            • /parentmode — Typical Indian Parent reactions 🩴
            • /normal — Temporarily pause roasting & answer politely 😇
            • /help — Show this manual again
            
            Pro Tip: Tap the ★ Star on any reply to save it to your Hall of Burns, or tap Share Card to export a comic Roast Card!
        """.trimIndent()
    }
}
