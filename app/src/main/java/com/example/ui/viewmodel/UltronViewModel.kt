package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.AssistantDeviceActions
import com.example.core.ImageStorageHelper
import com.example.core.VoiceEngine
import com.example.core.VoiceEngineState
import com.example.data.model.AppSection
import com.example.data.model.AssistantTask
import com.example.data.model.ChatMessage
import com.example.data.model.CodeActionMode
import com.example.data.model.CodeLanguage
import com.example.data.model.Conversation
import com.example.data.model.GeneratedImageItem
import com.example.data.model.GroundedSearchResult
import com.example.data.model.UiState
import com.example.data.model.UserMemory
import com.example.data.model.UserProfile
import com.example.data.model.VoiceAssistantReply
import com.example.data.repository.UltronAiRepository
import com.example.data.repository.UltronFirestoreRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "UltronViewModel"

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val prompt: String, val aspectRatio: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

sealed interface WebSearchUiState {
    data object Idle : WebSearchUiState
    data object Loading : WebSearchUiState
    data class Success(val query: String, val result: GroundedSearchResult) : WebSearchUiState
    data class Error(val message: String) : WebSearchUiState
}

sealed interface CodeAssistUiState {
    data object Idle : CodeAssistUiState
    data object Loading : CodeAssistUiState
    data class Streaming(val text: String) : CodeAssistUiState
    data class Success(val text: String) : CodeAssistUiState
    data class Error(val message: String) : CodeAssistUiState
}

data class PendingDeviceAction(
    val label: String,
    val description: String,
    val onExecute: (Context) -> Boolean
)

