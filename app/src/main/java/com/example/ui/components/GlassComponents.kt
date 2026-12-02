package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalUltronAccents

@Composable
fun UltronAmbientBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val accents = LocalUltronAccents.current
    val bg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accents.orbPrimary.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.12f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.15f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accents.orbSecondary.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.42f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.88f, size.height * 0.42f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accents.orbCyan.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.92f),
                        radius = size.width * 0.7f
                    ),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.5f, size.height * 0.92f)
                )
            }
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderAccent: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accents = LocalUltronAccents.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            (borderAccent ?: accents.orbPrimary).copy(alpha = 0.55f),
            accents.orbSecondary.copy(alpha = 0.28f),
            accents.orbCyan.copy(alpha = 0.42f)
        )
    )

    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(clickMod)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        accents.glassSurface.copy(alpha = 0.84f),
                        accents.glassSurface.copy(alpha = 0.62f)
                    )
                ),
                shape = shape
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

enum class OrbState {
    IDLE, LISTENING, THINKING, SPEAKING
}

@Composable
fun UltronOrb(
    orbState: OrbState,
    audioLevel: Float = 0f,
    size: Dp = 156.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accents = LocalUltronAccents.current
    val infinite = rememberInfiniteTransition(label = "ultron_orb")

    val rotationOuter by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.THINKING -> 2200
                    OrbState.LISTENING -> 4200
                    OrbState.SPEAKING -> 3400
                    OrbState.IDLE -> 9000
                },
                easing = LinearEasing
            )
        ),
        label = "outer_rot"
    )

    val rotationInner by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (orbState == OrbState.THINKING) 1800 else 6500,
                easing = LinearEasing
            )
        ),
        label = "inner_rot"
    )

    val breathe by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.SPEAKING -> 550
                    OrbState.LISTENING -> 700
                    OrbState.THINKING -> 900
                    OrbState.IDLE -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val pulseBoost = when (orbState) {
        OrbState.LISTENING -> 1f + (audioLevel.coerceIn(0f, 1f) * 0.22f)
        OrbState.SPEAKING -> breathe
        OrbState.THINKING -> 1.03f
        OrbState.IDLE -> breathe
    }

    val ringPrimary = when (orbState) {
        OrbState.LISTENING -> accents.orbCyan
        OrbState.SPEAKING -> accents.orbPrimary
        OrbState.THINKING -> accents.orbSecondary
        OrbState.IDLE -> accents.orbPrimary
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = "Activate ULTRON Voice Orb",
                        onClick = onClick
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxRadius = (this.size.minDimension / 2f)

            // Outer Ambient Halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringPrimary.copy(alpha = 0.36f),
                        accents.orbSecondary.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * pulseBoost.coerceAtMost(1.0f)
                ),
                radius = maxRadius,
                center = center
            )

            // Reactive outer arc ring
            rotate(degrees = rotationOuter, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            ringPrimary,
                            accents.orbCyan,
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxRadius * 0.88f, center.y - maxRadius * 0.88f),
                    size = androidx.compose.ui.geometry.Size(maxRadius * 1.76f, maxRadius * 1.76f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating inner orbital ring
            rotate(degrees = rotationInner, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            accents.orbSecondary,
                            accents.orbPrimary,
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = 60f,
                    sweepAngle = 190f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxRadius * 0.76f, center.y - maxRadius * 0.76f),
                    size = androidx.compose.ui.geometry.Size(maxRadius * 1.52f, maxRadius * 1.52f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Core Holographic Artwork Sphere
        Box(
            modifier = Modifier
                .size(size * 0.64f * (0.96f + (pulseBoost - 1f) * 0.25f))
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(accents.orbCyan.copy(alpha = 0.8f), accents.orbPrimary.copy(alpha = 0.8f))
                    ),
                    shape = CircleShape
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ultron_core_1796165375234),
                contentDescription = "ULTRON AI Neural Orb",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun NeonGradientButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalUltronAccents.current
    val shape = RoundedCornerShape(16.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(50.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = if (enabled) {
                            listOf(accents.orbPrimary, accents.orbSecondary, accents.orbCyan)
                        } else {
                            listOf(Color(0xFF282E42), Color(0xFF1F2538))
                        }
                    ),
                    shape = shape
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    accent: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
    }
}
