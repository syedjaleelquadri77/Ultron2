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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AssistantDeviceActions
import com.example.data.model.CodeActionMode
import com.example.data.model.CodeLanguage
import com.example.ui.components.GlassCard
import com.example.ui.components.MarkdownMessageContent
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalUltronAccents
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltronCyan
import com.example.ui.viewmodel.CodeAssistUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodeAssistantScreen(
    codeState: CodeAssistUiState,
    onRunCodeAssistant: (CodeLanguage, CodeActionMode, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accents = LocalUltronAccents.current
    var selectedLanguage by remember { mutableStateOf(CodeLanguage.KOTLIN) }
    var selectedMode by remember { mutableStateOf(CodeActionMode.GENERATE) }
    var prompt by remember { mutableStateOf("") }
    var existingCode by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Code Assistant",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Python • Java • Kotlin • JS • HTML • CSS",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronCyan
                )
            }
            StatusPill(
                label = "STATIC SAFE",
                accent = SuccessMint,
                icon = Icons.Rounded.Security
            )
        }

        // Security Guarantee Banner
        Surface(
            color = SuccessMint.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, SuccessMint.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.code_safety_notice),
                style = MaterialTheme.typography.bodySmall,
                color = SuccessMint,
                modifier = Modifier.padding(10.dp)
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("LANGUAGE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CodeLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { selectedLanguage = lang },
                        label = { Text(lang.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.orbPrimary.copy(alpha = 0.3f),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("MODE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CodeActionMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(mode.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.orbCyan.copy(alpha = 0.25f),
                            selectedLabelColor = UltronCyan
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.code_placeholder),
                        color = TextMuted
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = UltronCyan,
                    unfocusedBorderColor = accents.glassBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("code_prompt_input")
            )

            if (selectedMode != CodeActionMode.GENERATE) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = existingCode,
                    onValueChange = { existingCode = it },
                    placeholder = { Text("Paste ${selectedLanguage.label} code here…", color = TextMuted) },
                    minLines = 4,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = accents.glassBorder,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_source_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            NeonGradientButton(
                text = when (selectedMode) {
                    CodeActionMode.GENERATE -> "Generate ${selectedLanguage.label} Code"
                    CodeActionMode.EXPLAIN -> "Explain Line by Line"
                    CodeActionMode.DEBUG -> "Debug & Suggest Fixes"
                },
                icon = if (selectedMode == CodeActionMode.DEBUG) Icons.Rounded.BugReport else Icons.Rounded.Code,
                enabled = (prompt.isNotBlank() || existingCode.isNotBlank()) &&
                    codeState !is CodeAssistUiState.Loading &&
                    codeState !is CodeAssistUiState.Streaming,
                onClick = { onRunCodeAssistant(selectedLanguage, selectedMode, prompt, existingCode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("code_run_button")
            )
        }

        // Output Area
        when (codeState) {
            is CodeAssistUiState.Idle -> Unit
            is CodeAssistUiState.Loading -> {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = UltronCyan)
                        Text(
                            text = "Analyzing ${selectedLanguage.label} architecture…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
            is CodeAssistUiState.Streaming -> {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = UltronCyan) {
                    Text(
                        text = "STREAMING ${selectedLanguage.label.uppercase()} OUTPUT…",
                        style = MaterialTheme.typography.labelSmall,
                        color = UltronCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MarkdownMessageContent(text = codeState.text)
                }
            }
            is CodeAssistUiState.Success -> {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = UltronCyan) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedLanguage.label.uppercase()} RESULT",
                            style = MaterialTheme.typography.labelMedium,
                            color = UltronCyan
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    AssistantDeviceActions.copyToClipboard(
                                        context,
                                        "ULTRON Code Output",
                                        codeState.text
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy entire output",
                                    tint = UltronCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    AssistantDeviceActions.shareText(
                                        context,
                                        "ULTRON ${selectedLanguage.label} Code",
                                        codeState.text
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share code output",
                                    tint = UltronCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MarkdownMessageContent(text = codeState.text)
                }
            }
            is CodeAssistUiState.Error -> {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = ErrorCoral) {
                    Text(
                        text = codeState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorCoral
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
