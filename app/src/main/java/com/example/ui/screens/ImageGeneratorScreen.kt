package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ImageStorageHelper
import com.example.data.model.GeneratedImageItem
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalUltronAccents
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.ImageGenUiState
import java.io.File

@Composable
fun ImageGeneratorScreen(
    imageGenState: ImageGenUiState,
    gallery: List<GeneratedImageItem>,
    onGenerateImage: (prompt: String, aspectRatio: String) -> Unit,
    onSaveBitmap: (Bitmap) -> Unit,
    onShareBitmap: (Bitmap, String) -> Unit,
    onDeleteGalleryItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalUltronAccents.current
    var prompt by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf("1:1") }
    var selectedGalleryItem by remember { mutableStateOf<GeneratedImageItem?>(null) }
    var selectedGalleryBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(selectedGalleryItem?.filePath) {
        val path = selectedGalleryItem?.filePath
        selectedGalleryBitmap = if (path != null) ImageStorageHelper.loadBitmapFromPath(path) else null
    }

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
                    text = "Image Generation",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Gemini Nano Banana 2.1 • Firebase AI Logic",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronCyan
                )
            }
            StatusPill(
                label = "BLAZE API",
                accent = WarningAmber,
                icon = Icons.Rounded.Info
            )
        }

        // Transparent billing & quota notice
        Surface(
            color = WarningAmber.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.image_gen_billing_notice),
                style = MaterialTheme.typography.bodySmall,
                color = WarningAmber,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Prompt Input & Aspect Ratio Selector
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.image_gen_placeholder),
                        color = TextMuted
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = UltronCyan,
                    unfocusedBorderColor = accents.glassBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("image_prompt_input")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "ASPECT RATIO",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("1:1", "16:9", "9:16", "4:3").forEach { ratio ->
                    FilterChip(
                        selected = aspectRatio == ratio,
                        onClick = { aspectRatio = ratio },
                        label = { Text(ratio) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.orbPrimary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            NeonGradientButton(
                text = if (imageGenState is ImageGenUiState.Loading) "Synthesizing…" else "Generate Image",
                icon = Icons.Rounded.AutoAwesome,
                enabled = prompt.isNotBlank() && imageGenState !is ImageGenUiState.Loading,
                onClick = {
                    selectedGalleryItem = null
                    onGenerateImage(prompt, aspectRatio)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_image_button")
            )
        }

        // Active Generation Preview / Loading / Error State
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderAccent = if (imageGenState is ImageGenUiState.Error) ErrorCoral else UltronCyan
        ) {
            when {
                selectedGalleryItem != null && selectedGalleryBitmap != null -> {
                    ImagePreviewBlock(
                        bitmap = selectedGalleryBitmap!!,
                        promptText = selectedGalleryItem!!.prompt,
                        onSave = { onSaveBitmap(selectedGalleryBitmap!!) },
                        onShare = { onShareBitmap(selectedGalleryBitmap!!, selectedGalleryItem!!.prompt) }
                    )
                }

                imageGenState is ImageGenUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = UltronCyan)
                        Text(
                            text = "Synthesizing artwork with Gemini Nano Banana 2.1…",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "High-resolution synthesis typically takes 20–60 seconds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                imageGenState is ImageGenUiState.Success -> {
                    ImagePreviewBlock(
                        bitmap = imageGenState.bitmap,
                        promptText = imageGenState.prompt,
                        onSave = { onSaveBitmap(imageGenState.bitmap) },
                        onShare = { onShareBitmap(imageGenState.bitmap, imageGenState.prompt) }
                    )
                }

                imageGenState is ImageGenUiState.Error -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Image error",
                            tint = ErrorCoral,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Image Generation Unavailable",
                                style = MaterialTheme.typography.titleSmall,
                                color = ErrorCoral,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = imageGenState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = UltronCyan.copy(alpha = 0.7f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Ready to visualize your ideas",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Enter a detailed prompt above to generate artwork.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Saved Local Gallery
        if (gallery.isNotEmpty()) {
            Text(
                text = "GENERATED GALLERY (${gallery.size})",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(gallery, key = { it.id }) { item ->
                    GlassCard(
                        modifier = Modifier
                            .width(152.dp)
                            .clickable { selectedGalleryItem = item },
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0A0D18))
                        ) {
                            AsyncImage(
                                model = File(item.filePath),
                                contentDescription = item.prompt,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = {
                                    if (selectedGalleryItem?.id == item.id) {
                                        selectedGalleryItem = null
                                    }
                                    onDeleteGalleryItem(item.id)
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(32.dp)
                                    .background(Color(0x9905060C), RoundedCornerShape(999.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete generated image",
                                    tint = ErrorCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ImagePreviewBlock(
    bitmap: Bitmap,
    promptText: String,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = promptText,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
        )
        Text(
            text = promptText,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onSave,
                border = BorderStroke(1.dp, UltronCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_generated_image_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = UltronCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save", color = UltronCyan)
            }
            OutlinedButton(
                onClick = onShare,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_generated_image_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
