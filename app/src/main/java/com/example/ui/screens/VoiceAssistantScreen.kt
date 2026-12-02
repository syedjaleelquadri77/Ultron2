package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.VoiceEngineState
import com.example.data.model.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.OrbState
import com.example.ui.components.StatusPill
import com.example.ui.components.UltronOrb
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalUltronAccents
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.UltronViolet
import com.example.ui.viewmodel.VoiceSessionUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAssistantScreen(
    profile: UserProfile,
    voiceState: VoiceEngineState,
    sessionState: VoiceSessionUiState,
    hasMicPermission: Boolean,
    onRequestMicAndListen: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSubmitTypedVoiceCommand: (String) -> Unit,
    onSpeakAgain: (String) -> Unit,
    onUpdateVoiceGender: (String) -> Unit,
    onUpdateSpeechSpeed: (Double) -> Unit,
    onUpdateAutoTalkBack: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accents = LocalUltronAccents.current
    var manualCommand by remember { mutableStateOf("") }

    val orbState = when {
        voiceState.listening -> OrbState.LISTENING
        sessionState.processing -> OrbState.THINKING
        voiceState.speaking -> OrbState.SPEAKING
        else -> OrbState.IDLE
    }

    val statusText = when {
        voiceState.listening -> stringResource(R.string.voice_listening)
        sessionState.processing -> stringResource(R.string.voice_thinking)
        voiceState.speaking -> stringResource(R.string.voice_speaking)
        else -> stringResource(R.string.voice_tap_to_speak)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Voice Personal Assistant",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = voiceState.activeVoiceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronCyan
                )
            }
            StatusPill(
                label = if (profile.autoTalkBack) "TALK-BACK ON" else "TALK-BACK OFF",
                accent = if (profile.autoTalkBack) SuccessMint else TextMuted,
                icon = if (profile.autoTalkBack) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff
            )
        }

        // Central Interactive Voice Orb Stage
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusPill(
                    label = statusText.uppercase(),
                    accent = when (orbState) {
                        OrbState.LISTENING -> UltronCyan
                        OrbState.SPEAKING -> UltronViolet
                        OrbState.THINKING -> accents.orbSecondary
                        OrbState.IDLE -> TextSecondary
                    },
                    icon = Icons.Rounded.GraphicEq
                )

                UltronOrb(
                    orbState = orbState,
                    audioLevel = voiceState.audioLevel,
                    size = 196.dp,
                    onClick = {
                        when {
                            voiceState.listening -> onStopListening()
                            voiceState.speaking -> onStopSpeaking()
                            else -> onRequestMicAndListen()
                        }
                    },
                    modifier = Modifier.testTag("voice_assistant_orb")
                )

                if (voiceState.listening && voiceState.partialTranscript.isNotBlank()) {
                    Text(
                        text = "\"${voiceState.partialTranscript}\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = UltronCyan,
                        textAlign = TextAlign.Center
                    )
                }

                // Primary Mic + Stop Speaking Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonGradientButton(
                        text = if (voiceState.listening) "Stop Mic" else "Tap to Speak",
                        icon = if (voiceState.listening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        onClick = {
                            if (voiceState.listening) onStopListening()
                            else onRequestMicAndListen()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_mic_toggle_button")
                    )

                    if (voiceState.speaking) {
                        Button(
                            onClick = onStopSpeaking,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorCoral),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("voice_stop_speaking_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop speaking",
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.voice_stop_speaking),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Text(
                    text = if (!hasMicPermission) {
                        "Tap the orb to grant microphone permission. ${stringResource(R.string.voice_mic_consent_note)}"
                    } else {
                        stringResource(R.string.voice_mic_consent_note)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Error banner (SpeechRecognizer, TTS, or Gemini)
        val combinedError = voiceState.errorMessage ?: sessionState.errorMessage
        if (!combinedError.isNullOrBlank()) {
            Surface(
                color = ErrorCoral.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = combinedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorCoral,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Latest Spoken Exchange & Executed Action Card
        if (sessionState.lastUserTranscript.isNotBlank() || sessionState.lastAssistantReply.isNotBlank()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderAccent = UltronCyan
            ) {
                if (sessionState.lastUserTranscript.isNotBlank()) {
                    Text(
                        text = "YOU SAID",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = sessionState.lastUserTranscript,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (sessionState.lastActionSummary.isNotBlank()) {
                    StatusPill(
                        label = sessionState.lastActionSummary,
                        accent = SuccessMint,
                        icon = Icons.Rounded.Bolt
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (sessionState.lastAssistantReply.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ULTRON RESPONSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronCyan
                        )
                        IconButton(
                            onClick = {
                                if (voiceState.speaking) onStopSpeaking()
                                else onSpeakAgain(sessionState.lastAssistantReply)
                            }
                        ) {
                            Icon(
                                imageVector = if (voiceState.speaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (voiceState.speaking) "Stop playback" else "Replay response",
                                tint = UltronCyan
                            )
                        }
                    }
                    Text(
                        text = sessionState.lastAssistantReply,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val pendingAction = sessionState.pendingDeviceAction
                if (pendingAction != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { pendingAction.onExecute(context) },
                        border = BorderStroke(1.dp, UltronCyan),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = UltronCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${pendingAction.label}: ${pendingAction.description}",
                            color = UltronCyan
                        )
                    }
                }
            }
        }

        // Quick Hands-Free Personal Assistant Command Chips (also runnable via tap/test!)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "PERSONAL ASSISTANT COMMANDS",
                style = MaterialTheme.typography.labelMedium,
                color = UltronCyan
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Say or tap a command—ULTRON executes tasks, alarms, timers, calendar, maps, search, and talk-back.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            val sampleCommands = listOf(
                "Remind me to review project notes at 6 PM",
                "Set a 5 minute timer for focus session",
                "Set an alarm for 7:00 AM tomorrow",
                "Search the latest AI breakthroughs today",
                "Add a task to buy coffee beans",
                "Give me a quick morning briefing of my tasks"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sampleCommands.forEach { cmd ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF141B34),
                        border = BorderStroke(1.dp, accents.glassBorder),
                        modifier = Modifier.clickable { onSubmitTypedVoiceCommand(cmd) }
                    ) {
                        Text(
                            text = cmd,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualCommand,
                    onValueChange = { manualCommand = it },
                    placeholder = { Text("Or type a command for talk-back…", color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = accents.glassBorder,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_command_text_input")
                )
                IconButton(
                    onClick = {
                        if (manualCommand.isNotBlank()) {
                            val text = manualCommand.trim()
                            manualCommand = ""
                            onSubmitTypedVoiceCommand(text)
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Run voice command",
                        tint = UltronCyan
                    )
                }
            }
        }

        // Inline Voice Settings (Male / Female / Speed / Auto Talk-Back)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = UltronCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "VOICE CALIBRATION",
                    style = MaterialTheme.typography.labelMedium,
                    color = UltronCyan
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("female" to "Female", "male" to "Male", "default" to "System").forEach { (key, label) ->
                    FilterChip(
                        selected = profile.voiceGender == key,
                        onClick = { onUpdateVoiceGender(key) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.orbPrimary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Speech Speed", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(
                    text = String.format("%.2fx", profile.speechSpeed),
                    style = MaterialTheme.typography.labelMedium,
                    color = UltronCyan
                )
            }
            Slider(
                value = profile.speechSpeed.toFloat().coerceIn(0.5f, 2.0f),
                onValueChange = { onUpdateSpeechSpeed(it.toDouble()) },
                valueRange = 0.6f..1.8f,
                colors = SliderDefaults.colors(
                    thumbColor = UltronCyan,
                    activeTrackColor = accents.orbPrimary
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Automatic Talk-Back", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "ULTRON speaks every assistant response aloud.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = profile.autoTalkBack,
                    onCheckedChange = onUpdateAutoTalkBack,
                    colors = SwitchDefaults.colors(checkedTrackColor = accents.orbPrimary)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
