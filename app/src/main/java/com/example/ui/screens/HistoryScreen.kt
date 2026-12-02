package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AssistantTask
import com.example.data.model.Conversation
import com.example.data.model.UiState
import com.example.data.model.UserMemory
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalUltronAccents
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.WarningAmber

@Composable
fun HistoryScreen(
    conversationsState: UiState<List<Conversation>>,
    memoriesState: UiState<List<UserMemory>>,
    tasksState: UiState<List<AssistantTask>>,
    memoryEnabled: Boolean,
    onOpenConversation: (Conversation) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onTogglePinConversation: (Conversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onAddMemory: (String, String) -> Unit,
    onEditMemory: (String, String, String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onAddTask: (String, String, String, String) -> Unit,
    onToggleTask: (AssistantTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalUltronAccents.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var modeFilter by remember { mutableStateOf("all") }

    var renameTarget by remember { mutableStateOf<Conversation?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var editMemoryTarget by remember { mutableStateOf<UserMemory?>(null) }
    var memoryContentDraft by remember { mutableStateOf("") }
    var memoryCategoryDraft by remember { mutableStateOf("preference") }

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var taskTitleDraft by remember { mutableStateOf("") }
    var taskDueDraft by remember { mutableStateOf("") }
    var taskCategoryDraft by remember { mutableStateOf("reminder") }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "History & Vault",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Synced conversations, opt-in memories, and personal tasks",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = UltronCyan
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Chats") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Memories") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Tasks") }
            )
        }

        when (selectedTab) {
            0 -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = UltronCyan) },
                        placeholder = { Text("Search conversations…", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = UltronCyan,
                            unfocusedBorderColor = accents.glassBorder,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all" to "All", "chat" to "Chat", "voice" to "Voice", "search" to "Web", "code" to "Code").forEach { (k, lbl) ->
                            FilterChip(
                                selected = modeFilter == k,
                                onClick = { modeFilter = k },
                                label = { Text(lbl) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accents.orbPrimary.copy(alpha = 0.28f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    when (conversationsState) {
                        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                            CircularProgressIndicator(color = UltronCyan)
                        }
                        is UiState.Error -> GlassCard(borderAccent = ErrorCoral) {
                            Text(conversationsState.message, color = ErrorCoral)
                        }
                        is UiState.Success -> {
                            val filtered = conversationsState.data.filter { c ->
                                (modeFilter == "all" || c.mode == modeFilter) &&
                                    (searchQuery.isBlank() ||
                                        c.title.contains(searchQuery, ignoreCase = true) ||
                                        c.lastMessagePreview.contains(searchQuery, ignoreCase = true))
                            }
                            if (filtered.isEmpty()) {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No matching conversations found.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 18.dp)
                                ) {
                                    items(filtered, key = { it.id }) { conv ->
                                        GlassCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            cornerRadius = 18.dp,
                                            contentPadding = PaddingValues(12.dp),
                                            onClick = { onOpenConversation(conv) }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = when (conv.mode) {
                                                        "voice" -> Icons.Rounded.GraphicEq
                                                        "search" -> Icons.Rounded.Public
                                                        "code" -> Icons.Rounded.Code
                                                        else -> Icons.AutoMirrored.Rounded.Chat
                                                    },
                                                    contentDescription = null,
                                                    tint = UltronCyan,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = conv.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (conv.lastMessagePreview.isNotBlank()) {
                                                        Text(
                                                            text = conv.lastMessagePreview,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = TextSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = { onTogglePinConversation(conv) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PushPin,
                                                        contentDescription = "Pin conversation",
                                                        tint = if (conv.pinned) UltronCyan else TextMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    renameTarget = conv
                                                    renameDraft = conv.title
                                                }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "Rename",
                                                        tint = TextSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Delete,
                                                        contentDescription = "Delete",
                                                        tint = ErrorCoral,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = if (memoryEnabled) "MEMORY ACTIVE" else "MEMORY PAUSED",
                            accent = if (memoryEnabled) SuccessMint else WarningAmber,
                            icon = Icons.Rounded.Memory
                        )
                        TextButton(
                            onClick = {
                                memoryCategoryDraft = "preference"
                                memoryContentDraft = ""
                                editMemoryTarget = null
                                showAddMemoryDialog = true
                            },
                            modifier = Modifier.testTag("add_memory_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = UltronCyan)
                            Text("Add Memory", color = UltronCyan)
                        }
                    }
                    Text(
                        text = stringResource(R.string.memory_privacy_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    when (memoriesState) {
                        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                            CircularProgressIndicator(color = UltronCyan)
                        }
                        is UiState.Error -> GlassCard(borderAccent = ErrorCoral) {
                            Text(memoriesState.message, color = ErrorCoral)
                        }
                        is UiState.Success -> {
                            if (memoriesState.data.isEmpty()) {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No saved memories yet. Enable Memory in Settings and approve preferences you want ULTRON to remember.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 18.dp)
                                ) {
                                    items(memoriesState.data, key = { it.id }) { mem ->
                                        GlassCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = mem.category.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = UltronCyan
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = mem.content,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    editMemoryTarget = mem
                                                    memoryCategoryDraft = mem.category
                                                    memoryContentDraft = mem.content
                                                    showAddMemoryDialog = true
                                                }) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", tint = TextSecondary)
                                                }
                                                IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete memory", tint = ErrorCoral)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PERSONAL ASSISTANT TASKS & REMINDERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronCyan
                        )
                        TextButton(
                            onClick = {
                                taskTitleDraft = ""
                                taskDueDraft = ""
                                taskCategoryDraft = "reminder"
                                showAddTaskDialog = true
                            },
                            modifier = Modifier.testTag("add_task_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = UltronCyan)
                            Text("Add", color = UltronCyan)
                        }
                    }

                    when (tasksState) {
                        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                            CircularProgressIndicator(color = UltronCyan)
                        }
                        is UiState.Error -> GlassCard(borderAccent = ErrorCoral) {
                            Text(tasksState.message, color = ErrorCoral)
                        }
                        is UiState.Success -> {
                            if (tasksState.data.isEmpty()) {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No tasks or reminders yet. Say \"Remind me to...\" in Voice mode or tap Add above.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 18.dp)
                                ) {
                                    items(tasksState.data, key = { it.id }) { task ->
                                        GlassCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = "Toggle completion",
                                                    tint = if (task.completed) SuccessMint else UltronCyan,
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clickable { onToggleTask(task) }
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = task.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                                        color = if (task.completed) TextMuted else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    val meta = listOfNotNull(
                                                        task.category.uppercase(),
                                                        task.dueLabel.takeIf { it.isNotBlank() }
                                                    ).joinToString(" • ")
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = UltronCyan
                                                    )
                                                }
                                                IconButton(onClick = { onDeleteTask(task.id) }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = ErrorCoral)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Title") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = renameTarget
                    if (target != null && renameDraft.isNotBlank()) {
                        onRenameConversation(target.id, renameDraft.trim())
                    }
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            title = { Text(if (editMemoryTarget == null) "Save Approved Memory" else "Edit Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Only save preferences you explicitly approve. Avoid passwords or financial credentials.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("preference", "work", "routine").forEach { cat ->
                            FilterChip(
                                selected = memoryCategoryDraft == cat,
                                onClick = { memoryCategoryDraft = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = memoryContentDraft,
                        onValueChange = { memoryContentDraft = it },
                        label = { Text("Memory Detail") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (memoryContentDraft.isNotBlank()) {
                        val target = editMemoryTarget
                        if (target == null) {
                            onAddMemory(memoryCategoryDraft, memoryContentDraft.trim())
                        } else {
                            onEditMemory(target.id, memoryCategoryDraft, memoryContentDraft.trim())
                        }
                    }
                    showAddMemoryDialog = false
                }) { Text("Approve & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("New Assistant Task / Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("reminder", "task", "note").forEach { cat ->
                            FilterChip(
                                selected = taskCategoryDraft == cat,
                                onClick = { taskCategoryDraft = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = taskTitleDraft,
                        onValueChange = { taskTitleDraft = it },
                        label = { Text("Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = taskDueDraft,
                        onValueChange = { taskDueDraft = it },
                        label = { Text("Time / Due (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (taskTitleDraft.isNotBlank()) {
                        onAddTask(taskTitleDraft.trim(), "", taskCategoryDraft, taskDueDraft.trim())
                    }
                    showAddTaskDialog = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") }
            }
        )
    }
}