data class VoiceSessionUiState(
    val processing: Boolean = false,
    val lastUserTranscript: String = "",
    val lastAssistantReply: String = "",
    val lastActionSummary: String = "",
    val pendingDeviceAction: PendingDeviceAction? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class UltronViewModel(
    private val appContext: Context,
    private val firestoreRepo: UltronFirestoreRepository,
    private val aiRepo: UltronAiRepository,
    val voiceEngine: VoiceEngine,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String
) : ViewModel() {

    private val _currentSection = MutableStateFlow(AppSection.HOME)
    val currentSection: StateFlow<AppSection> = _currentSection.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _streamingChatText = MutableStateFlow("")
    val streamingChatText: StateFlow<String> = _streamingChatText.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingMemorySuggestion = MutableStateFlow<String?>(null)
    val pendingMemorySuggestion: StateFlow<String?> = _pendingMemorySuggestion.asStateFlow()

    // Voice Personal Assistant State
    val voiceEngineState: StateFlow<VoiceEngineState> = voiceEngine.state
    private val _voiceSession = MutableStateFlow(VoiceSessionUiState())
    val voiceSession: StateFlow<VoiceSessionUiState> = _voiceSession.asStateFlow()
    private var activeVoiceConversationId: String? = null

    // Image Generation & Gallery State
    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _generatedGallery = MutableStateFlow<List<GeneratedImageItem>>(emptyList())
    val generatedGallery: StateFlow<List<GeneratedImageItem>> = _generatedGallery.asStateFlow()

    // Web Search State
    private val _webSearchState = MutableStateFlow<WebSearchUiState>(WebSearchUiState.Idle)
    val webSearchState: StateFlow<WebSearchUiState> = _webSearchState.asStateFlow()

    // Code Assistant State
    private val _codeAssistState = MutableStateFlow<CodeAssistUiState>(CodeAssistUiState.Idle)
    val codeAssistState: StateFlow<CodeAssistUiState> = _codeAssistState.asStateFlow()

    private var activeChatStreamJob: Job? = null
    private var activeCodeStreamJob: Job? = null

    // --- FIRESTORE REALTIME STREAMS (Two-Tier Error Unwrapping) ---

    val profileState: StateFlow<UiState<UserProfile>> = firestoreRepo.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            val resolved = profile ?: UserProfile(
                id = currentUserId,
                userId = currentUserId,
                displayName = userDisplayName.ifBlank { "Commander" }
            )
            voiceEngine.applyVoicePreferences(
                voiceGender = resolved.voiceGender,
                speechSpeed = resolved.speechSpeed.toFloat(),
                languageCode = resolved.languageCode
            )
            UiState.Success(resolved)
        }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        firestoreRepo.observeConversations(currentUserId)
            .map<List<Conversation>, UiState<List<Conversation>>> { list ->
                val sorted = list.sortedWith(
                    compareByDescending<Conversation> { it.pinned }
                        .thenByDescending { it.updatedAt?.seconds ?: 0L }
                )
                UiState.Success(sorted)
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load conversations"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                firestoreRepo.observeMessages(currentUserId, convId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = unwrapFirestoreError(error)
                        if (fsError == null && error is CancellationException) throw error
                        emit(UiState.Error((fsError ?: error).message ?: "Failed to load messages"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    val memoriesState: StateFlow<UiState<List<UserMemory>>> =
        firestoreRepo.observeMemories(currentUserId)
            .map<List<UserMemory>, UiState<List<UserMemory>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load memories"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val tasksState: StateFlow<UiState<List<AssistantTask>>> =
        firestoreRepo.observeTasks(currentUserId)
            .map<List<AssistantTask>, UiState<List<AssistantTask>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load assistant tasks"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfile(userDisplayName.ifBlank { "Commander" })
        }
        viewModelScope.launch {
            _generatedGallery.value = ImageStorageHelper.loadLocalGallery(appContext)
        }
        viewModelScope.launch {
            voiceEngine.state.collect { vs ->
                if (!vs.speaking && _speakingMessageId.value != null) {
                    _speakingMessageId.value = null
                }
            }
        }
    }

    private fun currentProfile(): UserProfile {
        return (profileState.value as? UiState.Success)?.data ?: UserProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = userDisplayName.ifBlank { "Commander" }
        )
    }

    private fun currentMemories(): List<UserMemory> {
        return (memoriesState.value as? UiState.Success)?.data.orEmpty()
    }

    private fun currentTasks(): List<AssistantTask> {
        return (tasksState.value as? UiState.Success)?.data.orEmpty()
    }

    fun navigateTo(section: AppSection) {
        _currentSection.value = section
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun postBanner(message: String) {
        _statusBanner.value = message
    }

    // --- CONVERSATIONS & CHAT (FEATURE 1 & FEATURE 7) ---

    fun startNewChat() {
        activeChatStreamJob?.cancel()
        _activeConversationId.value = null
        _streamingChatText.value = ""
        _chatBusy.value = false
        _chatError.value = null
        _currentSection.value = AppSection.CHAT
    }

    fun openConversation(conversation: Conversation) {
        activeChatStreamJob?.cancel()
        _activeConversationId.value = conversation.id
        _streamingChatText.value = ""
        _chatBusy.value = false
        _chatError.value = null
        _currentSection.value = AppSection.CHAT
    }

    fun sendChatMessage(rawPrompt: String, speakReply: Boolean = false) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _chatBusy.value) return

        activeChatStreamJob?.cancel()
        activeChatStreamJob = viewModelScope.launch {
            _chatBusy.value = true
            _chatError.value = null
            _streamingChatText.value = ""
            _currentSection.value = AppSection.CHAT

            try {
                var convId = _activeConversationId.value
                val isFirstMessage = convId.isNullOrBlank()
                if (convId.isNullOrBlank()) {
                    val title = prompt.take(48).let { if (prompt.length > 48) "$it…" else it }
                    val createResult = firestoreRepo.createConversation(title = title, mode = "chat")
                    convId = createResult.getOrElse { err ->
                        _chatError.value = err.localizedMessage ?: "Failed to create conversation."
                        return@launch
                    }
                    _activeConversationId.value = convId
                }

                val existingHistory = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
                firestoreRepo.addMessage(
                    conversationId = convId,
                    role = "user",
                    content = prompt,
                    mode = "chat"
                ).onFailure { err ->
                    _chatError.value = err.localizedMessage ?: "Failed to save message."
                    return@launch
                }

                val profile = currentProfile()
                var finalResponse = ""
                aiRepo.streamChatReply(
                    history = existingHistory,
                    userPrompt = prompt,
                    memories = currentMemories(),
                    memoryEnabled = profile.memoryEnabled,
                    languageCode = profile.languageCode
                ).collect { accumulated ->
                    finalResponse = accumulated
                    _streamingChatText.value = accumulated
                }

                firestoreRepo.addMessage(
                    conversationId = convId,
                    role = "assistant",
                    content = finalResponse,
                    mode = "chat"
                )
                firestoreRepo.updateConversationPreview(
                    conversationId = convId,
                    preview = finalResponse.replace("\n", " ").take(140),
                    messageCount = (existingHistory.size + 2).toLong(),
                    newTitleIfFirst = if (isFirstMessage) prompt.take(48) else null
                )

                if (speakReply || profile.autoTalkBack && _currentSection.value == AppSection.VOICE) {
                    voiceEngine.speak(finalResponse)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Chat stream error", e)
                _chatError.value = e.localizedMessage ?: "ULTRON could not generate a response."
            } finally {
                _streamingChatText.value = ""
                _chatBusy.value = false
            }
        }
    }

    fun regenerateAssistantMessage(targetMessage: ChatMessage) {
        val convId = _activeConversationId.value ?: return
        if (_chatBusy.value) return
        val messages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val idx = messages.indexOfFirst { it.id == targetMessage.id }
        if (idx <= 0) return
        val precedingUserMsg = messages.subList(0, idx).lastOrNull { it.role == "user" } ?: return

        activeChatStreamJob?.cancel()
        activeChatStreamJob = viewModelScope.launch {
            _chatBusy.value = true
            _chatError.value = null
            _streamingChatText.value = ""
            try {
                val profile = currentProfile()
                val contextHistory = messages.subList(0, idx - 1)
                var regenerated = ""
                aiRepo.streamChatReply(
                    history = contextHistory,
                    userPrompt = precedingUserMsg.content,
                    memories = currentMemories(),
                    memoryEnabled = profile.memoryEnabled,
                    languageCode = profile.languageCode
                ).collect { chunk ->
                    regenerated = chunk
                    _streamingChatText.value = chunk
                }
                firestoreRepo.updateAssistantMessageContent(
                    conversationId = convId,
                    messageId = targetMessage.id,
                    newContent = regenerated
                )
                firestoreRepo.updateConversationPreview(
                    conversationId = convId,
                    preview = regenerated.replace("\n", " ").take(140),
                    messageCount = messages.size.toLong()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Regenerate failed", e)
                _chatError.value = e.localizedMessage ?: "Failed to regenerate answer."
            } finally {
                _streamingChatText.value = ""
                _chatBusy.value = false
            }
        }
    }

    fun reactToMessage(message: ChatMessage, reaction: String) {
        val convId = message.conversationId.ifBlank { _activeConversationId.value.orEmpty() }
        if (convId.isBlank() || message.id.isBlank()) return
        viewModelScope.launch {
            firestoreRepo.updateMessageReaction(convId, message.id, reaction)
        }
    }

    fun toggleSpeakMessage(message: ChatMessage) {
        if (_speakingMessageId.value == message.id && voiceEngine.state.value.speaking) {
            voiceEngine.stopSpeaking()
            _speakingMessageId.value = null
        } else {
            _speakingMessageId.value = message.id
            voiceEngine.speak(message.content) {
                _speakingMessageId.value = null
            }
        }
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        viewModelScope.launch {
            firestoreRepo.renameConversation(conversationId, newTitle)
                .onSuccess { postBanner("Conversation renamed.") }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to rename conversation.") }
        }
    }

    fun togglePinConversation(conversation: Conversation) {
        viewModelScope.launch {
            firestoreRepo.togglePinConversation(conversation.id, !conversation.pinned)
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteConversation(conversationId)
                .onSuccess {
                    if (_activeConversationId.value == conversationId) {
                        _activeConversationId.value = null
                    }
                    if (activeVoiceConversationId == conversationId) {
                        activeVoiceConversationId = null
                    }
                    postBanner("Conversation deleted.")
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to delete conversation.") }
        }
    }

    // --- ADVANCED PERSONAL ASSISTANT VOICE MODE (FEATURE 2) ---

    fun startVoiceAssistantListening() {
        voiceEngine.clearError()
        _voiceSession.value = _voiceSession.value.copy(errorMessage = null)
        voiceEngine.startListening { transcript ->
            processVoiceTranscript(transcript)
        }
    }

    fun stopVoiceListening() {
        voiceEngine.stopListening()
    }

    fun stopVoiceSpeaking() {
        voiceEngine.stopSpeaking()
        _speakingMessageId.value = null
    }

    fun processVoiceTranscript(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isEmpty()) return

        viewModelScope.launch {
            _voiceSession.value = _voiceSession.value.copy(
                processing = true,
                lastUserTranscript = cleaned,
                errorMessage = null,
                pendingDeviceAction = null
            )

            val profile = currentProfile()
            val openTaskTitles = currentTasks().filter { !it.completed }.map { it.title }

            val aiResult = aiRepo.processVoiceAssistantCommand(
                spokenText = cleaned,
                recentVoiceHistory = emptyList(),
                memories = currentMemories(),
                memoryEnabled = profile.memoryEnabled,
                activeTaskTitles = openTaskTitles,
                languageCode = profile.languageCode
            )

            aiResult.onSuccess { reply ->
                val actionSummary = executeVoiceAssistantAction(reply, cleaned)
                persistVoiceExchange(cleaned, reply.spokenReply, actionSummary)

                if (profile.memoryEnabled && !reply.suggestedMemory.isNullOrBlank()) {
                    _pendingMemorySuggestion.value = reply.suggestedMemory
                }

                _voiceSession.value = _voiceSession.value.copy(
                    processing = false,
                    lastAssistantReply = reply.spokenReply,
                    lastActionSummary = actionSummary,
                    errorMessage = null
                )

                if (profile.autoTalkBack) {
                    voiceEngine.speak(reply.spokenReply)
                }
            }.onFailure { err ->
                _voiceSession.value = _voiceSession.value.copy(
                    processing = false,
                    errorMessage = err.localizedMessage ?: "ULTRON could not process your voice command."
                )
            }
        }
    }

    private suspend fun executeVoiceAssistantAction(
        reply: VoiceAssistantReply,
        rawTranscript: String
    ): String {
        return when (reply.actionType) {
            "create_task", "create_reminder", "create_note" -> {
                val category = when (reply.actionType) {
                    "create_reminder" -> "reminder"
                    "create_note" -> "note"
                    else -> "task"
                }
                val title = reply.actionTitle.ifBlank { rawTranscript.take(120) }
                val res = firestoreRepo.addAssistantTask(
                    title = title,
                    notes = reply.actionDetail,
                    category = category,
                    dueLabel = reply.actionDueLabel
                )
                if (res.isSuccess) {
                    "Saved ${category.replaceFirstChar { it.uppercase() }}: $title"
                } else {
                    "Failed to save $category"
                }
            }

            "set_alarm" -> {
                val hour = (reply.actionHour ?: 7).coerceIn(0, 23)
                val minute = (reply.actionMinute ?: 0).coerceIn(0, 59)
                val label = reply.actionTitle.ifBlank { "ULTRON Alarm" }
                val formatted = String.format("%02d:%02d", hour, minute)
                val action = PendingDeviceAction(
                    label = "Open Clock Alarm ($formatted)",
                    description = label,
                    onExecute = { ctx -> AssistantDeviceActions.setAlarm(ctx, hour, minute, label) }
                )
                _voiceSession.value = _voiceSession.value.copy(pendingDeviceAction = action)
                val launched = action.onExecute(appContext)
                if (launched) "Alarm intent opened for $formatted" else "Ready to set alarm for $formatted"
            }

            "set_timer" -> {
                val seconds = (reply.actionSeconds ?: 300).coerceIn(5, 86400)
                val label = reply.actionTitle.ifBlank { "ULTRON Timer" }
                val mins = seconds / 60
                val remSec = seconds % 60
                val pretty = if (mins > 0) "${mins}m ${remSec}s" else "${remSec}s"
                val action = PendingDeviceAction(
                    label = "Start Timer ($pretty)",
                    description = label,
                    onExecute = { ctx -> AssistantDeviceActions.setTimer(ctx, seconds, label) }
                )
                _voiceSession.value = _voiceSession.value.copy(pendingDeviceAction = action)
                val launched = action.onExecute(appContext)
                if (launched) "Timer intent opened for $pretty" else "Ready to start $pretty timer"
            }

            "create_calendar_event" -> {
                val title = reply.actionTitle.ifBlank { "ULTRON Event" }
                val detail = reply.actionDetail
                val action = PendingDeviceAction(
                    label = "Add to Calendar",
                    description = title,
                    onExecute = { ctx -> AssistantDeviceActions.createCalendarEvent(ctx, title, detail) }
                )
                _voiceSession.value = _voiceSession.value.copy(pendingDeviceAction = action)
                action.onExecute(appContext)
                "Calendar event prepared: $title"
            }

            "open_maps" -> {
                val query = reply.actionTitle.ifBlank { rawTranscript }
                val action = PendingDeviceAction(
                    label = "Open in Maps",
                    description = query,
                    onExecute = { ctx -> AssistantDeviceActions.openMapsSearch(ctx, query) }
                )
                _voiceSession.value = _voiceSession.value.copy(pendingDeviceAction = action)
                action.onExecute(appContext)
                "Maps search opened: $query"
            }

            "draft_email" -> {
                val subject = reply.actionTitle.ifBlank { "Message from ULTRON" }
                val body = reply.actionDetail
                val action = PendingDeviceAction(
                    label = "Open Email Draft",
                    description = subject,
                    onExecute = { ctx -> AssistantDeviceActions.draftEmail(ctx, "", subject, body) }
                )
                _voiceSession.value = _voiceSession.value.copy(pendingDeviceAction = action)
                action.onExecute(appContext)
                "Email draft prepared: $subject"
            }

            "navigate" -> {
                val section = AppSection.entries.firstOrNull { it.route == reply.targetSection }
                if (section != null) {
                    _currentSection.value = section
                    "Opened ${section.label}"
                } else ""
            }

            "web_search" -> {
                val q = reply.actionTitle.ifBlank { rawTranscript }
                _currentSection.value = AppSection.WEB_SEARCH
                runWebSearch(q)
                "Live Web Search started: $q"
            }

            "generate_image" -> {
                val p = reply.actionTitle.ifBlank { rawTranscript }
                _currentSection.value = AppSection.IMAGE_GEN
                generateImage(p, "1:1")
                "Generating image: $p"
            }

            "generate_code" -> {
                val p = reply.actionTitle.ifBlank { rawTranscript }
                _currentSection.value = AppSection.CODE_ASSISTANT
                runCodeAssistant(CodeLanguage.KOTLIN, CodeActionMode.GENERATE, p, "")
                "Code Assistant started"
            }

            else -> ""
        }
    }

    private suspend fun persistVoiceExchange(
        userText: String,
        assistantReply: String,
        actionSummary: String
    ) {
        var convId = activeVoiceConversationId
        if (convId.isNullOrBlank()) {
            val created = firestoreRepo.createConversation(
                title = "Voice: ${userText.take(40)}",
                mode = "voice"
            ).getOrNull() ?: return
            convId = created
            activeVoiceConversationId = created
        }
        firestoreRepo.addMessage(convId, "user", userText, "voice")
        firestoreRepo.addMessage(
            conversationId = convId,
            role = "assistant",
            content = assistantReply,
            mode = "voice",
            actionSummary = actionSummary
        )
        firestoreRepo.updateConversationPreview(
            conversationId = convId,
            preview = assistantReply.take(140),
            messageCount = 2L
        )
    }

    // --- FEATURE 3: IMAGE GENERATION ---

    fun generateImage(prompt: String, aspectRatio: String) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return

        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            val res = aiRepo.generateImage(cleaned, aspectRatio)
            res.onSuccess { bitmap ->
                _imageGenState.value = ImageGenUiState.Success(bitmap, cleaned, aspectRatio)
                val savedItem = ImageStorageHelper.saveToLocalGallery(
                    appContext,
                    bitmap,
                    cleaned,
                    aspectRatio
                )
                _generatedGallery.value = listOf(savedItem) + _generatedGallery.value.filterNot { it.id == savedItem.id }
            }.onFailure { err ->
                _imageGenState.value = ImageGenUiState.Error(
                    err.localizedMessage ?: "Failed to generate image."
                )
            }
        }
    }

    fun saveImageToDevice(bitmap: Bitmap) {
        viewModelScope.launch {
            ImageStorageHelper.saveBitmapToDevicePhotos(appContext, bitmap)
                .onSuccess { msg -> postBanner(msg) }
                .onFailure { err -> postBanner(err.localizedMessage ?: "Failed to save image.") }
        }
    }

    fun shareGeneratedImage(bitmap: Bitmap, prompt: String) {
        viewModelScope.launch {
            ImageStorageHelper.shareBitmap(appContext, bitmap, prompt)
                .onFailure { err -> postBanner(err.localizedMessage ?: "Failed to share image.") }
        }
    }

    fun deleteGalleryImage(id: String) {
        viewModelScope.launch {
            _generatedGallery.value = ImageStorageHelper.deleteFromLocalGallery(appContext, id)
            postBanner("Removed image from gallery.")
        }
    }

    // --- FEATURE 4: WEB SEARCH GROUNDING ---

    fun runWebSearch(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return

        viewModelScope.launch {
            _webSearchState.value = WebSearchUiState.Loading
            val profile = currentProfile()
            val result = aiRepo.performWebSearch(query, profile.languageCode)
            result.onSuccess { grounded ->
                _webSearchState.value = WebSearchUiState.Success(query, grounded)
                // Save to synced search history
                val convId = firestoreRepo.createConversation("Search: ${query.take(40)}", "search").getOrNull()
                if (convId != null) {
                    firestoreRepo.addMessage(convId, "user", query, "search")
                    firestoreRepo.addMessage(
                        conversationId = convId,
                        role = "assistant",
                        content = grounded.explanation,
                        mode = "search",
                        sources = grounded.verifiedSources
                    )
                    firestoreRepo.updateConversationPreview(
                        conversationId = convId,
                        preview = grounded.explanation.replace("\n", " ").take(140),
                        messageCount = 2L
                    )
                }
            }.onFailure { err ->
                _webSearchState.value = WebSearchUiState.Error(
                    err.localizedMessage ?: "Web search is currently unavailable."
                )
            }
        }
    }

    // --- FEATURE 6: CODE ASSISTANT ---

    fun runCodeAssistant(
        language: CodeLanguage,
        mode: CodeActionMode,
        prompt: String,
        existingCode: String
    ) {
        if (prompt.isBlank() && existingCode.isBlank()) return
        activeCodeStreamJob?.cancel()
        activeCodeStreamJob = viewModelScope.launch {
            _codeAssistState.value = CodeAssistUiState.Loading
            try {
                val profile = currentProfile()
                var finalOutput = ""
                aiRepo.streamCodeAssistance(
                    language = language,
                    mode = mode,
                    prompt = prompt.trim(),
                    existingCode = existingCode.trim(),
                    languageCode = profile.languageCode
                ).collect { chunk ->
                    finalOutput = chunk
                    _codeAssistState.value = CodeAssistUiState.Streaming(chunk)
                }
                _codeAssistState.value = CodeAssistUiState.Success(finalOutput)

                val summaryTitle = "${language.label} ${mode.label}: ${(prompt.ifBlank { existingCode }).take(34)}"
                val convId = firestoreRepo.createConversation(summaryTitle, "code").getOrNull()
                if (convId != null) {
                    firestoreRepo.addMessage(
                        convId,
                        "user",
                        prompt.ifBlank { "Analyze ${language.label} code" },
                        "code",
                        codeLanguage = language.label
                    )
                    firestoreRepo.addMessage(
                        convId,
                        "assistant",
                        finalOutput,
                        "code",
                        codeLanguage = language.label
                    )
                    firestoreRepo.updateConversationPreview(
                        convId,
                        finalOutput.replace("\n", " ").take(140),
                        2L
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Code assistant error", e)
                _codeAssistState.value = CodeAssistUiState.Error(
                    e.localizedMessage ?: "Code generation failed."
                )
            }
        }
    }

    // --- FEATURE 5: OPT-IN MEMORY & PERSONAL ASSISTANT TASKS ---

    fun requestSaveMemoryConsent(candidateText: String) {
        _pendingMemorySuggestion.value = candidateText.trim().take(500)
    }

    fun dismissMemorySuggestion() {
        _pendingMemorySuggestion.value = null
    }

    fun approveAndSaveMemory(category: String, content: String) {
        viewModelScope.launch {
            firestoreRepo.addMemory(category, content)
                .onSuccess {
                    _pendingMemorySuggestion.value = null
                    postBanner("Saved to ULTRON Memory.")
                }
                .onFailure { postBanner(it.localizedMessage ?: "Could not save memory.") }
        }
    }

    fun editMemory(memoryId: String, category: String, content: String) {
        viewModelScope.launch {
            firestoreRepo.updateMemory(memoryId, category, content)
                .onSuccess { postBanner("Memory updated.") }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to update memory.") }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteMemory(memoryId)
                .onSuccess { postBanner("Memory deleted.") }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to delete memory.") }
        }
    }

    fun addTask(title: String, notes: String, category: String, dueLabel: String) {
        viewModelScope.launch {
            firestoreRepo.addAssistantTask(title, notes, category, dueLabel)
                .onSuccess { postBanner("Added to your Personal Assistant list.") }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to add item.") }
        }
    }

    fun toggleTask(task: AssistantTask) {
        viewModelScope.launch {
            firestoreRepo.toggleTaskCompleted(task.id, !task.completed)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteTask(taskId)
        }
    }

    // --- SETTINGS & PRIVACY ---

    fun updatePreferences(
        memoryEnabled: Boolean? = null,
        voiceGender: String? = null,
        speechSpeed: Double? = null,
        languageCode: String? = null,
        themeMode: String? = null,
        autoTalkBack: Boolean? = null
    ) {
        viewModelScope.launch {
            val current = currentProfile()
            voiceEngine.applyVoicePreferences(
                voiceGender = voiceGender ?: current.voiceGender,
                speechSpeed = (speechSpeed ?: current.speechSpeed).toFloat(),
                languageCode = languageCode ?: current.languageCode
            )
            firestoreRepo.updateProfilePreferences(
                memoryEnabled = memoryEnabled,
                voiceGender = voiceGender,
                speechSpeed = speechSpeed,
                languageCode = languageCode,
                themeMode = themeMode,
                autoTalkBack = autoTalkBack
            ).onFailure {
                postBanner(it.localizedMessage ?: "Failed to sync setting.")
            }
        }
    }

    fun previewVoiceSample() {
        val profile = currentProfile()
        voiceEngine.applyVoicePreferences(
            voiceGender = profile.voiceGender,
            speechSpeed = profile.speechSpeed.toFloat(),
            languageCode = profile.languageCode
        )
        voiceEngine.speak("Hello, I'm ULTRON. Your personal assistant voice is calibrated and ready.")
    }

    fun clearAllConversationHistory() {
        viewModelScope.launch {
            firestoreRepo.clearAllConversations()
                .onSuccess {
                    _activeConversationId.value = null
                    activeVoiceConversationId = null
                    postBanner("All conversation history cleared.")
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to clear history.") }
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            firestoreRepo.clearAllMemories()
                .onSuccess { postBanner("All saved memories deleted.") }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to clear memories.") }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }

    companion object {
        fun provideFactory(
            context: Context,
            userId: String,
            displayName: String,
            email: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val dbId = appCtx.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                UltronViewModel(
                    appContext = appCtx,
                    firestoreRepo = UltronFirestoreRepository(db),
                    aiRepo = UltronAiRepository(),
                    voiceEngine = VoiceEngine(appCtx),
                    currentUserId = userId,
                    userDisplayName = displayName,
                    userEmail = email
                )
            }
        }
    }
}
