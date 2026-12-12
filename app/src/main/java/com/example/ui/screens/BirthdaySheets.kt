package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BirthdayDateUtils
import com.example.data.BirthdayUiModel
import com.example.data.RelationshipType
import com.example.ui.components.GlassAvatarMonogram
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.LiquidGlassSecondaryButton
import com.example.ui.components.formatDaysUntilArabic
import com.example.ui.components.parseHexColor
import com.example.ui.components.relationshipLabel
import com.example.ui.theme.BirthdayAccentHexes
import com.example.ui.theme.LocalLiquidGlassPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthdayEditorSheet(
    editingBirthday: BirthdayUiModel?,
    initialMonth: Int? = null,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        day: Int,
        month: Int,
        year: Int?,
        relationship: RelationshipType,
        colorHex: String,
        notes: String?,
        reminderDays: Int
    ) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(editingBirthday) { mutableStateOf(editingBirthday?.name ?: "") }
    var month by remember(editingBirthday, initialMonth) {
        mutableIntStateOf(editingBirthday?.birthMonth ?: initialMonth ?: BirthdayDateUtils.currentMonth())
    }
    var day by remember(editingBirthday) { mutableIntStateOf(editingBirthday?.birthDay ?: 1) }
    var includeYear by remember(editingBirthday) {
        mutableStateOf(editingBirthday?.birthYear != null)
    }
    var yearText by remember(editingBirthday) {
        mutableStateOf(editingBirthday?.birthYear?.toString() ?: "1998")
    }
    var relationship by remember(editingBirthday) {
        mutableStateOf(editingBirthday?.relationship ?: RelationshipType.FRIEND)
    }
    var colorHex by remember(editingBirthday) {
        mutableStateOf(editingBirthday?.colorHex ?: BirthdayAccentHexes.first())
    }
    var reminderDays by remember(editingBirthday) {
        mutableIntStateOf(editingBirthday?.reminderDaysBefore ?: 1)
    }
    var notes by remember(editingBirthday) { mutableStateOf(editingBirthday?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedYear = if (includeYear) yearText.trim().toIntOrNull() else null
    val maxDayForMonth = BirthdayDateUtils.daysInMonth(month, parsedYear)
    if (day > maxDayForMonth) {
        day = maxDayForMonth
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.backdropMid.copy(alpha = 0.96f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 46.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (editingBirthday == null) R.string.editor_title_add else R.string.editor_title_edit
                    ),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_cd),
                        tint = palette.textSecondary
                    )
                }
            }

            // Name Field
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = palette.accentPrimary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
                focusedLabelColor = palette.accentPrimary,
                unfocusedLabelColor = palette.textSecondary,
                cursorColor = palette.accentPrimary,
                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 80) name = it
                    validationError = null
                },
                label = { Text(stringResource(R.string.editor_name_label)) },
                placeholder = {
                    Text(
                        stringResource(R.string.editor_name_hint),
                        color = palette.textMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_name_input")
            )

            // Date Section: Month chips + Day stepper + Optional Year
            Text(
                text = stringResource(R.string.editor_date_section),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = palette.textSecondary,
                    fontWeight = FontWeight.Bold
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..12).forEach { m ->
                    LiquidGlassPill(
                        text = BirthdayDateUtils.monthName(m),
                        selected = month == m,
                        onClick = {
                            month = m
                            val maxD = BirthdayDateUtils.daysInMonth(m, parsedYear)
                            if (day > maxD) day = maxD
                        },
                        modifier = Modifier.testTag("editor_month_$m")
                    )
                }
            }

            // Day Stepper Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.editor_day_label)}: $day ${BirthdayDateUtils.monthName(month)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { day = if (day > 1) day - 1 else maxDayForMonth },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .testTag("editor_day_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "-",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { day = if (day < maxDayForMonth) day + 1 else 1 },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(palette.accentPrimary.copy(alpha = 0.30f))
                                .testTag("editor_day_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "+",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Optional Year Toggle + Field
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.editor_include_year),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = includeYear,
                    onCheckedChange = { includeYear = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.accentPrimary.copy(alpha = 0.75f)
                    ),
                    modifier = Modifier.testTag("editor_include_year_switch")
                )
            }

            if (includeYear) {
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(4)
                        yearText = digits
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.editor_year_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(20.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_year_input")
                )
            }

            // Relationship Pills
            Text(
                text = stringResource(R.string.editor_relationship_label),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = palette.textSecondary,
                    fontWeight = FontWeight.Bold
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RelationshipType.entries.forEach { rel ->
                    LiquidGlassPill(
                        text = relationshipLabel(context, rel),
                        selected = relationship == rel,
                        onClick = { relationship = rel },
                        modifier = Modifier.testTag("editor_rel_${rel.name.lowercase()}")
                    )
                }
            }

            // Glass Accent Aura Swatches
            Text(
                text = stringResource(R.string.editor_color_label),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = palette.textSecondary,
                    fontWeight = FontWeight.Bold
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BirthdayAccentHexes.forEach { hex ->
                    val swatchColor = remember(hex) { parseHexColor(hex) }
                    val isSelected = colorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(swatchColor, swatchColor.copy(alpha = 0.55f))
                                )
                            )
                            .border(
                                BorderStroke(
                                    if (isSelected) 2.5.dp else 1.dp,
                                    if (isSelected) Color.White else Color.White.copy(alpha = 0.35f)
                                ),
                                CircleShape
                            )
                            .clickable { colorHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Reminder Chips
            Text(
                text = stringResource(R.string.editor_reminder_label),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = palette.textSecondary,
                    fontWeight = FontWeight.Bold
                )
            )
            val reminderOptions = listOf(
                0 to stringResource(R.string.editor_reminder_same_day),
                1 to stringResource(R.string.editor_reminder_1d),
                3 to stringResource(R.string.editor_reminder_3d),
                7 to stringResource(R.string.editor_reminder_7d)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reminderOptions.forEach { (daysBefore, label) ->
                    LiquidGlassPill(
                        text = label,
                        selected = reminderDays == daysBefore,
                        onClick = { reminderDays = daysBefore }
                    )
                }
            }

            // Optional Notes / Gift Ideas
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text(stringResource(R.string.editor_notes_label)) },
                placeholder = {
                    Text(
                        stringResource(R.string.editor_notes_hint),
                        color = palette.textMuted
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(20.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_notes_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassSecondaryButton(
                    text = stringResource(R.string.editor_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassPrimaryButton(
                    text = stringResource(R.string.editor_save),
                    onClick = {
                        val trimmedName = name.trim()
                        if (trimmedName.isEmpty() || trimmedName.length > 80) {
                            validationError = context.getString(R.string.editor_error_name)
                            return@LiquidGlassPrimaryButton
                        }
                        val validYear = if (includeYear) {
                            val y = yearText.trim().toIntOrNull()
                            if (y == null || y !in 1900..2100) {
                                validationError = context.getString(R.string.editor_error_year)
                                return@LiquidGlassPrimaryButton
                            }
                            y
                        } else {
                            null
                        }
                        val maxD = BirthdayDateUtils.daysInMonth(month, validYear)
                        if (day !in 1..maxD) {
                            validationError = context.getString(R.string.editor_error_date)
                            return@LiquidGlassPrimaryButton
                        }
                        onSave(
                            editingBirthday?.id,
                            trimmedName,
                            day,
                            month,
                            validYear,
                            relationship,
                            colorHex,
                            notes.trim().ifBlank { null },
                            reminderDays
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("editor_save_button")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthdayDetailSheet(
    birthday: BirthdayUiModel,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShareWish: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val context = LocalContext.current
    val accent = remember(birthday.colorHex) { parseHexColor(birthday.colorHex) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.backdropMid.copy(alpha = 0.96f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 46.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlassAvatarMonogram(
                name = birthday.name,
                accentHex = birthday.colorHex,
                size = 76.dp
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = birthday.name,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${birthday.formattedBirthDate} • ${relationshipLabel(context, birthday.relationship)}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = palette.textSecondary
                    )
                )
            }

            // Countdown Glass Banner
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                accentTint = if (birthday.isBirthdayToday) palette.warning else accent,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDaysUntilArabic(context, birthday.daysUntilNext),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = "${birthday.zodiacSymbol} ${birthday.zodiacArabic}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = palette.textPrimary
                        )
                    )
                }
            }

            // 2-Column Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailStatGlassCell(
                    label = stringResource(R.string.detail_next_weekday),
                    value = birthday.nextWeekdayArabic,
                    modifier = Modifier.weight(1f)
                )
                DetailStatGlassCell(
                    label = stringResource(R.string.detail_zodiac),
                    value = "${birthday.zodiacSymbol} ${birthday.zodiacArabic}",
                    modifier = Modifier.weight(1f)
                )
            }

            if (birthday.currentAge != null && birthday.turningAge != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailStatGlassCell(
                        label = stringResource(R.string.detail_age_now),
                        value = "${birthday.currentAge}",
                        modifier = Modifier.weight(1f)
                    )
                    DetailStatGlassCell(
                        label = stringResource(R.string.detail_turning),
                        value = "${birthday.turningAge}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!birthday.notes.isNullOrBlank()) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.detail_notes_title),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = birthday.notes,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = palette.textPrimary
                            )
                        )
                    }
                }
            }

            LiquidGlassPrimaryButton(
                text = stringResource(R.string.detail_share_wish),
                icon = Icons.Rounded.Share,
                accentColor = accent,
                onClick = onShareWish,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_share_wish_button")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassSecondaryButton(
                    text = stringResource(R.string.detail_edit),
                    icon = Icons.Rounded.Edit,
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_edit_button")
                )
                LiquidGlassSecondaryButton(
                    text = stringResource(R.string.detail_delete),
                    icon = Icons.Rounded.DeleteOutline,
                    tint = MaterialTheme.colorScheme.error,
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_delete_button")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.backdropMid,
            titleContentColor = Color.White,
            textContentColor = palette.textSecondary,
            title = { Text(stringResource(R.string.detail_delete_confirm_title)) },
            text = { Text(stringResource(R.string.detail_delete_confirm_msg, birthday.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.detail_delete),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = stringResource(R.string.editor_cancel),
                        color = palette.textPrimary
                    )
                }
            }
        )
    }
}

@Composable
private fun DetailStatGlassCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = palette.textMuted
            )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
