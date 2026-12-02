package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AssistantDeviceActions
import com.example.ui.components.GlassCard
import com.example.ui.components.MarkdownMessageContent
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalUltronAccents
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.WebSearchUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebSearchScreen(
    webSearchState: WebSearchUiState,
    onRunSearch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accents = LocalUltronAccents.current
    var query by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Grounded Web Search",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Google Search Grounding via Firebase AI Logic",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronCyan
                )
            }
            StatusPill(
                label = "LIVE WEB",
                accent = UltronCyan,
                icon = Icons.Rounded.Public
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        color = TextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = UltronCyan,
                    unfocusedBorderColor = accents.glassBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web_search_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            NeonGradientButton(
                text = if (webSearchState is WebSearchUiState.Loading) "Searching Web…" else "Search with Sources",
                icon = Icons.Rounded.Search,
                enabled = query.isNotBlank() && webSearchState !is WebSearchUiState.Loading,
                onClick = { onRunSearch(query) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web_search_submit_button")
            )
        }

        when (webSearchState) {
            is WebSearchUiState.Idle -> {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Try searching live topics",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val suggestions = listOf(
                        "Latest Android Jetpack Compose releases",
                        "Current NASA space missions",
                        "Top AI research developments this week"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { sample ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accents.orbCyan.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, accents.orbCyan.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable {
                                    query = sample
                                    onRunSearch(sample)
                                }
                            ) {
                                Text(
                                    text = sample,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UltronCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            is WebSearchUiState.Loading -> {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = UltronCyan)
                        Text(
                            text = "Querying live web sources and verifying citations…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            is WebSearchUiState.Error -> {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderAccent = ErrorCoral
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Search unavailable",
                            tint = ErrorCoral,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Live Web Search Unavailable",
                                style = MaterialTheme.typography.titleSmall,
                                color = ErrorCoral,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = webSearchState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            is WebSearchUiState.Success -> {
                val res = webSearchState.result

                // SECTION 1: Strictly Verified Web Search Sources
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderAccent = if (res.groundingVerified) SuccessMint else WarningAmber
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = if (res.groundingVerified) "VERIFIED SEARCH SOURCES (${res.verifiedSources.size})" else "NO EXTERNAL SOURCES RETURNED",
                            accent = if (res.groundingVerified) SuccessMint else WarningAmber,
                            icon = Icons.Rounded.Verified
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (res.verifiedSources.isEmpty()) {
                        Text(
                            text = "Live Google Search grounding did not return external web citations for this query. The explanation below is AI-generated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            res.verifiedSources.forEach { src ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SuccessMint.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, SuccessMint.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { AssistantDeviceActions.openUrl(context, src.url) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = src.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = src.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SuccessMint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open web source",
                                            tint = SuccessMint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (res.searchQueries.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "SEARCH QUERIES: ${res.searchQueries.joinToString(" • ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                // SECTION 2: Clearly Labeled AI-Synthesized Explanation
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderAccent = accents.orbPrimary
                ) {
                    StatusPill(
                        label = "AI-SYNTHESIZED EXPLANATION",
                        accent = accents.orbPrimary,
                        icon = Icons.Rounded.AutoAwesome
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MarkdownMessageContent(
                        text = res.explanation,
                        textColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
