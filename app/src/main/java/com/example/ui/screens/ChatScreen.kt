package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.OrbState
import com.example.ui.components.TypingIndicatorBubble
import com.example.ui.components.UltronOrb
import com.example.ui.components.WhatsAppMessageBubble
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalUltronAccents
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltronCyan

@Composable
fun ChatScreen(
    activeConversation: Conversation?,
    messagesState: UiState<List<ChatMessage>>,
    streamingText: String,
    isBusy: Boolean,
    chatError: String?,
    speakingMessageId: String?,
    isListeningVoice: Boolean,
    onSendMessage: (String) -> Unit,
    onStartVoiceInput: () -> Unit,
    onStopVoiceInput: () -> Unit,
    onNewChat: () -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onReactMessage: (ChatMessage, String) -> Unit,
    onSpeakToggle: (ChatMessage) -> Unit,
    onRegenerateMessage: (ChatMessage) -> Unit,
    onRequestSaveMemory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalUltronAccents.current
    var inputText by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(activeConversation?.title) {
        mutableStateOf(activeConversation?.title.orEmpty())
    }

    val listState = rememberLazyListState()
    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val filteredMessages = remember(allMessages, searchQuery) {
        if (searchQuery.isBlank()) allMessages
        else allMessages.filter { it.content.contains(searchQuery, ignoreCase = true) }
    }

    LaunchedEffect(filteredMessages.size, streamingText.length, isBusy) {
        val total = filteredMessages.size + if (isBusy || streamingText.isNotBlank()) 1 else 0
        if (total > 0) {
            runCatching { listState.animateScrollToItem(total - 1) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // WhatsApp-style dark glass header bar
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (searchMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search in conversation…", color = TextMuted) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = UltronCyan,
                            unfocusedBorderColor = accents.glassBorder,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    IconButton(onClick = {
                        searchQuery = ""
                        searchMode = false
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close search",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeConversation?.title ?: "New ULTRON Chat",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isBusy) "ULTRON is typing…" else "Online • Gemini 3.8 Flash",
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronCyan
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { searchMode = true },
                            modifier = Modifier.testTag("chat_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search conversation",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (activeConversation != null) {
                            IconButton(
                                onClick = {
                                    renameDraft = activeConversation.title
                                    showRenameDialog = true
                                },
                                modifier = Modifier.testTag("chat_rename_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rename conversation",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteConversation(activeConversation.id) },
                                modifier = Modifier.testTag("chat_delete_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete conversation",
                                    tint = ErrorCoral
                                )
                            }
                        }
                        IconButton(
                            onClick = onNewChat,
                            modifier = Modifier.testTag("chat_new_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddComment,
                                contentDescription = "Start new chat",
                                tint = UltronCyan
                            )
                        }
                    }
                }
            }
        }

        // Messages List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = UltronCyan)
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(borderAccent = ErrorCoral) {
                            Text(
                                text = messagesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ErrorCoral
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (filteredMessages.isEmpty() && !isBusy) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            UltronOrb(orbState = OrbState.IDLE, size = 112.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "No matching messages" else stringResource(R.string.welcome_message),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (searchQuery.isBlank()) {
                                val starters = listOf(
                                    "Plan my productive day step by step",
                                    "Explain quantum computing simply",
                                    "Write a clean Kotlin Coroutines example"
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    starters.forEach { starter ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = accents.glassSurface,
                                            border = BorderStroke(1.dp, accents.glassBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSendMessage(starter) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = UltronCyan,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = starter,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredMessages, key = { it.id }) { msg ->
                                WhatsAppMessageBubble(
                                    message = msg,
                                    isSpeakingThis = speakingMessageId == msg.id,
                                    onReact = { emoji -> onReactMessage(msg, emoji) },
                                    onSpeakToggle = { onSpeakToggle(msg) },
                                    onRegenerate = if (msg.role == "assistant") {
                                        { onRegenerateMessage(msg) }
                                    } else null,
                                    onSaveToMemory = if (msg.role == "user") {
                                        { onRequestSaveMemory(msg.content) }
                                    } else null
                                )
                            }
                            if (isBusy || streamingText.isNotBlank()) {
                                item(key = "streaming_typing_indicator") {
                                    TypingIndicatorBubble(streamingText = streamingText)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (chatError != null) {
            Surface(
                color = ErrorCoral.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = chatError,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorCoral,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Bottom Chat Input Bar
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (isListeningVoice) "Listening…" else stringResource(R.string.chat_input_placeholder),
                            color = TextMuted
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color(0x66060812),
                        unfocusedContainerColor = Color(0x66060812),
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isListeningVoice) ErrorCoral
                            else accents.orbCyan.copy(alpha = 0.22f)
                        )
                        .clickable {
                            if (isListeningVoice) onStopVoiceInput() else onStartVoiceInput()
                        }
                        .testTag("chat_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListeningVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isListeningVoice) "Stop voice input" else "Dictate message",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (inputText.isNotBlank() && !isBusy) {
                                    listOf(accents.orbPrimary, accents.orbSecondary)
                                } else {
                                    listOf(Color(0xFF282E42), Color(0xFF1F2538))
                                }
                            )
                        )
                        .clickable(enabled = inputText.isNotBlank() && !isBusy) {
                            val textToSend = inputText.trim()
                            inputText = ""
                            onSendMessage(textToSend)
                        }
                        .testTag("chat_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send chat message",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showRenameDialog && activeConversation != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Conversation Title") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameDraft.isNotBlank()) {
                            onRenameConversation(activeConversation.id, renameDraft.trim())
                        }
                        showRenameDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}
