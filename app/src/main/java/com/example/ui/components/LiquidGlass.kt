package com.example.ui.components

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RelationshipType
import com.example.ui.theme.LocalLiquidGlassPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun parseHexColor(hex: String, fallback: Color = Color(0xFF4CC9F0)): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun formatDaysUntilArabic(context: Context, days: Int): String {
    return when (days) {
        0 -> context.getString(R.string.home_days_left_today)
        1 -> context.getString(R.string.home_days_left_tomorrow)
        2 -> context.getString(R.string.home_days_left_two)
        in 3..10 -> context.getString(R.string.home_days_left_plural, days)
        else -> context.getString(R.string.home_days_left_many, days)
    }
}

fun relationshipLabel(context: Context, relationship: RelationshipType): String {
    return when (relationship) {
        RelationshipType.FAMILY -> context.getString(R.string.rel_family)
        RelationshipType.FRIEND -> context.getString(R.string.rel_friend)
        RelationshipType.WORK -> context.getString(R.string.rel_work)
        RelationshipType.OTHER -> context.getString(R.string.rel_other)
    }
}

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_backdrop")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_drift"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.backdropBase,
                        palette.backdropMid,
                        palette.backdropBase
                    )
                )
            )

            val w = size.width
            val h = size.height

            // Top-right luminous sapphire/teal orb
            val orb1Center = Offset(
                x = w * (0.82f + 0.08f * cos(driftPhase)),
                y = h * (0.14f + 0.05f * sin(driftPhase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.orbPrimary.copy(alpha = 0.42f),
                        palette.orbPrimary.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = w * 0.72f * pulse
                ),
                center = orb1Center,
                radius = w * 0.72f * pulse
            )

            // Mid-left electric aqua refraction orb
            val orb2Center = Offset(
                x = w * (0.15f + 0.07f * sin(driftPhase * 0.8f)),
                y = h * (0.48f + 0.06f * cos(driftPhase * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.orbSecondary.copy(alpha = 0.34f),
                        palette.orbSecondary.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = w * 0.65f
                ),
                center = orb2Center,
                radius = w * 0.65f
            )

            // Bottom prismatic lavender/coral glow
            val orb3Center = Offset(
                x = w * (0.70f - 0.10f * sin(driftPhase * 0.6f)),
                y = h * (0.88f + 0.04f * cos(driftPhase * 0.6f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.orbTertiary.copy(alpha = 0.32f),
                        palette.orbTertiary.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = w * 0.75f * (2f - pulse * 0.9f)
                ),
                center = orb3Center,
                radius = w * 0.75f * (2f - pulse * 0.9f)
            )
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    accentTint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_press_scale"
    )

    val fillBrush = remember(palette, accentTint) {
        if (accentTint != null) {
            Brush.linearGradient(
                colors = listOf(
                    accentTint.copy(alpha = 0.24f),
                    palette.glassFillTop,
                    palette.glassFillBottom
                ),
                start = Offset.Zero,
                end = Offset(900f, 900f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    palette.glassFillTop,
                    palette.glassFillBottom.copy(alpha = 0.18f),
                    palette.glassFillBottom
                ),
                start = Offset.Zero,
                end = Offset(900f, 900f)
            )
        }
    }

    val borderBrush = remember(palette, accentTint) {
        Brush.linearGradient(
            colors = listOf(
                palette.glassHighlightBorder,
                (accentTint ?: palette.glassMidBorder).copy(alpha = 0.48f),
                palette.glassLowBorder
            ),
            start = Offset.Zero,
            end = Offset(700f, 700f)
        )
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = Color.White.copy(alpha = 0.28f)),
            role = Role.Button,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = (accentTint ?: palette.orbPrimary).copy(alpha = 0.28f),
                spotColor = (accentTint ?: palette.orbSecondary).copy(alpha = 0.25f)
            )
            .clip(shape)
            .background(palette.backdropMid.copy(alpha = 0.42f))
            .background(fillBrush)
            .drawWithContent {
                drawContent()
                // Specular top curved bevel reflection
                val radiusPx = cornerRadius.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.innerSheen,
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f
                    ),
                    topLeft = Offset(1f, 1f),
                    size = Size(size.width - 2f, size.height * 0.42f),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            }
            .border(BorderStroke(1.2.dp, borderBrush), shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidGlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true
) {
    val palette = LocalLiquidGlassPalette.current
    val baseAccent = accentColor ?: palette.accentPrimary
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btn_scale"
    )
    val shape = RoundedCornerShape(999.dp)

    val bgBrush = Brush.linearGradient(
        colors = listOf(
            baseAccent.copy(alpha = if (enabled) 0.92f else 0.42f),
            palette.orbPrimary.copy(alpha = if (enabled) 0.88f else 0.35f)
        )
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.85f),
            baseAccent.copy(alpha = 0.55f),
            Color.White.copy(alpha = 0.25f)
        )
    )

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 52.dp)
            .shadow(
                elevation = if (enabled) 16.dp else 2.dp,
                shape = shape,
                ambientColor = baseAccent.copy(alpha = 0.45f),
                spotColor = baseAccent.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(bgBrush)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.32f),
                            Color.Transparent
                        ),
                        endY = size.height * 0.55f
                    )
                )
            }
            .border(BorderStroke(1.2.dp, rimBrush), shape)
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        }
    }
}

