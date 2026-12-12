package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BirthdayDateUtils
import com.example.ui.CloudSummaryState
import com.example.ui.MiladiUiState
import com.example.ui.SyncOperationStatus
import com.example.ui.components.GlassAvatarMonogram
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.LiquidGlassSecondaryButton
import com.example.ui.theme.GlassThemeMode
import com.example.ui.theme.LocalLiquidGlassPalette
import com.google.firebase.auth.FirebaseUser

@Composable
fun BackupScreen(
    user: FirebaseUser,
    uiState: MiladiUiState,
    bottomPadding: PaddingValues,
    onBackupNow: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onSelectGlassTheme: (GlassThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val summary = uiState.cloudSummary
    val isBackingUp = uiState.syncStatus == SyncOperationStatus.BACKING_UP
    val isRestoring = uiState.syncStatus == SyncOperationStatus.RESTORING
    val isBusy = uiState.syncStatus != SyncOperationStatus.IDLE

    val infiniteTransition = rememberInfiniteTransition(label = "cloud_orb")
    val orbPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBusy) 800 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud_orb_scale"
    )

    val statusAccent = when {
        isBusy -> palette.accentPrimary
        uiState.cloudSummaryState is CloudSummaryState.Error -> MaterialTheme.colorScheme.error
        summary == null -> palette.accentPrimary
        uiState.hasPendingLocalChanges -> palette.warning
        else -> palette.success
    }

    val statusText = when {
        isBackingUp -> stringResource(R.string.backup_action_running)
        isRestoring -> stringResource(R.string.backup_action_restoring)
        uiState.cloudSummaryState is CloudSummaryState.Error ->
            uiState.cloudSummaryState.message
        summary == null -> stringResource(R.string.backup_status_empty_cloud)
        uiState.hasPendingLocalChanges -> stringResource(R.string.backup_status_pending)
        else -> stringResource(R.string.backup_status_synced)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 14.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 92.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.backup_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            )

            // Connected Google Account Liquid Glass Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                accentTint = palette.success,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val photoUrl = user.photoUrl
                    if (photoUrl != null) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = stringResource(R.string.profile_photo_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(
                                    BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                                    CircleShape
                                )
                        )
                    } else {
                        GlassAvatarMonogram(
                            name = user.displayName ?: user.email ?: "G",
                            accentHex = "#38E5A8",
                            size = 54.dp
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.displayName?.takeIf { it.isNotBlank() }
                                ?: user.email.orEmpty(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!user.email.isNullOrBlank()) {
                            Text(
                                text = user.email!!,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = palette.textSecondary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.success,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.backup_connected_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = palette.success,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.backup_sign_out),
                            tint = palette.textPrimary
                        )
                    }
                }
            }

            // Centerpiece Cloud Backup Hub
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 30.dp,
                accentTint = statusAccent,
                contentPadding = PaddingValues(22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Animated Crystal Cloud Orb
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .scale(orbPulse)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        statusAccent.copy(alpha = 0.45f),
                                        statusAccent.copy(alpha = 0.12f)
                                    )
                                )
                            )
                            .border(
                                BorderStroke(
                                    1.5.dp,
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.85f),
                                            statusAccent.copy(alpha = 0.45f)
                                        )
                                    )
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isBusy -> Icons.Rounded.CloudSync
                                summary != null && !uiState.hasPendingLocalChanges -> Icons.Rounded.CloudDone
                                else -> Icons.Rounded.CloudUpload
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )

                    // Local vs Cloud Counters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BackupStatGlassTile(
                            icon = Icons.Rounded.Smartphone,
                            label = stringResource(R.string.backup_local_count),
                            value = uiState.allBirthdays.size.toString(),
                            accent = palette.accentPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        BackupStatGlassTile(
                            icon = Icons.Rounded.CloudDone,
                            label = stringResource(R.string.backup_cloud_count),
                            value = uiState.cloudBirthdayCount.toString(),
                            accent = palette.success,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Last Backup Timestamp & Device
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(
                                BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.backup_last_time_label),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = palette.textMuted
                                    )
                                )
                            }
                            val formattedTime = summary?.lastBackupAt?.toDate()?.let {
                                BirthdayDateUtils.formatBackupTimestamp(it)
                            } ?: stringResource(R.string.backup_never)
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = palette.textPrimary
                                )
                            )
                        }

                        val lastDeviceName = summary?.deviceName
                        if (!lastDeviceName.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Devices,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        R.string.backup_device_label,
                                        lastDeviceName
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = palette.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    // Primary One-Tap Backup Button
                    LiquidGlassPrimaryButton(
                        text = if (isBackingUp) {
                            stringResource(R.string.backup_action_running)
                        } else {
                            stringResource(R.string.backup_action_now)
                        },
                        icon = Icons.Rounded.CloudUpload,
                        accentColor = palette.accentPrimary,
                        isLoading = isBackingUp,
                        enabled = !isBusy,
                        onClick = onBackupNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_now_button")
                    )

                    // Restore from Google Cloud Button
                    LiquidGlassSecondaryButton(
                        text = if (isRestoring) {
                            stringResource(R.string.backup_action_restoring)
                        } else {
                            stringResource(R.string.backup_action_restore)
                        },
                        icon = Icons.Rounded.CloudDownload,
                        isLoading = isRestoring,
                        enabled = !isBusy,
                        onClick = onRestoreFromCloud,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_cloud_button")
                    )
                }
            }

            // Liquid Glass Visual Theme Switcher
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.backup_theme_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassThemeOptionTile(
                            label = stringResource(R.string.backup_theme_midnight),
                            previewColors = listOf(Color(0xFF0C1226), Color(0xFF1D4ED8), Color(0xFF4CC9F0)),
                            selected = uiState.glassThemeMode == GlassThemeMode.MIDNIGHT,
                            onClick = { onSelectGlassTheme(GlassThemeMode.MIDNIGHT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_midnight_button")
                        )
                        GlassThemeOptionTile(
                            label = stringResource(R.string.backup_theme_aurora),
                            previewColors = listOf(Color(0xFF0E1D3A), Color(0xFF2EC4B6), Color(0xFF7B61FF)),
                            selected = uiState.glassThemeMode == GlassThemeMode.AURORA,
                            onClick = { onSelectGlassTheme(GlassThemeMode.AURORA) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_aurora_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupStatGlassTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.09f))
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.40f)), shape)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = palette.textSecondary
            )
        )
    }
}

@Composable
private fun GlassThemeOptionTile(
    label: String,
    previewColors: List<Color>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) palette.accentPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .border(
                BorderStroke(
                    if (selected) 1.5.dp else 1.dp,
                    if (selected) palette.accentPrimary else Color.White.copy(alpha = 0.22f)
                ),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(previewColors))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)), CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}
