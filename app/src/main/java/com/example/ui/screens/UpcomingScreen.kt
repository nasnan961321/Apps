package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BirthdayUiModel
import com.example.data.RelationshipType
import com.example.ui.MiladiUiState
import com.example.ui.SyncOperationStatus
import com.example.ui.components.GlassAvatarMonogram
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.LiquidGlassSecondaryButton
import com.example.ui.components.formatDaysUntilArabic
import com.example.ui.components.parseHexColor
import com.example.ui.components.relationshipLabel
import com.example.ui.theme.LocalLiquidGlassPalette

@Composable
fun UpcomingScreen(
    uiState: MiladiUiState,
    bottomPadding: PaddingValues,
    onSearchChange: (String) -> Unit,
    onRelationshipSelect: (RelationshipType?) -> Unit,
    onBirthdayClick: (BirthdayUiModel) -> Unit,
    onShareWish: (BirthdayUiModel) -> Unit,
    onAddClick: () -> Unit,
    onQuickBackupClick: () -> Unit,
    onQuickRestoreClick: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val context = LocalContext.current

    val todayItems = remember(uiState.filteredBirthdays) {
        uiState.filteredBirthdays.filter { it.daysUntilNext == 0 }
    }
    val soonItems = remember(uiState.filteredBirthdays) {
        uiState.filteredBirthdays.filter { it.daysUntilNext in 1..30 }
    }
    val laterItems = remember(uiState.filteredBirthdays) {
        uiState.filteredBirthdays.filter { it.daysUntilNext > 30 }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = bottomPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Liquid Glass Header with One-Tap Cloud Backup button
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = if (uiState.allBirthdays.isEmpty()) {
                                stringResource(R.string.home_greeting)
                            } else {
                                "${uiState.allBirthdays.size} • ${stringResource(R.string.home_greeting)}"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.textMuted
                            )
                        )
                    }

                    QuickCloudBackupChip(
                        syncStatus = uiState.syncStatus,
                        hasPendingChanges = uiState.hasPendingLocalChanges,
                        onClick = onQuickBackupClick
                    )
                }
            }

            // Offer one-tap cloud restore when device is empty and cloud backup exists
            if (uiState.allBirthdays.isEmpty() && uiState.cloudBirthdayCount > 0) {
                item(key = "cloud_restore_banner") {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        accentTint = palette.accentPrimary,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(
                                        R.string.home_cloud_restore_banner,
                                        uiState.cloudBirthdayCount
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = palette.textPrimary
                                    )
                                )
                            }
                            LiquidGlassPrimaryButton(
                                text = stringResource(R.string.home_restore_now),
                                icon = Icons.Rounded.CloudDownload,
                                isLoading = uiState.syncStatus == SyncOperationStatus.RESTORING,
                                onClick = onQuickRestoreClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_restore_banner_button")
                            )
                        }
                    }
                }
            }

            if (uiState.allBirthdays.isEmpty()) {
                item(key = "empty_state") {
                    EmptyBirthdaysGlassState(onAddClick = onAddClick)
                }
            } else {
                // Hero Next Birthday Spotlight
                uiState.nextBirthday?.let { next ->
                    item(key = "hero_${next.id}") {
                        HeroBirthdaySpotlightCard(
                            birthday = next,
                            onClick = { onBirthdayClick(next) },
                            onShareWish = { onShareWish(next) }
                        )
                    }
                }

                // Liquid Glass Search Bar
                item(key = "search_bar") {
                    GlassSearchField(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchChange
                    )
                }

                // Relationship Filter Pills
                item(key = "relationship_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassPill(
                            text = stringResource(R.string.rel_all),
                            selected = uiState.selectedRelationship == null,
                            onClick = { onRelationshipSelect(null) },
                            modifier = Modifier.testTag("filter_all")
                        )
                        RelationshipType.entries.forEach { rel ->
                            LiquidGlassPill(
                                text = relationshipLabel(context, rel),
                                selected = uiState.selectedRelationship == rel,
                                onClick = {
                                    onRelationshipSelect(
                                        if (uiState.selectedRelationship == rel) null else rel
                                    )
                                },
                                modifier = Modifier.testTag("filter_${rel.name.lowercase()}")
                            )
                        }
                    }
                }

                if (uiState.filteredBirthdays.isEmpty()) {
                    item(key = "no_search_results") {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.home_no_search_results),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = palette.textSecondary
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    if (todayItems.isNotEmpty()) {
                        item(key = "section_today") {
                            SectionHeaderLabel(stringResource(R.string.home_section_today))
                        }
                        items(todayItems, key = { "today_${it.id}" }) { item ->
                            BirthdayGlassRowCard(
                                birthday = item,
                                onClick = { onBirthdayClick(item) }
                            )
                        }
                    }

                    if (soonItems.isNotEmpty()) {
                        item(key = "section_soon") {
                            SectionHeaderLabel(stringResource(R.string.home_section_soon))
                        }
                        items(soonItems, key = { "soon_${it.id}" }) { item ->
                            BirthdayGlassRowCard(
                                birthday = item,
                                onClick = { onBirthdayClick(item) }
                            )
                        }
                    }

                    if (laterItems.isNotEmpty()) {
                        item(key = "section_later") {
                            SectionHeaderLabel(stringResource(R.string.home_section_later))
                        }
                        items(laterItems, key = { "later_${it.id}" }) { item ->
                            BirthdayGlassRowCard(
                                birthday = item,
                                onClick = { onBirthdayClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCloudBackupChip(
    syncStatus: SyncOperationStatus,
    hasPendingChanges: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val isBusy = syncStatus != SyncOperationStatus.IDLE
    val accent = when {
        isBusy -> palette.accentPrimary
        hasPendingChanges -> palette.warning
        else -> palette.success
    }
    val shape = RoundedCornerShape(999.dp)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.18f))
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.58f)), shape)
            .clickable(enabled = !isBusy, onClick = onClick)
            .testTag("quick_backup_button")
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = accent,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = if (hasPendingChanges) Icons.Rounded.CloudUpload else Icons.Rounded.CloudDone,
                contentDescription = stringResource(R.string.home_quick_backup_cd),
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.backup_action_now),
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun HeroBirthdaySpotlightCard(
    birthday: BirthdayUiModel,
    onClick: () -> Unit,
    onShareWish: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val context = LocalContext.current
    val accent = remember(birthday.colorHex) { parseHexColor(birthday.colorHex) }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_next_birthday_card"),
        cornerRadius = 30.dp,
        accentTint = if (birthday.isBirthdayToday) palette.warning else accent,
        contentPadding = PaddingValues(20.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = if (birthday.isBirthdayToday) {
                            Icons.Rounded.Celebration
                        } else {
                            Icons.Rounded.Cake
                        },
                        contentDescription = null,
                        tint = if (birthday.isBirthdayToday) palette.warning else accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (birthday.isBirthdayToday) {
                                R.string.home_today_celebration
                            } else {
                                R.string.home_next_celebration
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = palette.textPrimary
                        )
                    )
                }

                Text(
                    text = "${birthday.zodiacSymbol} ${birthday.zodiacArabic}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = palette.textSecondary
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    GlassAvatarMonogram(
                        name = birthday.name,
                        accentHex = birthday.colorHex,
                        size = 58.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = birthday.name,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${birthday.formattedBirthDate} • ${birthday.nextWeekdayArabic}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.textSecondary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = formatDaysUntilArabic(context, birthday.daysUntilNext),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    birthday.turningAge?.let { age ->
                        Text(
                            text = stringResource(R.string.home_turning_age, age),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = accent
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                LiquidGlassSecondaryButton(
                    text = stringResource(R.string.detail_share_wish),
                    icon = Icons.Rounded.Share,
                    onClick = onShareWish,
                    modifier = Modifier.testTag("hero_share_wish_button")
                )
            }
        }
    }
}