@Composable
fun LiquidGlassSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    tint: Color? = null
) {
    val palette = LocalLiquidGlassPalette.current
    val contentTint = tint ?: palette.textPrimary
    val shape = RoundedCornerShape(999.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "sec_btn_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.48f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    )
                ),
                shape
            )
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = contentTint,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (enabled) contentTint else contentTint.copy(alpha = 0.45f)
                )
            )
        }
    }
}

@Composable
fun LiquidGlassPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(999.dp)
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.accentPrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.09f),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accentPrimary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
        label = "pill_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else palette.textSecondary,
        label = "pill_text"
    )

    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                color = textColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

@Composable
fun GlassAvatarMonogram(
    name: String,
    accentHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp
) {
    val accent = remember(accentHex) { parseHexColor(accentHex) }
    val initial = remember(name) {
        name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "؟"
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(8.dp, CircleShape, ambientColor = accent.copy(alpha = 0.4f))
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.52f),
                        accent.copy(alpha = 0.20f)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.78f),
                            accent.copy(alpha = 0.35f)
                        )
                    )
                ),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleLarge.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

data class GlassNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val showBadgeDot: Boolean = false
)

@Composable
fun LiquidGlassFloatingDock(
    destinations: List<GlassNavDestination>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 22.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = palette.orbSecondary.copy(alpha = 0.28f)
                )
                .clip(shape)
                .background(palette.dockFill)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.04f)
                        )
                    )
                )
                .border(
                    BorderStroke(
                        1.2.dp,
                        Brush.linearGradient(
                            colors = listOf(
                                palette.glassHighlightBorder,
                                palette.glassMidBorder,
                                palette.glassLowBorder
                            )
                        )
                    ),
                    shape
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val isSelected = dest.route == selectedRoute
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) palette.dockIndicator else Color.Transparent,
                    label = "dock_pill_bg"
                )
                val pillBorder by animateColorAsState(
                    targetValue = if (isSelected) palette.accentPrimary.copy(alpha = 0.55f) else Color.Transparent,
                    label = "dock_pill_border"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) Color.White else palette.textMuted,
                    label = "dock_tint"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillBg)
                        .border(BorderStroke(1.dp, pillBorder), RoundedCornerShape(24.dp))
                        .clickable(
                            role = Role.Tab,
                            onClick = { onSelect(dest.route) }
                        )
                        .testTag(dest.testTag)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                            if (dest.showBadgeDot) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(palette.warning)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = iconTint,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
