package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.signOutFromUltron
import com.example.data.model.AppSection
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.UltronAmbientBackdrop
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodeAssistantScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ImageGeneratorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.WebSearchScreen
import com.example.ui.theme.LocalUltronAccents
import com.example.ui.theme.TextMuted
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.UltronTheme
import com.example.ui.viewmodel.UltronViewModel

private fun iconForSection(section: AppSection): ImageVector = when (section) {
    AppSection.HOME -> Icons.Rounded.Home
    AppSection.CHAT -> Icons.AutoMirrored.Rounded.Chat
    AppSection.VOICE -> Icons.Rounded.GraphicEq
    AppSection.IMAGE_GEN -> Icons.Rounded.Image
    AppSection.WEB_SEARCH -> Icons.Rounded.Public
    AppSection.CODE_ASSISTANT -> Icons.Rounded.Code
    AppSection.HISTORY -> Icons.Rounded.History
    AppSection.SETTINGS -> Icons.Rounded.Settings
}

@Composable
fun UltronAppShell(
    viewModel: UltronViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentSection by viewModel.currentSection.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val streamingChatText by viewModel.streamingChatText.collectAsStateWithLifecycle()
    val chatBusy by viewModel.chatBusy.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val voiceEngineState by viewModel.voiceEngineState.collectAsStateWithLifecycle()
    val voiceSession by viewModel.voiceSession.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val gallery by viewModel.generatedGallery.collectAsStateWithLifecycle()
    val webSearchState by viewModel.webSearchState.collectAsStateWithLifecycle()
    val codeAssistState by viewModel.codeAssistState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingMemorySuggestion by viewModel.pendingMemorySuggestion.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile(
        id = viewModel.currentUserId,
        userId = viewModel.currentUserId,
        displayName = viewModel.userDisplayName
    )

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val activeConversation = remember(conversations, activeConvId) {
        conversations.firstOrNull { it.id == activeConvId }
    }
    val memoryCount = (memoriesState as? UiState.Success)?.data?.size ?: 0

    // Runtime Microphone Permission Handler (ONLY requested when user explicitly clicks mic/orb)
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            pendingMicAction?.invoke()
        } else {
            viewModel.postBanner("Microphone permission denied. Voice input requires microphone access.")
        }
        pendingMicAction = null
    }

    fun requestMicAndRun(action: () -> Unit) {
        val grantedNow = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        hasMicPermission = grantedNow
        if (grantedNow) {
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Back button returns to Home from any secondary section
    BackHandler(enabled = currentSection != AppSection.HOME) {
        viewModel.navigateTo(AppSection.HOME)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    UltronTheme(themeMode = profile.themeMode) {
        val accents = LocalUltronAccents.current

        UltronAmbientBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isExpanded = maxWidth >= 700.dp

                val primaryBottomTabs = listOf(
                    AppSection.HOME,
                    AppSection.CHAT,
                    AppSection.VOICE,
                    AppSection.HISTORY,
                    AppSection.SETTINGS
                )

                val mainBody: @Composable (Modifier) -> Unit = { contentMod ->
                    Column(modifier = contentMod.fillMaxSize()) {
                        // Compact-phone 8-section futuristic quick-switcher rail at top
                        if (!isExpanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppSection.entries.forEach { section ->
                                    val selected = currentSection == section
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) accents.orbPrimary.copy(alpha = 0.28f) else accents.glassSurface.copy(alpha = 0.72f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) UltronCyan else accents.glassBorder
                                        ),
                                        modifier = Modifier
                                            .clickable { viewModel.navigateTo(section) }
                                            .testTag("nav_pill_${section.route}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = iconForSection(section),
                                                contentDescription = section.label,
                                                tint = if (selected) UltronCyan else TextMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = section.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = currentSection,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            modifier = Modifier.weight(1f),
                            label = "ultron_section_content"
                        ) { section ->
                            when (section) {
                                AppSection.HOME -> HomeDashboardScreen(
                                    profile = profile,
                                    conversationsState = conversationsState,
                                    tasksState = tasksState,
                                    onSendQuickChat = { msg -> viewModel.sendChatMessage(msg) },
                                    onOpenVoiceAssistant = { viewModel.navigateTo(AppSection.VOICE) },
                                    onNavigate = { viewModel.navigateTo(it) },
                                    onOpenConversation = { viewModel.openConversation(it) },
                                    onToggleTask = { viewModel.toggleTask(it) }
                                )

                                AppSection.CHAT -> ChatScreen(
                                    activeConversation = activeConversation,
                                    messagesState = activeMessagesState,
                                    streamingText = streamingChatText,
                                    isBusy = chatBusy,
                                    chatError = chatError,
                                    speakingMessageId = speakingMessageId,
                                    isListeningVoice = voiceEngineState.listening,
                                    onSendMessage = { msg -> viewModel.sendChatMessage(msg) },
                                    onStartVoiceInput = {
                                        requestMicAndRun {
                                            viewModel.voiceEngine.startListening { spoken ->
                                                viewModel.sendChatMessage(spoken, speakReply = profile.autoTalkBack)
                                            }
                                        }
                                    },
                                    onStopVoiceInput = { viewModel.stopVoiceListening() },
                                    onNewChat = { viewModel.startNewChat() },
                                    onRenameConversation = { id, title -> viewModel.renameConversation(id, title) },
                                    onDeleteConversation = { id -> viewModel.deleteConversation(id) },
                                    onReactMessage = { msg, emoji -> viewModel.reactToMessage(msg, emoji) },
                                    onSpeakToggle = { msg -> viewModel.toggleSpeakMessage(msg) },
                                    onRegenerateMessage = { msg -> viewModel.regenerateAssistantMessage(msg) },
                                    onRequestSaveMemory = { text -> viewModel.requestSaveMemoryConsent(text) }
                                )

                                AppSection.VOICE -> VoiceAssistantScreen(
                                    profile = profile,
                                    voiceState = voiceEngineState,
                                    sessionState = voiceSession,
                                    hasMicPermission = hasMicPermission,
                                    onRequestMicAndListen = {
                                        requestMicAndRun { viewModel.startVoiceAssistantListening() }
                                    },
                                    onStopListening = { viewModel.stopVoiceListening() },
                                    onStopSpeaking = { viewModel.stopVoiceSpeaking() },
                                    onSubmitTypedVoiceCommand = { cmd -> viewModel.processVoiceTranscript(cmd) },
                                    onSpeakAgain = { text -> viewModel.voiceEngine.speak(text) },
                                    onUpdateVoiceGender = { viewModel.updatePreferences(voiceGender = it) },
                                    onUpdateSpeechSpeed = { viewModel.updatePreferences(speechSpeed = it) },
                                    onUpdateAutoTalkBack = { viewModel.updatePreferences(autoTalkBack = it) }
                                )

                                AppSection.IMAGE_GEN -> ImageGeneratorScreen(
                                    imageGenState = imageGenState,
                                    gallery = gallery,
                                    onGenerateImage = { prompt, ratio -> viewModel.generateImage(prompt, ratio) },
                                    onSaveBitmap = { bmp -> viewModel.saveImageToDevice(bmp) },
                                    onShareBitmap = { bmp, prompt -> viewModel.shareGeneratedImage(bmp, prompt) },
                                    onDeleteGalleryItem = { id -> viewModel.deleteGalleryImage(id) }
                                )

                                AppSection.WEB_SEARCH -> WebSearchScreen(
                                    webSearchState = webSearchState,
                                    onRunSearch = { q -> viewModel.runWebSearch(q) }
                                )

                                AppSection.CODE_ASSISTANT -> CodeAssistantScreen(
                                    codeState = codeAssistState,
                                    onRunCodeAssistant = { lang, mode, prompt, code ->
                                        viewModel.runCodeAssistant(lang, mode, prompt, code)
                                    }
                                )

                                AppSection.HISTORY -> HistoryScreen(
                                    conversationsState = conversationsState,
                                    memoriesState = memoriesState,
                                    tasksState = tasksState,
                                    memoryEnabled = profile.memoryEnabled,
                                    onOpenConversation = { viewModel.openConversation(it) },
                                    onRenameConversation = { id, t -> viewModel.renameConversation(id, t) },
                                    onTogglePinConversation = { viewModel.togglePinConversation(it) },
                                    onDeleteConversation = { viewModel.deleteConversation(it) },
                                    onAddMemory = { cat, text -> viewModel.approveAndSaveMemory(cat, text) },
                                    onEditMemory = { id, cat, text -> viewModel.editMemory(id, cat, text) },
                                    onDeleteMemory = { id -> viewModel.deleteMemory(id) },
                                    onAddTask = { title, notes, cat, due -> viewModel.addTask(title, notes, cat, due) },
                                    onToggleTask = { viewModel.toggleTask(it) },
                                    onDeleteTask = { viewModel.deleteTask(it) }
                                )

                                AppSection.SETTINGS -> SettingsScreen(
                                    profile = profile,
                                    userEmail = viewModel.userEmail,
                                    activeVoiceLabel = voiceEngineState.activeVoiceLabel,
                                    memoryCount = memoryCount,
                                    onUpdateVoiceGender = { viewModel.updatePreferences(voiceGender = it) },
                                    onUpdateSpeechSpeed = { viewModel.updatePreferences(speechSpeed = it) },
                                    onUpdateAutoTalkBack = { viewModel.updatePreferences(autoTalkBack = it) },
                                    onPreviewVoice = { viewModel.previewVoiceSample() },
                                    onUpdateTheme = { viewModel.updatePreferences(themeMode = it) },
                                    onUpdateLanguage = { viewModel.updatePreferences(languageCode = it) },
                                    onUpdateMemoryEnabled = { viewModel.updatePreferences(memoryEnabled = it) },
                                    onOpenMemoryVault = { viewModel.navigateTo(AppSection.HISTORY) },
                                    onClearHistory = { viewModel.clearAllConversationHistory() },
                                    onClearMemories = { viewModel.clearAllMemories() },
                                    onSignOut = {
                                        viewModel.stopVoiceListening()
                                        viewModel.stopVoiceSpeaking()
                                        signOutFromUltron(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }

                if (isExpanded) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = accents.glassSurface.copy(alpha = 0.92f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AppSection.entries.forEach { section ->
                                NavigationRailItem(
                                    selected = currentSection == section,
                                    onClick = { viewModel.navigateTo(section) },
                                    icon = {
                                        Icon(
                                            imageVector = iconForSection(section),
                                            contentDescription = section.label
                                        )
                                    },
                                    label = { Text(section.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = UltronCyan,
                                        selectedTextColor = UltronCyan,
                                        indicatorColor = accents.orbPrimary.copy(alpha = 0.25f)
                                    )
                                )
                            }
                        }
                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.weight(1f)
                        ) { innerPadding ->
                            mainBody(Modifier.padding(innerPadding).statusBarsPadding())
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(
                                containerColor = accents.glassSurface.copy(alpha = 0.94f),
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                primaryBottomTabs.forEach { section ->
                                    val selected = currentSection == section
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(section) },
                                        icon = {
                                            Icon(
                                                imageVector = iconForSection(section),
                                                contentDescription = section.label
                                            )
                                        },
                                        label = { Text(section.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = UltronCyan,
                                            selectedTextColor = UltronCyan,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted,
                                            indicatorColor = accents.orbPrimary.copy(alpha = 0.28f)
                                        ),
                                        modifier = Modifier.testTag("bottom_nav_${section.route}")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        mainBody(Modifier.padding(innerPadding))
                    }
                }
            }
        }

        // Explicit Opt-In Memory Consent Dialog (never auto-saves without consent!)
        if (!pendingMemorySuggestion.isNullOrBlank()) {
            var editableMemory by remember(pendingMemorySuggestion) {
                mutableStateOf(pendingMemorySuggestion.orEmpty())
            }
            AlertDialog(
                onDismissRequest = { viewModel.dismissMemorySuggestion() },
                title = { Text("Save to ULTRON Memory?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ULTRON only saves memories with your explicit approval. Review or edit before saving:",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = editableMemory,
                            onValueChange = { editableMemory = it },
                            minLines = 2
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (editableMemory.isNotBlank()) {
                                viewModel.approveAndSaveMemory("preference", editableMemory.trim())
                            } else {
                                viewModel.dismissMemorySuggestion()
                            }
                        }
                    ) { Text("Approve & Save") }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissMemorySuggestion() }) { Text("Don't Save") }
                }
            )
        }
    }
}
