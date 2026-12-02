package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AssistantLanguage
import com.example.data.model.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalUltronAccents
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserProfile,
    userEmail: String,
    activeVoiceLabel: String,
    memoryCount: Int,
    onUpdateVoiceGender: (String) -> Unit,
    onUpdateSpeechSpeed: (Double) -> Unit,
    onUpdateAutoTalkBack: (Boolean) -> Unit,
    onPreviewVoice: () -> Unit,
    onUpdateTheme: (String) -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onUpdateMemoryEnabled: (Boolean) -> Unit,
    onOpenMemoryVault: () -> Unit,
    onClearHistory: () -> Unit,
    onClearMemories: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalUltronAccents.current
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearMemoriesDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Settings & Privacy",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Account & Profile Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    StatusPill(
                        label = "GOOGLE AUTH • FIRESTORE SYNCED",
                        accent = SuccessMint,
                        icon = Icons.Rounded.Shield
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorCoral),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("settings_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        }

        // Voice Selection & Speech Speed
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = UltronCyan)
                Column {
                    Text("Voice & Talk-Back", style = MaterialTheme.typography.titleMedium)
                    Text(activeVoiceLabel, style = MaterialTheme.typography.labelSmall, color = UltronCyan)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("female" to "Female", "male" to "Male", "default" to "Default").forEach { (key, lbl) ->
                    FilterChip(
                        selected = profile.voiceGender == key,
                        onClick = { onUpdateVoiceGender(key) },
                        label = { Text(lbl) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.orbPrimary.copy(alpha = 0.3f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Speech Speed", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(String.format("%.2fx", profile.speechSpeed), style = MaterialTheme.typography.labelMedium, color = UltronCyan)
            }
            Slider(
                value = profile.speechSpeed.toFloat().coerceIn(0.5f, 2.0f),
                onValueChange = { onUpdateSpeechSpeed(it.toDouble()) },
                valueRange = 0.6f..1.8f,
                colors = SliderDefaults.colors(thumbColor = UltronCyan, activeTrackColor = accents.orbPrimary)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hands-Free Auto Talk-Back", style = MaterialTheme.typography.titleSmall)
                    Text("Automatically speak answers in Voice mode", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Switch(
                    checked = profile.autoTalkBack,
                    onCheckedChange = onUpdateAutoTalkBack,
                    colors = SwitchDefaults.colors(checkedTrackColor = accents.orbPrimary)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onPreviewVoice,
                border = BorderStroke(1.dp, UltronCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_test_voice_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = UltronCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Preview ULTRON Voice", color = UltronCyan)
            }
        }

        // Theme Selection
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = UltronCyan)
                Text("Theme Accent", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("obsidian" to "Obsidian", "nebula" to "Nebula", "midnight" to "Midnight").forEach { (key, lbl) ->
                    FilterChip(
                        selected = profile.themeMode == key,
                        onClick = { onUpdateTheme(key) },
                        label = { Text(lbl) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.orbPrimary.copy(alpha = 0.3f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Language Selection
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = UltronCyan)
                Text("Assistant Language", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistantLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = profile.languageCode == lang.code,
                        onClick = { onUpdateLanguage(lang.code) },
                        label = { Text(lang.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.orbCyan.copy(alpha = 0.25f),
                            selectedLabelColor = UltronCyan
                        )
                    )
                }
            }
        }

        // Memory Controls
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = UltronCyan)
                    Column {
                        Text("Opt-In Memory ($memoryCount saved)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.memory_privacy_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Switch(
                    checked = profile.memoryEnabled,
                    onCheckedChange = onUpdateMemoryEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = accents.orbPrimary),
                    modifier = Modifier.testTag("settings_memory_toggle")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenMemoryVault,
                    border = BorderStroke(1.dp, UltronCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("View & Edit", color = UltronCyan)
                }
                OutlinedButton(
                    onClick = { showClearMemoriesDialog = true },
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Erase All", color = ErrorCoral)
                }
            }
        }

        // Privacy Controls & Clear History
        GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = ErrorCoral) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = ErrorCoral)
                Text("Privacy & Data Deletion", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your conversations, tasks, and opt-in memories are isolated to your Google account via Firestore zero-trust rules. Microphone access is strictly user-initiated.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showClearHistoryDialog = true },
                border = BorderStroke(1.dp, ErrorCoral),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorCoral),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_clear_history_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Clear All Conversation History")
            }
        }

        // Service & API Transparency + About ULTRON
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = UltronCyan)
                Text("About ULTRON & API Tiers", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.about_ultron_description),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            StatusPill(
                label = "FREE TIER: Chat, Voice, Code, Firestore Sync",
                accent = SuccessMint,
                icon = Icons.Rounded.AutoAwesome
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatusPill(
                label = "BLAZE / QUOTA: Image Gen (Nano Banana 2.1) & Grounded Search",
                accent = WarningAmber,
                icon = Icons.Rounded.Info
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Version 1.0 • Native Kotlin & Jetpack Compose • Zero Client-Side API Keys",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear All Conversations?") },
            text = { Text("This permanently deletes all synced chat, voice, search, and code conversations from Cloud Firestore.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearHistoryDialog = false
                    onClearHistory()
                }) { Text("Delete All", color = ErrorCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearMemoriesDialog) {
        AlertDialog(
            onDismissRequest = { showClearMemoriesDialog = false },
            title = { Text("Delete All Saved Memories?") },
            text = { Text("This permanently erases all opt-in personal memories stored for your account.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearMemoriesDialog = false
                    onClearMemories()
                }) { Text("Erase Memories", color = ErrorCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showClearMemoriesDialog = false }) { Text("Cancel") }
            }
        )
    }
}