@Composable
fun BirthdayGlassRowCard(
    birthday: BirthdayUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val context = LocalContext.current
    val accent = remember(birthday.colorHex) { parseHexColor(birthday.colorHex) }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("birthday_card_${birthday.id}"),
        cornerRadius = 24.dp,
        accentTint = if (birthday.isBirthdayToday) palette.warning else accent,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassAvatarMonogram(
                name = birthday.name,
                accentHex = birthday.colorHex,
                size = 48.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = birthday.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${birthday.formattedBirthDate} • ${relationshipLabel(context, birthday.relationship)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = palette.textSecondary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (birthday.isBirthdayToday) {
                            palette.warning.copy(alpha = 0.28f)
                        } else {
                            Color.White.copy(alpha = 0.12f)
                        }
                    )
                    .border(
                        BorderStroke(
                            1.dp,
                            if (birthday.isBirthdayToday) {
                                palette.warning.copy(alpha = 0.75f)
                            } else {
                                Color.White.copy(alpha = 0.25f)
                            }
                        ),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = formatDaysUntilArabic(context, birthday.daysUntilNext),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
                birthday.turningAge?.let { age ->
                    Text(
                        text = stringResource(R.string.home_turning_age, age),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = palette.textSecondary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)), shape)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_search_hint),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = palette.textMuted
                    )
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = palette.textPrimary
                ),
                cursorBrush = SolidColor(palette.accentPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_birthdays_input")
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.clear_search_cd),
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderLabel(title: String) {
    val palette = LocalLiquidGlassPalette.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(
            color = palette.textSecondary,
            fontWeight = FontWeight.Bold
        ),
        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
    )
}

@Composable
private fun EmptyBirthdaysGlassState(
    onAddClick: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        cornerRadius = 30.dp,
        contentPadding = PaddingValues(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .clip(CircleShape)
                    .border(
                        BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    palette.accentPrimary.copy(alpha = 0.35f)
                                )
                            )
                        ),
                        CircleShape
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_birthdays_1795899484742),
                    contentDescription = stringResource(R.string.empty_art_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.home_empty_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.home_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = palette.textSecondary
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            LiquidGlassPrimaryButton(
                text = stringResource(R.string.home_add_first),
                icon = Icons.Rounded.Add,
                onClick = onAddClick,
                modifier = Modifier.testTag("empty_add_birthday_button")
            )
        }
    }
}
